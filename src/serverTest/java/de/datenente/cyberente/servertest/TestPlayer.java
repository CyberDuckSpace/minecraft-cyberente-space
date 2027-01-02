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
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A real player of the server who only has no client: he joins, clicks, dies and leaves like everybody, so all listeners
 * run. For what {@link FakePlayer} cannot do: items, worlds, death. There is no API for it, so this does what the game tests
 * of Minecraft do. The same class is in all plugins that need it.
 *
 * <p>Works on Paper and on Folia. Folia has no main thread: whatever touches him or the blocks beside him goes through
 * {@link #act}.
 */
final class TestPlayer implements AutoCloseable {

    private static final String LEVEL = "net.minecraft.server.level.";
    private static final String NETWORK = "net.minecraft.network.";
    private static final boolean FOLIA = isThere("io.papermc.paper.threadedregions.RegionizedServer");
    private static final int HOTBAR = 9;
    private static final int STORAGE = 36;

    private final ServerTestPlugin test;
    private final UUID id;
    private final String name;

    private @Nullable Object connection;
    private @Nullable Object channel;

    private TestPlayer(ServerTestPlugin test, String name, UUID id) {
        this.test = test;
        this.name = name;
        this.id = id;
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

    /**
     * Runs {@code action} on the thread he and the blocks around him belong to, and waits for it: his region on Folia, the
     * main thread on Paper. "On his thread" below means in here.
     */
    <T> T act(Callable<T> action) throws Exception {
        if (!FOLIA) return this.test.onServer(action);
        CompletableFuture<T> result = new CompletableFuture<>();
        boolean waits = player().getScheduler()
                .execute(
                        this.test,
                        () -> ServerTestPlugin.complete(result, action),
                        () -> result.completeExceptionally(new AssertionError(this.name + " has left")),
                        1);
        if (!waits) throw new AssertionError(this.name + " has left");
        return ServerTestPlugin.await(result);
    }

    /** The game replaces the player on a join, so do not keep him. */
    Player player() {
        Player player = Bukkit.getPlayer(this.id);
        if (player == null) throw new AssertionError(this.name + " is not online");
        return player;
    }

    // region Come and go
    /** Joins with what he had when he left. */
    void join() throws Exception {
        if (!FOLIA) {
            this.test.onServer(() -> {
                enter(created());
                return true;
            });
            return;
        }
        Object handle = this.test.onServer(this::created);
        Location place = ((Player) call(handle, "getBukkitEntity")).getLocation();
        CompletableFuture<Boolean> entered = new CompletableFuture<>();
        // Loads the chunk first
        Bukkit.getRegionScheduler()
                .execute(
                        this.test,
                        place,
                        () -> ServerTestPlugin.complete(entered, () -> {
                            enter(handle);
                            return true;
                        }));
        ServerTestPlugin.await(entered);
    }

    /** With what is in his file, not in the world yet. */
    private Object created() throws ReflectiveOperationException {
        Object server = call(Bukkit.getServer(), "getServer");
        Object level = call(Bukkit.getWorlds().getFirst(), "getHandle");
        Object client = call(type(LEVEL + "ClientInformation"), "createDefault");
        Object handle = create(LEVEL + "ServerPlayer", server, level, profile(), client);
        ((Player) call(handle, "getBukkitEntity")).loadData();
        return handle;
    }

    private void enter(Object handle) throws ReflectiveOperationException {
        this.connection = create(NETWORK + "Connection", constant(NETWORK + "protocol.PacketFlow", "SERVERBOUND"));
        this.channel = create("io.netty.channel.embedded.EmbeddedChannel");
        // Under the name it has in the game: the bar of the vehicles puts something in front of it
        Object pipeline = call(this.channel, "pipeline");
        call(pipeline, "addLast", "packet_handler", this.connection);
        call(pipeline, "fireChannelActive");
        Field received = this.channel.getClass().getDeclaredField("outboundMessages");
        received.setAccessible(true);
        received.set(this.channel, new Received());
        field(this.connection.getClass(), "address")
                .set(this.connection, new InetSocketAddress(InetAddress.getLoopbackAddress(), 1));
        Object cookie =
                call(type("net.minecraft.server.network.CommonListenerCookie"), "createInitial", profile(), false);
        Object server = call(Bukkit.getServer(), "getServer");
        call(call(server, "getPlayerList"), "placeNewPlayer", this.connection, handle, cookie);
        loaded();
        // Mobs are around; only the checks decide who dies
        player().setInvulnerable(true);
    }

    private Object profile() throws ReflectiveOperationException {
        return create("com.mojang.authlib.GameProfile", this.id, this.name);
    }

    /** Like a client that closes the connection. */
    void quit() throws Exception {
        if (FOLIA) {
            // His region notices it in its next tick
            act(() -> call(this.channel, "close"));
            ServerTestPlugin.eventually(() -> Bukkit.getPlayer(this.id) == null, this.name + " does not leave");
            return;
        }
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
        boolean arrived = FOLIA
                ? ServerTestPlugin.await(player().teleportAsync(place))
                : this.test.onServer(() -> player().teleport(place));
        ServerTestPlugin.isTrue(arrived, "no teleport to " + place);
        // The game waits for the client after each change of the world: Folia always does, Paper since 26.3
        act(() -> {
            loaded();
            return true;
        });
    }

    /** After a way somebody else sent him: his client has the new world. */
    void arrived() throws Exception {
        act(() -> {
            loaded();
            return true;
        });
    }

    /** With everything a real death does. */
    void die() throws Exception {
        act(() -> {
            player().setHealth(0);
            return true;
        });
    }

    void respawn() throws Exception {
        act(() -> {
            player().spigot().respawn();
            if (!FOLIA) loaded();
            return true;
        });
        // Folia looks for a place first; his thread waits until he is there
        if (FOLIA) {
            act(() -> {
                loaded();
                return true;
            });
        }
    }

    /** Before the client says so, the game ignores what he does. */
    private void loaded() throws ReflectiveOperationException {
        call(listener(), "handleAcceptPlayerLoad", create(NETWORK + "protocol.game.ServerboundPlayerLoadedPacket"));
    }
    // endregion

    // region What he does
    /**
     * One tick of his body: water, effects and what he wears, and others learn what he has in the hands. The game does that
     * when it hears from the client. On his thread.
     */
    void tick() throws ReflectiveOperationException {
        call(handle(), "doTick");
    }

    /** Clicks with the main hand on the top of the block. On his thread. */
    void rightClick(Block block) throws ReflectiveOperationException {
        rightClick(block, BlockFace.UP);
    }

    /** Clicks with the main hand on the middle of a side of a block. On his thread. */
    void rightClick(Block block, BlockFace side) throws ReflectiveOperationException {
        Object handle = handle();
        Object hand = constant("net.minecraft.world.InteractionHand", "MAIN_HAND");
        Location spot =
                block.getLocation().add(0.5, 0.5, 0.5).add(side.getDirection().multiply(0.5));
        Object hit = create(
                "net.minecraft.world.phys.BlockHitResult",
                create("net.minecraft.world.phys.Vec3", spot.getX(), spot.getY(), spot.getZ()),
                constant("net.minecraft.core.Direction", side.name()),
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

    /** Clicks with the main hand on an entity in reach, as Java does. On his thread. */
    void rightClick(Entity entity) throws ReflectiveOperationException {
        Object middle = create("net.minecraft.world.phys.Vec3", 0.0, entity.getHeight() / 2, 0.0);
        Object hand = constant("net.minecraft.world.InteractionHand", "MAIN_HAND");
        Object packet =
                create(NETWORK + "protocol.game.ServerboundInteractPacket", entity.getEntityId(), hand, middle, false);
        call(listener(), "handleInteract", packet);
    }

    /** Left click on somebody. On his thread. */
    void hit(Entity entity) throws ReflectiveOperationException {
        call(
                listener(),
                "handleAttack",
                create(NETWORK + "protocol.game.ServerboundAttackPacket", entity.getEntityId()));
    }

    /** Left click on a slot of the open window. On his thread. */
    void click(int slot) throws ReflectiveOperationException {
        click(slot, "PICKUP");
    }

    /** Shift click on a slot of the open window. On his thread. */
    void shiftClick(int slot) throws ReflectiveOperationException {
        click(slot, "QUICK_MOVE");
    }

    /** Where a slot of the own storage is in the open window. On his thread. */
    int ownSlot(int slot) {
        int top = window().getSize();
        return slot < HOTBAR ? top + STORAGE - HOTBAR + slot : top + slot - HOTBAR;
    }

    /** The upper part of what he looks at. On his thread. */
    Inventory window() {
        return player().getOpenInventory().getTopInventory();
    }

    /** @param kind of the game, for example {@code THROW}; on his thread */
    void click(int slot, String kind) throws ReflectiveOperationException {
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
    /** How many of these he has: inventory, cursor and ender chest. On his thread. */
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

    /** Whether the server sent him such a packet since the last {@link #forgetPackets}. On his thread. */
    boolean got(String packet) throws ReflectiveOperationException {
        return packets().anyMatch(sent -> sent.getClass().getSimpleName().equals(packet));
    }

    /** The content of all such packets since the last {@link #forgetPackets}, as the game prints it. On his thread. */
    String content(String packet) throws ReflectiveOperationException {
        return packets()
                .filter(sent -> sent.getClass().getSimpleName().equals(packet))
                .map(Object::toString)
                .collect(Collectors.joining("\n"));
    }

    /** Names of the sounds he heard since the last {@link #forgetPackets}. On his thread. */
    List<String> sounds() throws ReflectiveOperationException {
        List<String> names = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSoundPacket")) continue;
            names.add((String) call(call(sent, "getSound"), "getRegisteredName"));
        }
        return names;
    }

    /** The text of all chat messages since the last {@link #forgetPackets}. On his thread. */
    String chat() throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSystemChatPacket")) continue;
            lines.add((String) call(call(sent, "content"), "getString"));
        }
        return String.join("\n", lines);
    }

    /** The text of everything over his hotbar since the last {@link #forgetPackets}. On his thread. */
    String actionBar() throws ReflectiveOperationException {
        return texts("ClientboundSetActionBarTextPacket");
    }

    /** All large titles on his screen since the last {@link #forgetPackets}. On his thread. */
    String titles() throws ReflectiveOperationException {
        return texts("ClientboundSetTitleTextPacket");
    }

    private String texts(String packet) throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals(packet)) continue;
            lines.add((String) call(call(sent, "text"), "getString"));
        }
        return String.join("\n", lines);
    }

    /** What he was told somebody else has in the hands, since the last {@link #forgetPackets}. On his thread. */
    List<ItemStack> handsOf(Entity holder) throws ReflectiveOperationException {
        return wornBy(holder, "MAINHAND");
    }

    /** The same for any place on the body. */
    List<ItemStack> wornBy(Entity holder, String place) throws ReflectiveOperationException {
        List<ItemStack> items = new ArrayList<>();
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSetEquipmentPacket")) continue;
            if (!call(sent, "getEntity").equals(holder.getEntityId())) continue;
            for (Object slot : (List<?>) call(sent, "getSlots")) {
                if (!call(slot, "getFirst").toString().equals(place)) continue;
                Class<?> converter = type("org.bukkit.craftbukkit.inventory.CraftItemStack");
                items.add((ItemStack) call(converter, "asBukkitCopy", call(slot, "getSecond")));
            }
        }
        return items;
    }

    /** The pictures of the vehicle in his hotbar, since the last {@link #forgetPackets}. On his thread. */
    List<ItemStack> pictures() throws ReflectiveOperationException {
        List<ItemStack> items = new ArrayList<>();
        Class<?> converter = type("org.bukkit.craftbukkit.inventory.CraftItemStack");
        for (Object sent : packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSetPlayerInventoryPacket")) continue;
            items.add((ItemStack) call(converter, "asBukkitCopy", call(sent, "contents")));
        }
        return items;
    }

    Stream<Object> packets() throws ReflectiveOperationException {
        return ((Queue<?>) call(this.channel, "outboundMessages")).stream().map(Object.class::cast);
    }

    void forgetPackets() throws ReflectiveOperationException {
        ((Queue<?>) call(this.channel, "outboundMessages")).clear();
    }

    /** What the server sends him, from any thread. Folia kicks who does not answer its keep-alive packets. */
    private final class Received extends ConcurrentLinkedQueue<Object> {

        @Override
        public boolean add(Object packet) {
            if (packet.getClass().getSimpleName().equals("ClientboundKeepAlivePacket")) answer(packet);
            return super.add(packet);
        }

        private void answer(Object packet) {
            try {
                Object alive = create(NETWORK + "protocol.common.ServerboundKeepAlivePacket", call(packet, "getId"));
                call(call(TestPlayer.this.connection, "getPacketListener"), "handleKeepAlive", alive);
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException(failure);
            }
        }
    }
    // endregion

    // region Classes of the server
    private static final Map<Class<?>, Class<?>> PRIMITIVES = Map.of(
            boolean.class, Boolean.class,
            byte.class, Byte.class,
            short.class, Short.class,
            int.class, Integer.class,
            long.class, Long.class,
            float.class, Float.class,
            double.class, Double.class);

    Object handle() throws ReflectiveOperationException {
        return call(player(), "getHandle");
    }

    Object listener() throws ReflectiveOperationException {
        Object handle = handle();
        return field(handle.getClass(), "connection").get(handle);
    }

    private static boolean isThere(String type) {
        try {
            type(type);
            return true;
        } catch (ClassNotFoundException missing) {
            return false;
        }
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
