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

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.features.Feature;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** {@code /bases}: a menu for every base, which only tells what there is now. */
final class BaseMenuChecks {

    private static final String DIALOG = "ClientboundShowDialogPacket";

    private final SpaceServerTest server;

    BaseMenuChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** Places there; the side base is one that nobody has found. */
    interface Moon {
        Location station() throws Exception;

        String sideName() throws Exception;

        Location sideBase() throws Exception;
    }

    interface Place {
        Location find() throws Exception;
    }

    private interface Scene {
        void play(TestPlayer guest) throws Exception;
    }

    private interface BedrockScene {
        void play(BedrockPlayer guest) throws Exception;
    }

    private void check(String name, String guest, Scene scene) {
        this.server.check(name, () -> {
            if (!ServerTestPlugin.DATABASE) return;
            try (TestPlayer player = TestPlayer.joined(this.server, "Base" + guest)) {
                scene.play(player);
            }
        });
    }

    private void onBedrock(String name, String guest, BedrockScene scene) {
        this.server.check(name, () -> {
            if (!ServerTestPlugin.DATABASE) return;
            try (BedrockPlayer player = BedrockPlayer.joined(this.server, "Bed" + guest)) {
                scene.play(player);
            }
        });
    }

    // region Stations
    /** With bases on. */
    void stations(Moon moon) {
        this.server.check("the console reads what a base is and what there is", () -> {
            String text = this.server.answer("bases moon_station");
            isTrue(text.contains("Raumstation mit Kuppel") && text.contains("Mond \u00B7 X "), text);
            isTrue(text.contains("Betten") && text.contains("Luft in den R\u00E4umen"), text);
            isTrue(text.equals(this.server.answer("base moon")), "/base is another command");
        });
        this.server.check("the menu of a station only names what is switched on", this::switches);
        check("the menu of a station sets the compass with one click", "Moon", guest -> {
            guest.teleport(moon.station());
            open(guest, "bases moon_station", "Raumstation mit Kuppel");
            isTrue(dialog(guest).contains("Kompass dorthin"), "no compass: " + dialog(guest));
            isTrue(dialog(guest).contains("Warps sind hier ausgeschaltet"), "a warp: " + dialog(guest));
            withWarps(() -> {
                open(guest, "bases moon_station", "Warp dorthin");
                isTrue(!dialog(guest).contains("Kein Warp"), "still none: " + dialog(guest));
            });
        });
        check("a side base is secret until somebody finds it", "Side", guest -> {
            String id = moon.sideName();
            guest.teleport(moon.station());
            forget(guest);
            type(guest, "bases " + id);
            eventually(() -> chat(guest).contains("kennt niemand"), "no answer: " + chat(guest));
            isTrue(dialog(guest).isEmpty(), "a menu: " + dialog(guest));
            isTrue(!names(guest.player()).contains(id), "it is suggested");
            guest.teleport(moon.sideBase());
            eventually(() -> SpaceServerTest.warps().find("base_" + id).isPresent(), "it is not found");
            open(guest, "bases " + id, "Au\u00DFenposten");
            isTrue(names(guest.player()).contains(id), "it is not suggested");
        });
        onBedrock("Bedrock: the menus of the bases are forms", "Base", guest -> {
            guest.client().teleport(moon.station());
            guest.command("base");
            guest.form("Mondstation").press("Mondstation");
            guest.form("Raumstation mit Kuppel").press("Kompass dorthin");
            withWarps(() -> {
                guest.command("bases moon_station");
                BedrockForm menu = guest.form("Raumstation mit Kuppel");
                isTrue(menu.has("Warp dorthin"), "no warp: " + menu.all(" | "));
            });
            guest.command("bases " + moon.sideName());
            guest.form("Au\u00DFenposten");
        });
    }

    private interface Step {
        void take() throws Exception;
    }

    /** They belong to the plugin CyberEnte and are off on a new server. */
    private void withWarps(Step step) throws Exception {
        this.server.answer("cyberente features enable warps");
        // Folia does it in a later tick
        eventually(
                () -> JavaPlugin.getPlugin(CyberEnte.class)
                        .getServices()
                        .getFeatures()
                        .isOn(Feature.WARPS),
                "warps are still off");
        try {
            step.take();
        } finally {
            this.server.answer("cyberente features disable warps");
        }
    }

