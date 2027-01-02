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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * A {@link TestPlayer} on Bedrock: the server gets from him what Geyser sends, and he sees what Geyser makes of the answer. The
 * plugins know him by his UUID of Floodgate, or by the brand of Geyser if he has linked a Java account. No plugin of GeyserMC is
 * needed for that. The same class is in all plugins that need it.
 */
final class BedrockPlayer implements AutoCloseable {

    private static final String NETWORK = "net.minecraft.network.protocol.";
    private static final String DIALOG = "ClientboundShowDialogPacket";
    private static final String CHAT = "ClientboundSystemChatPacket";

    /** In a hint that comes some time after the join: it is no answer to what he does. */
    private static final String ADDON = "CyberEnte-Addon";

    /** After the zeros of Floodgate, the number of the Xbox account. */
    private static final long XUID = 0x0009_0000_0000_0000L;

    /** Longer than any answer that needs no database. */
    private static final long QUIET_MILLIS = 400;

    private static final NamespacedKey MENU_ITEM = new NamespacedKey("cyberente", "menu_item_given");

    private final TestPlayer client;

    private volatile @Nullable BedrockForm back;

    private BedrockPlayer(TestPlayer client) {
        this.client = client;
    }

    static BedrockPlayer joined(ServerTestPlugin test, String name) throws Exception {
        UUID id = new UUID(0, XUID | ThreadLocalRandom.current().nextLong(1L << 48));
        BedrockPlayer player = new BedrockPlayer(TestPlayer.joined(test, name, id));
        player.hasMenuItem();
        return player;
    }

    /** As if he had got the one from CyberEnte already: it comes some time after the join and would be among his items. */
    private void hasMenuItem() throws Exception {
        this.client.act(() -> {
            this.client.player().getPersistentDataContainer().set(MENU_ITEM, PersistentDataType.BOOLEAN, true);
            return true;
        });
    }

    /** With a Java account that is linked to his: only Geyser itself says that he plays on Bedrock. */
    static BedrockPlayer linked(ServerTestPlugin test, String name) throws Exception {
        BedrockPlayer player = new BedrockPlayer(TestPlayer.joined(test, name));
        player.client.act(() -> {
            // As a client writes it: the length and the text
            byte[] brand = "\u0006Geyser".getBytes(StandardCharsets.UTF_8);
            Object id =
                    TestPlayer.call(Class.forName("net.minecraft.resources.Identifier"), "parse", "minecraft:brand");
            player.send(
                    "handleCustomPayload",
                    "common.ServerboundCustomPayloadPacket",
                    TestPlayer.create(NETWORK + "common.custom.DiscardedPayload", id, brand));
            return true;
        });
        return player;
    }

    /** A player on Java who can answer: his dialogs work the same. Only {@link #form} checks what Bedrock needs. */
    static BedrockPlayer onJava(TestPlayer client) {
        return new BedrockPlayer(client);
    }

    TestPlayer client() {
        return this.client;
    }

    /** On his thread. */
    Player player() {
        return this.client.player();
    }

    @Override
    public void close() throws Exception {
        this.client.close();
    }

    /** On his thread. */
    private void send(String handler, String packet, Object... content) throws ReflectiveOperationException {
        TestPlayer.call(this.client.listener(), handler, TestPlayer.create(NETWORK + packet, content));
    }

    /** From here on {@link #form} and {@link #chat} only know what is new. */
    void forget() throws Exception {
        this.back = null;
        this.client.act(() -> {
            this.client.forgetPackets();
            return true;
        });
    }

    // region Forms and chat
    /** Runs the command as if he had typed it. */
    void command(String command) throws Exception {
        this.back = null;
        this.client.act(() -> {
            this.client.forgetPackets();
            return player().performCommand(command);
        });
    }

    /** Waits for a form with this text, that can be used on Bedrock; only a newer one than his last answer. */
    BedrockForm form(String text) throws Exception {
        BedrockForm[] found = new BedrockForm[1];
        try {
            ServerTestPlugin.eventually(
                    () -> {
                        found[0] = this.client.act(this::last);
                        return found[0] != null && found[0].all("\n").contains(text);
                    },
                    "");
        } catch (AssertionError late) {
            throw new AssertionError("no form with \"" + text + "\", but "
                    + (found[0] == null ? "none" : found[0].all(" | ")) + "; chat: " + chat());
        }
        List<String> problems = found[0].problems();
        ServerTestPlugin.isTrue(problems.isEmpty(), "\"" + found[0].title() + "\" has " + problems);
        // Bedrock shows no form in front of a chest, so Geyser would close it
        InventoryType open = this.client.act(() -> player().getOpenInventory().getType());
        ServerTestPlugin.isTrue(
                open == InventoryType.CRAFTING || open == InventoryType.CREATIVE, "a form in front of " + open);
        return found[0];
    }

    private @Nullable BedrockForm last() throws ReflectiveOperationException {
        Object last = null;
        for (Object sent : this.client.packets().toList()) {
            if (sent.getClass().getSimpleName().equals(DIALOG)) last = sent;
        }
        return last == null
                ? this.back
                : new BedrockForm(this, TestPlayer.call(TestPlayer.call(last, "dialog"), "value"));
    }

