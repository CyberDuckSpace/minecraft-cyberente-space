/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.servertest;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A real player of the server who only has no client: he joins, clicks, dies and leaves like everybody, so all listeners
 * run. For what {@link FakePlayer} cannot do: items, worlds, death. Paper only; there is no API for it, so this does what
 * the game tests of Minecraft do. The same class is in all plugins that need it.
 */
final class TestPlayer implements AutoCloseable {

    private static final String LEVEL = "net.minecraft.server.level.";
    private static final String NETWORK = "net.minecraft.network.";
    private static final int HOTBAR = 9;
    private static final int STORAGE = 36;

    private final ServerTestPlugin test;
    private final UUID id;
    private final String name;

    private @Nullable Object connection;
    private @Nullable Object channel;

    private TestPlayer(ServerTestPlugin test, String name, UUID id) {
        this.test = test;
        this.id = id;
        this.name = name;
    }

    static TestPlayer joined(ServerTestPlugin test, String name) throws Exception {
        return joined(test, name, UUID.randomUUID());
    }

    /** For our plugins he plays on Bedrock: he has an id as Floodgate gives them. */
    static TestPlayer onBedrock(ServerTestPlugin test, String name) throws Exception {
        return joined(test, name, new UUID(0, name.hashCode()));
    }

    /** @param id also says whether he plays on Bedrock, see {@link BedrockPlayer} */
    static TestPlayer joined(ServerTestPlugin test, String name, UUID id) throws Exception {
        TestPlayer player = new TestPlayer(test, name, id);
        player.join();
        return player;
    }

    UUID id() {
        return this.id;
    }

    /** Runs {@code action} where he may be touched, and waits for it. "On his thread" means in here. */
    <T> T act(Callable<T> action) throws Exception {
        return this.test.onServer(action);
    }

    /** On the server. The game replaces the player on a join, so do not keep him. */
    Player player() {
        Player player = Bukkit.getPlayer(this.id);
        if (player == null) throw new AssertionError(this.name + " is not online");
        return player;
    }

    // region Come and go
    /** Joins with what he had when he left. */
    void join() throws Exception {
        this.test.onServer(() -> {
            Object server = call(Bukkit.getServer(), "getServer");
            Object level = call(Bukkit.getWorlds().getFirst(), "getHandle");
            Object profile = create("com.mojang.authlib.GameProfile", this.id, this.name);
            Object client = call(type(LEVEL + "ClientInformation"), "createDefault");
            Object handle = create(LEVEL + "ServerPlayer", server, level, profile, client);
            ((Player) call(handle, "getBukkitEntity")).loadData();

            this.connection = create(NETWORK + "Connection", constant(NETWORK + "protocol.PacketFlow", "SERVERBOUND"));
            Object handlers = Array.newInstance(type("io.netty.channel.ChannelHandler"), 1);
            Array.set(handlers, 0, this.connection);
            this.channel = create("io.netty.channel.embedded.EmbeddedChannel", handlers);
            field(this.connection.getClass(), "address")
                    .set(this.connection, new InetSocketAddress(InetAddress.getLoopbackAddress(), 1));
            Object cookie =
                    call(type("net.minecraft.server.network.CommonListenerCookie"), "createInitial", profile, false);
            call(call(server, "getPlayerList"), "placeNewPlayer", this.connection, handle, cookie);
            loaded();
            // Mobs are around; only the checks decide who dies
            player().setInvulnerable(true);
            return true;
        });
    }

    /** Like a client that closes the connection. */
    void quit() throws Exception {
        this.test.onServer(() -> {
            call(this.channel, "close");
            call(this.connection, "handleDisconnection");
            ServerTestPlugin.isTrue(Bukkit.getPlayer(this.id) == null, this.name + " does not leave");
            return true;
        });
    }

    /** Nobody stays behind for the next check, also after a failure. */
    @Override
    public void close() throws Exception {
        if (Bukkit.getPlayer(this.id) != null) quit();
    }

    void teleport(World world) throws Exception {
        Location place = this.test.onServer(world::getSpawnLocation);
        teleport(place);
    }

    void teleport(Location place) throws Exception {
        ServerTestPlugin.isTrue(this.test.onServer(() -> player().teleport(place)), "no teleport to " + place);
    }

