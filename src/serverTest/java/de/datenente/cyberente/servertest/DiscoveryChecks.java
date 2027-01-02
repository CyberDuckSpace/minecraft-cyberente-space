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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.features.Feature;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.Missions;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Bases that every player has to find himself, by foot or through missions. */
final class DiscoveryChecks {

    private static final String SWITCH = "base_discovery";
    private static final String UNKNOWN = "kennt niemand";
    private static final List<String> MISSIONS = List.of("explore_moon", "pirate_hideout");

    private final SpaceServerTest server;
    private final BaseMenuChecks.Moon moon;
    private final Missions missions = JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions();

    /** @param moon with a side base that somebody has found */
    DiscoveryChecks(SpaceServerTest server, BaseMenuChecks.Moon moon) {
        this.server = server;
        this.moon = moon;
    }

    void run() {
        this.server.check("who was here before keeps all bases when they have to be found", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            isTrue(!mission(MISSIONS.getFirst()).task().isOpen(), "a mission although it is switched off");
            try (TestPlayer veteran = TestPlayer.joined(this.server, "FindOld");
                    TestPlayer here = TestPlayer.joined(this.server, "FindHere")) {
                veteran.quit();
                this.server.space("enable " + SWITCH);
                this.server.answer("cyberente features enable warps");
                eventually(DiscoveryChecks::hasWarps, "warps are still off");
                begins();
                isTrue(knows(here), "who is online has lost it: " + suggested(here, "bases "));
                veteran.join();
                eventually(() -> knows(veteran), "who comes back has lost it");
                isTrue(suggested(veteran, "warp ").contains(warp()), "no warp");
            }
        });
        with("a new player finds a base by going there", "FindNew", guest -> {
            guest.teleport(this.moon.station());
            isTrue(!knows(guest) && !suggested(guest, "warp ").contains(warp()), "he knows it already");
            says(guest, "bases " + this.moon.sideName(), UNKNOWN);
            says(guest, "warp " + warp(), "gibt es nicht");
            guest.teleport(this.moon.sideBase());
            eventually(() -> knows(guest), "not found");
            isTrue(suggested(guest, "warp ").contains(warp()), "no warp: " + suggested(guest, "warp "));
            guest.teleport(this.moon.station());
            guest.quit();
            guest.join();
            eventually(() -> knows(guest), "forgotten");
        });
        with("creative mode and admins see every base", "FindAll", guest -> {
            guest.teleport(this.moon.station());
            isTrue(!knows(guest), "he knows it already");
            mode(guest, GameMode.CREATIVE);
            isTrue(knows(guest) && suggested(guest, "warp ").contains(warp()), "hidden in creative mode");
            mode(guest, GameMode.SURVIVAL);
            isTrue(!knows(guest), "creative mode has found it");
            guest.act(() -> guest.player().addAttachment(this.server, "cyberente.bases.admin", true));
            isTrue(knows(guest), "hidden from an admin");
        });
        with("a mission leads to a base that the player does not know", "FindTask", guest -> {
            guest.teleport(this.moon.station());
            int before = suggested(guest, "bases ").size();
            Assignment way = accept(guest, MISSIONS.getFirst());
            Location goal = place(guest, way);
            guest.teleport(goal.clone().add(0, 1, 0));
            eventually(() -> suggested(guest, "bases ").size() == before + 1, "it is not found");
            eventually(
                    () -> this.missions.accepted(guest.id()).stream()
                            .noneMatch(now ->
                                    now.mission().id().equals(way.mission().id()) && now.missing() > 0),
                    "the mission does not count");
        });
        with("who defeats the pirates learns what they were guarding", "FindFight", guest -> {
            guest.teleport(this.moon.station());
            int before = suggested(guest, "bases ").size();
            Assignment fight = accept(guest, MISSIONS.getLast());
            Location camp = place(guest, fight);
            isTrue(camp.getWorld().equals(this.moon.station().getWorld()), "not on the moon: " + camp);
            // Two looks of the missions later their camp is known
            Thread.sleep(5000);
            isTrue(suggested(guest, "bases ").size() == before, "known without a fight");
            await(this.missions.finish(guest.id(), fight.mission()));
            eventually(() -> suggested(guest, "bases ").size() == before + 1, "nobody has told him");
        });
        this.server.check("Bedrock: what is not found is missing in the forms, afterwards it is there", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            try (BedrockPlayer guest = BedrockPlayer.joined(this.server, "BedFind")) {
                String name = this.moon.sideName();
                guest.client().teleport(this.moon.station());
                guest.command("bases");
                BedrockForm before = guest.form("Mondstation");
                isTrue(before.has("Mondstation") && !isIn(before, name), "shown: " + before.buttons());
                isTrue(before.all(" ").contains("Noch nicht entdeckt"), before.all(" "));
                guest.client().teleport(this.moon.sideBase());
                guest.reads("Entdeckt");
                guest.command("bases");
                BedrockForm after = guest.form("Mondstation");
                isTrue(isIn(after, name), "missing: " + after.buttons());
            }
        });
        this.server.check("switched off everybody knows again what one has found", () -> {
            this.server.answer("cyberente features disable warps");
            this.server.space("disable " + SWITCH);
            if (!ServerTestPlugin.DATABASE) return;
            try (TestPlayer guest = TestPlayer.joined(this.server, "FindOff")) {
                eventually(() -> knows(guest), "still hidden");
            }
        });
    }

    private interface Scene {
        void play(TestPlayer guest) throws Exception;
    }

    private void with(String name, String guest, Scene scene) {
        this.server.check(name, () -> {
            if (!ServerTestPlugin.DATABASE) return;
            this.server.space("enable missions");
            try (TestPlayer player = TestPlayer.joined(this.server, guest)) {
                mode(player, GameMode.SURVIVAL);
                scene.play(player);
            } finally {
                this.server.space("disable missions");
            }
        });
    }

    /** From then on somebody new does not know the side base. */
    private void begins() throws Exception {
        for (int i = 0; i < 20; i++) {
            try (TestPlayer stranger = TestPlayer.joined(this.server, "FindWait" + i)) {
                // His finds come from the database
                Thread.sleep(3000);
                if (!knows(stranger)) return;
            }
        }
        throw new AssertionError("everybody still knows it");
    }

    private static boolean hasWarps() {
        return JavaPlugin.getPlugin(CyberEnte.class).getServices().getFeatures().isOn(Feature.WARPS);
    }

    // region Missions
    private Mission mission(String id) {
        return this.missions.find(id).orElseThrow(() -> new AssertionError("no mission " + id));
    }

    private Assignment accept(TestPlayer guest, String id) throws Exception {
        Mission mission = mission(id);
        eventually(() -> mission.task().isOpen(), id + " is closed");
        eventually(
                () -> await(this.missions.give(guest.id(), mission)) == MissionResult.DONE
                        || this.missions.tracked(guest.id()).isPresent(),
                id + " is not accepted");
        eventually(
                () -> this.missions
                        .tracked(guest.id())
                        .filter(now -> now.mission().id().equals(id))
                        .isPresent(),
                id + " is not tracked");
        return this.missions.tracked(guest.id()).orElseThrow();
    }

    private static Location place(TestPlayer guest, Assignment assignment) throws Exception {
        return guest.act(() -> assignment
                .mission()
                .task()
                .place(assignment, guest.player().getWorld())
                .orElseThrow(() -> new AssertionError("it leads nowhere")));
    }
    // endregion

    private String warp() throws Exception {
        return "base_" + this.moon.sideName();
    }

    private boolean knows(TestPlayer guest) throws Exception {
        return suggested(guest, "bases ").contains(this.moon.sideName());
    }

    static List<String> suggested(TestPlayer guest, String command) throws Exception {
        return guest.act(() -> Bukkit.getCommandMap().tabComplete(guest.player(), command));
    }

    private static boolean isIn(BedrockForm form, String name) throws Exception {
        return form.buttons().toString().toLowerCase(Locale.ROOT).contains(name);
    }

    private static void mode(TestPlayer guest, GameMode mode) throws Exception {
        guest.act(() -> {
            Player player = guest.player();
            player.setGameMode(mode);
            return true;
        });
    }

    static void says(TestPlayer guest, String command, String text) throws Exception {
        guest.act(() -> {
            guest.forgetPackets();
            return guest.player().performCommand(command);
        });
        eventually(
                () -> guest.act(guest::chat).contains(text),
                "/" + command + " does not say " + text + ": " + guest.act(guest::chat));
    }
}