    /** The form his last answer or command has led to, as soon as there is one; null if it leads to none. */
    @Nullable BedrockForm newest() throws Exception {
        long end = System.nanoTime() + QUIET_MILLIS * 1_000_000;
        while (System.nanoTime() < end) {
            boolean[] isTold = new boolean[1];
            BedrockForm form = this.client.act(() -> {
                isTold[0] = !lines().isEmpty();
                return last();
            });
            if (form != null) return form;
            if (isTold[0]) return null;
        }
        return null;
    }

    /** After an answer that must not lead anywhere. */
    void noForm() throws Exception {
        Thread.sleep(QUIET_MILLIS);
        BedrockForm form = this.client.act(this::last);
        ServerTestPlugin.isTrue(form == null, form == null ? "" : "another form: " + form.all(" | "));
    }

    /**
     * @param click what the button does; null if it only closes the form
     * @param back what Geyser shows again until the server sends something newer
     */
    void answer(@Nullable Object click, @Nullable BedrockForm back) throws Exception {
        this.back = back;
        this.client.act(() -> {
            this.client.forgetPackets();
            if (click == null) return true;
            send(
                    "handleCustomClickAction",
                    "common.ServerboundCustomClickActionPacket",
                    TestPlayer.call(click, "id"),
                    TestPlayer.call(click, "payload"));
            return true;
        });
    }

    /** Since his last answer or command. */
    String chat() throws Exception {
        return this.client.act(this::lines);
    }

    private String lines() throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        for (Object sent : this.client.packets().toList()) {
            if (!sent.getClass().getSimpleName().equals(CHAT)) continue;
            String line = (String) TestPlayer.call(TestPlayer.call(sent, "content"), "getString");
            if (!line.contains(ADDON)) lines.add(line);
        }
        return String.join("\n", lines);
    }

    void reads(String text) throws Exception {
        String[] chat = new String[1];
        try {
            ServerTestPlugin.eventually(() -> (chat[0] = chat()).contains(text), "");
        } catch (AssertionError late) {
            throw new AssertionError("no \"" + text + "\" in the chat, but " + chat[0]);
        }
    }
    // endregion

    // region Taps and windows
    /** A tap into the air: Bedrock only tells that he moves his arm. On his thread. */
    void tap() throws ReflectiveOperationException {
        swing(this.client);
    }

    /** He moves his arm and hits nothing, also on Java. On his thread. */
    static void swing(TestPlayer client) throws ReflectiveOperationException {
        String packet = NETWORK + "game.Serverbound";
        try {
            // Its name since 26.3
            Class.forName(packet + "PunchPacket");
        } catch (ClassNotFoundException before) {
            TestPlayer.call(client.listener(), "handleAnimate", TestPlayer.create(packet + "SwingPacket", mainHand()));
            return;
        }
        TestPlayer.call(client.listener(), "handlePunch", TestPlayer.create(packet + "PunchPacket"));
    }

    /** A tap on a block: a click with what he holds, and he moves his arm. On his thread. */
    void tap(Block block) throws ReflectiveOperationException {
        this.client.rightClick(block);
        tap();
    }

    /** A tap on somebody is an attack. On his thread. */
    void tap(Entity entity) throws ReflectiveOperationException {
        this.client.hit(entity);
        tap();
    }

    /** The button for somebody or something he looks at, while he sneaks. On his thread. */
    void useSneaking(Entity entity) throws ReflectiveOperationException {
        Object middle = TestPlayer.create("net.minecraft.world.phys.Vec3", 0.0, entity.getHeight() / 2, 0.0);
        sneak(true);
        send("handleInteract", "game.ServerboundInteractPacket", entity.getEntityId(), mainHand(), middle, true);
        sneak(false);
    }

    /** A tap on a slot of the hotbar. On his thread. */
    void tapSlot(int slot) throws ReflectiveOperationException {
        send("handleSetCarriedItem", "game.ServerboundSetCarriedItemPacket", slot);
    }

    /** The X of a chest. On his thread. */
    void closeWindow() throws ReflectiveOperationException {
        Object handle = this.client.handle();
        Object window = TestPlayer.field(handle.getClass(), "containerMenu").get(handle);
        Object id = TestPlayer.field(window.getClass(), "containerId").get(window);
        send("handleContainerClose", "game.ServerboundContainerClosePacket", id);
    }

    /** The button to sneak; in a vehicle it gets out. On his thread. */
    void sneak(boolean isPressed) throws ReflectiveOperationException {
        Object keys = TestPlayer.create(
                "net.minecraft.world.entity.player.Input", false, false, false, false, false, isPressed, false);
        send("handlePlayerInput", "game.ServerboundPlayerInputPacket", keys);
    }

    private static Object mainHand() throws ReflectiveOperationException {
        return TestPlayer.constant("net.minecraft.world.InteractionHand", "MAIN_HAND");
    }
    // endregion
}