    /** With everything a real death does. */
    void die() throws Exception {
        this.test.onServer(() -> {
            player().setHealth(0);
            return true;
        });
    }

    void respawn() throws Exception {
        this.test.onServer(() -> {
            player().spigot().respawn();
            loaded();
            return true;
        });
    }

    /** Before the client says so, the game ignores what he does. */
    private void loaded() throws ReflectiveOperationException {
        call(listener(), "handleAcceptPlayerLoad", create(NETWORK + "protocol.game.ServerboundPlayerLoadedPacket"));
    }
    // endregion

    // region What he does
    /**
     * One tick of his body: water, effects and what he wears, and others learn what he has in the hands. The game does that
     * when it hears from the client. On the server.
     */
    void tick() throws ReflectiveOperationException {
        call(handle(), "doTick");
    }

    /** Clicks with the main hand on the top of the block. On the server. */
    void rightClick(Block block) throws ReflectiveOperationException {
        Object handle = handle();
        Object hand = constant("net.minecraft.world.InteractionHand", "MAIN_HAND");
        Location top = block.getLocation().add(0.5, 1, 0.5);
        Object hit = create(
                "net.minecraft.world.phys.BlockHitResult",
                create("net.minecraft.world.phys.Vec3", top.getX(), top.getY(), top.getZ()),
                constant("net.minecraft.core.Direction", "UP"),
                create("net.minecraft.core.BlockPos", block.getX(), block.getY(), block.getZ()),
                false);
        call(
                field(handle.getClass(), "gameMode").get(handle),
                "useItemOn",
                handle,
                call(handle, "level"),
                call(handle, "getItemInHand", hand),
                hand,
                hit);
    }

    /** Clicks with the main hand on an entity in reach, as Java does. On the server. */
    void rightClick(Entity entity) throws ReflectiveOperationException {
        Object middle = create("net.minecraft.world.phys.Vec3", 0.0, entity.getHeight() / 2, 0.0);
        Object hand = constant("net.minecraft.world.InteractionHand", "MAIN_HAND");
        Object packet =
                create(NETWORK + "protocol.game.ServerboundInteractPacket", entity.getEntityId(), hand, middle, false);
        call(listener(), "handleInteract", packet);
    }

    /** Left click on a slot of the open window. On the server. */
    void click(int slot) throws ReflectiveOperationException {
        click(slot, "PICKUP");
    }

    /** Shift click on a slot of the open window. On the server. */
    void shiftClick(int slot) throws ReflectiveOperationException {
        click(slot, "QUICK_MOVE");
    }

    /** Where a slot of the own storage is in the open window. On the server. */
    int ownSlot(int slot) {
        int top = window().getSize();
        return slot < HOTBAR ? top + STORAGE - HOTBAR + slot : top + slot - HOTBAR;
    }

    /** The upper part of what he looks at. On the server. */
    Inventory window() {
        return player().getOpenInventory().getTopInventory();
    }

    private void click(int slot, String kind) throws ReflectiveOperationException {
        Object handle = handle();
        Object menu = field(handle.getClass(), "containerMenu").get(handle);
        Object click = create(
                NETWORK + "protocol.game.ServerboundContainerClickPacket",
                field(menu.getClass(), "containerId").get(menu),
                call(menu, "getStateId"),
                (short) slot,
                (byte) 0,
                constant("net.minecraft.world.inventory.ContainerInput", kind),
                call(type("it.unimi.dsi.fastutil.ints.Int2ObjectMaps"), "emptyMap"),
                constant(NETWORK + "HashedStack", "EMPTY"));
        call(listener(), "handleContainerClick", click);
    }
    // endregion

    // region What he has
    /** How many of these he has: inventory, cursor and ender chest. On the server. */
    int count(ItemStack item) {
        Player player = player();
        return count(player.getInventory(), item)
                + count(player.getEnderChest(), item)
                + (player.getItemOnCursor().isSimilar(item)
                        ? player.getItemOnCursor().getAmount()
                        : 0);
    }