    private void switches() throws Exception {
        names("dein Lager", "storage");
        names("Missionen bekommst du von", "missions");
        names("Startbahn", "vehicle", "ships");
        names("Landepl", "vehicle", "ships");
        names("Shop", "shop");
    }

    /**
     * Afterwards the switches are as they were before.
     *
     * @param switches the ones above it first
     */
    private void names(String text, String... switches) throws Exception {
        List<String> off = new ArrayList<>();
        for (String word : switches) if (!isOn(word)) off.addFirst(word);
        for (String word : switches) this.server.space("enable " + word);
        eventually(() -> station().contains(text), "no " + text + ": " + station());
        String last = switches[switches.length - 1];
        this.server.space("disable " + last);
        eventually(() -> !station().contains(text), text + " although it is off: " + station());
        if (!off.contains(last)) this.server.space("enable " + last);
        for (String word : off) this.server.space("disable " + word);
    }

    private String station() throws Exception {
        return this.server.answer("bases moon_station");
    }
    // endregion

    // region Town
    /** With the town and without the bases. */
    void town(Place arrival) {
        this.server.check("the town has a menu without the switch for bases", () -> {
            isTrue(!isOn("bases"), "bases are on");
            String list = this.server.answer("bases");
            isTrue(list.contains("Quakenburg") && !list.contains("Mondstation"), list);
            String text = this.server.answer("bases quakenburg");
            isTrue(text.contains("Stadt der Enten") && text.contains("Erde \u00B7 X "), text);
            isTrue(text.equals(this.server.answer("town")), "/town tells something else");
        });
        check("the menu of the town has the tour, and /town still works", "Town", guest -> {
            guest.teleport(arrival.find());
            for (String command : List.of("bases quakenburg", "town")) {
                open(guest, command, "Stadt der Enten");
                isTrue(dialog(guest).contains("F\u00FChrung starten"), "no tour: " + dialog(guest));
            }
            for (String command : List.of("bases quakenburg guide ", "town guide ")) {
                says(guest, command + "off", "nicht mehr an");
                says(guest, command + "on", "gr\u00FC\u00DFt dich wieder");
            }
            says(guest, "base quakenburg tour", "Mir nach");
            open(guest, "bases quakenburg", "F\u00FChrung beenden");
        });
    }

    /** Both switches, then only the one for bases. */
    void withoutTown() {
        this.server.check("with the switch of the town off, only the other bases are left", () -> {
            this.server.space("enable bases");
            try {
                eventually(() -> this.server.answer("bases").contains("Erdstation"), "no station of the earth");
                String list = this.server.answer("bases");
                isTrue(!list.contains("Quakenburg"), list);
                isTrue(this.server.answer("bases quakenburg").contains("kennt niemand"), "the town is known");
            } finally {
                this.server.space("disable bases");
            }
        });
    }
    // endregion

    private static boolean isOn(String feature) throws Exception {
        String config = SpaceServerTest.config().replaceAll("\\s", "");
        // The switch of all vehicles has others below it
        return config.contains(
                feature.equals("vehicle") ? "\"vehicles\":{\"enabled\":true" : "\"" + feature + "\":true");
    }

    private static List<String> names(Player player) {
        return Bukkit.getCommandMap().tabComplete(player, "bases ");
    }

    private static void type(TestPlayer guest, String command) throws Exception {
        guest.act(() -> guest.player().performCommand(command));
    }

    private static void open(TestPlayer guest, String command, String text) throws Exception {
        forget(guest);
        type(guest, command);
        eventually(() -> dialog(guest).contains(text), "no menu with " + text + " for /" + command);
    }

    private static void says(TestPlayer guest, String command, String text) throws Exception {
        forget(guest);
        type(guest, command);
        eventually(() -> chat(guest).contains(text), "/" + command + " does not say " + text + ": " + chat(guest));
    }

    private static String dialog(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.content(DIALOG));
    }

    private static String chat(TestPlayer guest) throws Exception {
        return guest.act(guest::chat);
    }

    private static void forget(TestPlayer guest) throws Exception {
        guest.act(() -> {
            guest.forgetPackets();
            return true;
        });
    }
}
