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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.residents.Ducks;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Chicken;
import org.bukkit.plugin.java.JavaPlugin;

/** A Bedrock player visits the finished town: he taps chickens and gets forms. */
final class BedrockTownChecks {

    private static final List<Feature> NEEDED = List.of(Feature.SHOP, Feature.MISSIONS, Feature.STATION_SHOPS);
    private static final long MONEY = 1000;

    private final SpaceServerTest server;
    private final World earth;
    private final int[] middle;
    private final TownLayout layout = TownBlueprint.create().layout();

    /** @param middle of the town, on its ground */
    BedrockTownChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.earth = earth;
        this.middle = middle;
    }

    void run() throws Exception {
        for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
        try {
            check("he is greeted without anything to click in the chat", "Hello", this::greets);
            check("the menu of the town and a tap on a duck start the tour", "Tour", this::asksForTour);
            check("he buys at the market once for each click", "Market", this::buys);
            check("a mission is taken once and given up after a yes", "Work", this::works);
        } finally {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
        }
    }

    private interface Scene {
        void play(BedrockPlayer guest) throws Exception;
    }

    private void check(String name, String guest, Scene scene) {
        this.server.check("Bedrock in the town: " + name, () -> {
            try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, "Bed" + guest)) {
                scene.play(bedrock);
            }
        });
    }

    private static MoneyService money() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();
    }

    /** With what to type instead of something to click. */
    private void greets(BedrockPlayer guest) throws Exception {
        guest.client().teleport(spot(TownBlueprint.ARRIVAL));
        guest.reads("willkommen in Quakenburg");
        guest.reads("/bases quakenburg tour startet die Führung");
        isTrue(!guest.chat().contains("[Führung"), "buttons in the chat: " + guest.chat());
    }

    private void asksForTour(BedrockPlayer guest) throws Exception {
        menu(guest);
        guest.form("Grüßen: an").press("Grüßen");
        guest.reads("nicht mehr an");
        menu(guest);
        guest.form("Grüßen: aus").press("Grüßen");
        guest.reads("grüßt dich wieder");
        menu(guest);
        BedrockForm menu = guest.form("Führung starten");
        menu.close();
        guest.form("Stadt der Enten").close();
        guest.noForm();
        Chicken resident = tap(guest, "tour_pond", "Fridolin");
        guest.form("Führung starten").press("Führung starten");
        guest.reads("Mir nach");
        eventually(() -> guest.client().act(() -> !guest.player().canSee(resident)), "he is there twice");
        // A tap on him asks first; the stop at the pond is not needed
        tap(guest, "tour_pond", "Fridolin");
        guest.form("Diesen Halt überspringen").press("Diesen Halt überspringen");
        guest.form("Halt überspringen: Teich").press("Überspringen");
        guest.reads("dann weiter");
        // Again from the form of before: no second guide
        menu.press("Führung starten");
        menu(guest);
        guest.form("Führung beenden").press("Führung beenden");
        guest.form("wirklich abbrechen").press("Weiter mit");
        menu(guest);
        guest.form("Führung beenden").press("Führung beenden");
        guest.form("wirklich abbrechen").press("Abbrechen");
        guest.reads("zu Ende");
        // Now he knows the tour: it goes on at the stop he wants
        guest.command("bases quakenburg tour");
        guest.form("Weitermachen: Hafen").press("Markt");
        guest.reads("Mir nach");
        menu(guest);
        guest.form("Führung beenden").press("Führung beenden");
        guest.form("Nächster Halt: Markt").press("Abbrechen");
        guest.reads("zu Ende");
    }

    /** What Fridolin offers, from the menu of the town. */
    private static void menu(BedrockPlayer guest) throws Exception {
        guest.command("bases quakenburg");
        guest.form("Stadt der Enten").press("Teichrennen und Begr\u00FC\u00DFung");
    }

    /**
     * A tap comes as an attack, and nobody is hurt by it.
     *
     * @param name of the duck: others may walk past
     * @return who was tapped
     */
    private Chicken tap(BedrockPlayer guest, String spot, String name) throws Exception {
        Location place = spot(spot);
        guest.client().teleport(place.clone().add(1, 0, 0));
        guest.forget();
        AtomicReference<Chicken> tapped = new AtomicReference<>();
        // Found and tapped in one go: a guide walks on
        eventually(
                () -> guest.client().act(() -> {
                    Chicken duck = figures(guest, place).stream()
                            // One that has just come may have no name yet
                            .filter(figure -> figure.customName() != null
                                    && PlainTextComponentSerializer.plainText()
                                            .serialize(figure.customName())
                                            .contains(name))
                            .findFirst()
                            .orElse(null);
                    if (duck == null) return false;
                    double health = duck.getHealth();
                    guest.tap(duck);
                    isTrue(duck.isValid() && duck.getHealth() == health, "the duck is hurt");
                    tapped.set(duck);
                    return true;
                }),
                name + " is not seen at " + spot);
        return tapped.get();
    }

    private static List<Chicken> figures(BedrockPlayer guest, Location place) {
        return place.getWorld().getNearbyEntitiesByType(Chicken.class, place, 0.7).stream()
                .filter(duck -> duck.getPersistentDataContainer().has(Ducks.MARK))
                .filter(duck -> !duck.isInvisible() && guest.player().canSee(duck))
                .toList();
    }

    private void buys(BedrockPlayer guest) throws Exception {
        BedrockStationChecks.pay(guest, MONEY);
        tap(guest, this.layout.spots(Kind.STALL).getFirst().id(), "Kathi");
        guest.form("Entenmarkt").press("Entenmarkt");
        guest.form("Die Zahl hinter dem Namen").press(0);
        BedrockForm goods = guest.form("Kaufen für");
        goods.press("Kaufen für");
        guest.form("Gekauft").close();
        long left = await(money().balance(guest.client().id()));
        isTrue(left < MONEY, "nothing paid");
        guest.form("Die Zahl hinter dem Namen");
        // An old form from far away
        guest.client().teleport(spot(TownBlueprint.ARRIVAL));
        goods.press(1);
        guest.reads("nur bei Nova");
        isTrue(await(money().balance(guest.client().id())) == left, "paid from far away");
    }

    /** Takes a mission, looks at it and gives it up. */
    private void works(BedrockPlayer guest) throws Exception {
        tap(guest, "hall", "Mathilde");
        BedrockForm leader = guest.form("Teekränzchen");
        String mission = leader.buttons().stream()
                .filter(label -> !label.contains("gesperrt") && !label.contains("Tagesmission"))
                .findFirst()
                .orElseThrow();
        String name = mission.substring(mission.indexOf(' ') + 1);
        leader.press(mission);
        BedrockForm offer = guest.form("Mission annehmen");
        offer.close();
        guest.form("Teekränzchen").press(name);
        offer = guest.form("Mission annehmen");
        offer.press("Mission annehmen");
        eventually(() -> accepted(guest).contains(name), "not accepted");
        offer.press("Mission annehmen");
        guest.command("mission");
        BedrockForm own = guest.form("Deine Level");
        long count =
                own.buttons().stream().filter(label -> label.contains(name)).count();
        isTrue(count == 1, "accepted " + count + " times");
        own.press(name);
        guest.form("Abbrechen").press("Abbrechen");
        // The X means no
        guest.form("Es kostet nichts").close();
        guest.form("Deine Level").press(name);
        guest.form("Abbrechen").press("Abbrechen");
        BedrockForm sure = guest.form("Es kostet nichts");
        sure.press("Ja, abbrechen");
        guest.reads("ist abgebrochen");
        sure.press("Ja, abbrechen");
        guest.noForm();
        isTrue(!accepted(guest).contains(name), "still accepted");
        int parcels = guest.client().act(() -> {
            int found = 0;
            for (var item : guest.player().getInventory().getContents()) {
                if (item != null && item.getType() == Material.PAPER) found++;
            }
            return found;
        });
        isTrue(parcels == 0, "something of the mission stays");
    }

    private String accepted(BedrockPlayer guest) throws Exception {
        guest.command("mission");
        BedrockForm form = guest.newest();
        return form == null ? guest.chat() : form.all(" | ");
    }

    private Location spot(String id) {
        var pos = this.layout.spot(id).orElseThrow().feet();
        return new Location(
                this.earth, this.middle[0] + pos.x() + 0.5, this.middle[1] + pos.y(), this.middle[2] + pos.z() + 0.5);
    }
}