    static int count(Inventory inventory, ItemStack item) {
        return Arrays.stream(inventory.getContents())
                .filter(item::isSimilar)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    /** Whether the server sent him such a packet since the last {@link #forgetPackets}. On the server. */
    boolean got(String packet) throws ReflectiveOperationException {
        return packets().anyMatch(sent -> sent.getClass().getSimpleName().equals(packet));
    }

    /** The content of all such packets since the last {@link #forgetPackets}, as the game prints it. On the server. */
    String content(String packet) throws ReflectiveOperationException {
        return packets()
                .filter(sent -> sent.getClass().getSimpleName().equals(packet))
                .map(Object::toString)
                .collect(Collectors.joining("\n"));
    }

    /** The text of all chat messages since the last {@link #forgetPackets}. On the server. */
    String chat() throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSystemChatPacket")) continue;
            lines.add((String) call(call(sent, "content"), "getString"));
        }
        return String.join("\n", lines);
    }

    /** Names of the sounds he heard since the last {@link #forgetPackets}. On the server. */
    List<String> sounds() throws ReflectiveOperationException {
        List<String> names = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSoundPacket")) continue;
            names.add((String) call(call(sent, "getSound"), "getRegisteredName"));
        }
        return names;
    }

    /** What he was told somebody else has in the hands, since the last {@link #forgetPackets}. On the server. */
    List<ItemStack> handsOf(Entity holder) throws ReflectiveOperationException {
        List<ItemStack> items = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSetEquipmentPacket")) continue;
            if (!call(sent, "getEntity").equals(holder.getEntityId())) continue;
            for (Object slot : (List<?>) call(sent, "getSlots")) {
                if (!call(slot, "getFirst").toString().equals("MAINHAND")) continue;
                Class<?> converter = type("org.bukkit.craftbukkit.inventory.CraftItemStack");
                items.add((ItemStack) call(converter, "asBukkitCopy", call(slot, "getSecond")));
            }
        }
        return items;
    }

    /** A copy: other threads may send something at the same time. */
    Stream<Object> packets() throws ReflectiveOperationException {
        return Stream.<Object>of(((Queue<?>) call(this.channel, "outboundMessages")).toArray())
                .filter(Objects::nonNull);
    }

    void forgetPackets() throws ReflectiveOperationException {
        ((Queue<?>) call(this.channel, "outboundMessages")).clear();
    }
    // endregion

    // region Classes of the server
    private static final Map<Class<?>, Class<?>> PRIMITIVES = Map.of(
            boolean.class, Boolean.class,
            byte.class, Byte.class,
            short.class, Short.class,
            int.class, Integer.class,
            float.class, Float.class,
            double.class, Double.class);

    Object handle() throws ReflectiveOperationException {
        return call(player(), "getHandle");
    }

    Object listener() throws ReflectiveOperationException {
        Object handle = handle();
        return field(handle.getClass(), "connection").get(handle);
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }

    static Object constant(String type, String name) throws ReflectiveOperationException {
        return field(type(type), name).get(null);
    }

    static Field field(Class<?> type, String name) throws NoSuchFieldException {
        return type.getField(name);
    }

    static Object create(String type, Object... args) throws ReflectiveOperationException {
        for (Constructor<?> constructor : type(type).getConstructors()) {
            if (takes(constructor, args)) return unwrapped(() -> constructor.newInstance(args));
        }
        throw new NoSuchMethodException(type + Arrays.toString(args));
    }

    /** @param target an object, or a class for a static method */
    static Object call(Object target, String name, Object... args) throws ReflectiveOperationException {
        Class<?> type = target instanceof Class<?> itself ? itself : target.getClass();
        Method found = Stream.of(type.getMethods())
                .filter(method -> method.getName().equals(name) && takes(method, args))
                .findFirst()
                .orElseThrow(() -> new NoSuchMethodException(type + "." + name + Arrays.toString(args)));
        found.setAccessible(true);
        return unwrapped(() -> found.invoke(target, args));
    }

    private static boolean takes(Executable executable, Object... args) {
        Class<?>[] types = executable.getParameterTypes();
        if (types.length != args.length) return false;
        for (int i = 0; i < args.length; i++) {
            if (!PRIMITIVES.getOrDefault(types[i], types[i]).isInstance(args[i])) return false;
        }
        return true;
    }

    /** The error of the server itself, not that of the call. */
    private static Object unwrapped(Call call) throws ReflectiveOperationException {
        try {
            return call.run();
        } catch (InvocationTargetException failure) {
            throw new IllegalStateException(failure.getCause());
        }
    }

    @FunctionalInterface
    private interface Call {
        Object run() throws ReflectiveOperationException;
    }
    // endregion
}
