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

import de.datenente.cyberente.space.features.Feature;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The menus of Space as the forms a Bedrock player gets. A form is gone after each click: whatever can be switched in one has to
 * show it again, with what is chosen now.
 */
final class BedrockMenuChecks {

    private static final List<Feature> NEEDED = List.of(
            Feature.SHOP,
            Feature.MISSIONS,
            Feature.SUIT,
            Feature.SUIT_MODULES,
            Feature.STORAGE,
            Feature.AUCTION,
            Feature.VEHICLE,
            Feature.CARS,
            Feature.SHIPS,
            Feature.RACES,
            Feature.RECIPES,
            Feature.WORLDS);

    /** What would leave the menus, or change the server. */
    private static final String[] NOT = {"Los!", "Annehmen", "annehmen", "Starten"};

    private final SpaceServerTest server;

    BedrockMenuChecks(SpaceServerTest server) {
        this.server = server;
    }

    private interface Scene {
        void play(BedrockPlayer player) throws Exception;
    }

    void run() {
        this.server.check("Bedrock: what has menus is switched on", () -> {
            for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
            String last = SpaceServerTest.FOLIA ? "worlds list" : "race";
            eventually(() -> this.server.isUsable(last), "/" + last + " is off");
        });
        check("/space features shows each switch as it is now", "Switch", this::switches);
        String race = "a race is set up click by click";
        if (SpaceServerTest.FOLIA) this.server.skip("Bedrock: " + race, "Folia cannot make the race world");
        else check(race, "Race", this::setsUpRace);
        check("a horn is chosen and marked", "Horn", this::choosesHorn);
        this.server.check("Bedrock: every form can be read and used", this::readsEveryForm);
        this.server.check("Bedrock: what has menus is switched off", () -> {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
        });
    }

    private void check(String name, String player, Scene scene) {
        this.server.check("Bedrock: " + name, () -> {
            try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, "Bed" + player)) {
                bedrock.client().act(() -> {
                    bedrock.player().setOp(true);
                    return true;
                });
                scene.play(bedrock);
            }
        });
    }

    // region Switches
    private void switches(BedrockPlayer player) throws Exception {
        player.command("space features");
        BedrockForm groups = player.form("Anklicken schaltet um");
        String group = groups.buttons().stream()
                .filter(label -> label.contains("Missionen") || label.contains("Welten") || label.contains("Sonstiges"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no group of switches: " + buttons(groups)));
        groups.press(group);
        BedrockForm switches = player.form("Anklicken schaltet um");
        String first = switches.buttons().stream()
                .filter(label -> label.contains(": an") || label.contains(": aus"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no switches: " + buttons(switches)));
        // Without its picture, which changes, too
        String name = first.substring(first.indexOf(' ') + 1, first.indexOf(": a"));
        boolean isOn = first.contains(": an");
        switches.press(first);
        BedrockForm changed = player.form(name + (isOn ? ": aus" : ": an"));
        isTrue(!changed.text().contains("Anklicken"), "no news: " + changed.text());
        // The old form does nothing any more
        switches.press(first);
        player.noForm();
        changed.press(name);
        player.form(name + (isOn ? ": an" : ": aus")).close();
        player.form("Anklicken schaltet um").close();
        player.noForm();
    }

    private static String buttons(BedrockForm form) {
        try {
            return String.join(" | ", form.buttons());
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    private void setsUpRace(BedrockPlayer player) throws Exception {
        player.command("race");
        player.form("Rennen erstellen").press("Rennen erstellen");
        for (String choice : List.of("Runden: ", "Länge: ", "Aussehen: ", "Strecke: ", "Mitfahren: ")) {
            BedrockForm before = player.form(choice);
            String now = button(before, choice);
            before.press(choice);
            String next = button(player.form(choice), choice);
            isTrue(!next.equals(now), "still " + next);
        }
        player.form("Runden: ").close();
        player.form("Rennen erstellen").close();
        player.noForm();
    }

    private static String button(BedrockForm form, String part) throws Exception {
        return form.buttons().stream()
                .filter(label -> label.contains(part))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no " + part + " in " + buttons(form)));
    }

    private void choosesHorn(BedrockPlayer player) throws Exception {
        player.command("vehicle");
        player.form("Steuerung").press("Hupe");
        player.form("Autos").press("Autos");
        BedrockForm horns = player.form("Hupe: Autos");
        String other = horns.buttons().stream()
                .filter(label -> !label.contains("✔") && !label.contains("Zurück"))
                .findFirst()
                .orElseThrow();
        horns.press(other);
        // The same name, now marked
        String name = other.substring(other.indexOf(' ') + 1);
        String chosen = button(player.form("Hupe: Autos"), name);
        isTrue(chosen.contains("✔"), "not marked: " + chosen);
        player.form("Hupe: Autos").close();
        player.form(name).close();
        player.form("Steuerung");
    }
    // endregion

    // region Every form
    /**
     * Where one player goes.
     *
     * @param not a button at the start that another player presses
     */
    private record Walk(String command, String... not) {}

    /** The menu of races has the most forms. */
    private static List<Walk> walks() {
        Stream<Walk> walks = Stream.of("shop", "mission", "mission level", "auction", "vehicle", "cyberente help")
                .map(Walk::new);
        Stream<Walk> races = SpaceServerTest.FOLIA
                ? Stream.empty()
                : Stream.of(
                        new Walk("game", "Rennen erstellen"), new Walk("game race", "Allein auf Zeit", "Bestzeiten"));
        return Stream.concat(walks, races).toList();
    }

    /** One player for each walk, all at the same time. Nobody comes or goes meanwhile: the others would read that. */
    private void readsEveryForm() throws Exception {
        List<Walk> walks = walks();
        List<BedrockPlayer> players = new ArrayList<>();
        List<String> seen = new CopyOnWriteArrayList<>();
        List<String> problems = new CopyOnWriteArrayList<>();
        try {
            for (Walk walk : walks) players.add(walker("BedWalk" + walks.indexOf(walk)));
            this.server.together(IntStream.range(0, walks.size())
                    .<Runnable>mapToObj(i -> () -> {
                        FormWalk walk = walk(players.get(i), walks.get(i), problems);
                        seen.addAll(walk.seen());
                        problems.addAll(walk.problems());
                    })
                    .toList());
        } finally {
            for (BedrockPlayer player : players) player.close();
        }
        this.server.getLogger().info("Forms on Bedrock: " + String.join("\n", seen));
        isTrue(seen.size() > 50, "only " + seen);
        isTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private BedrockPlayer walker(String name) throws Exception {
        BedrockPlayer player = BedrockPlayer.joined(this.server, name);
        // Too little for anything
        if (ServerTestPlugin.DATABASE) BedrockStationChecks.pay(player, 0);
        return player;
    }

    private static FormWalk walk(BedrockPlayer player, Walk walk, List<String> problems) {
        FormWalk forms = new FormWalk(
                player, Stream.concat(Stream.of(NOT), Stream.of(walk.not())).toArray(String[]::new));
        try {
            forms.from(walk.command());
        } catch (Exception | AssertionError failure) {
            problems.add("/" + walk.command() + ": " + failure);
        }
        return forms;
    }
    // endregion
}
