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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.cable.CableStation;
import de.datenente.cyberente.space.town.residents.Ducks;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A real player meets the ducks of the finished town: he has no pack, so he sees chickens.
 */
final class TownVisitChecks {

    private static final String DIALOG = "ClientboundShowDialogPacket";
    private static final String FRIDOLIN = "tour_pond";

    private final SpaceServerTest server;
    private final World earth;
    private final int[] middle;
    private final TownLayout layout = TownBlueprint.create().layout();

    /** @param middle of the town, on its ground */
    TownVisitChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.earth = earth;
        this.middle = middle;
    }

    void run() throws Exception {
        this.server.space("enable shop");
        this.server.space("enable missions");
        this.server.space("enable station_shops");
        try (TestPlayer guest = TestPlayer.joined(this.server, "DuckFriend");
                TestPlayer other = TestPlayer.joined(this.server, "DuckWatcher")) {
            greets(guest);
            readsSign(guest);
            opens(guest, "hall", "Teekränzchen");
            for (TownLayout.Spot stall : this.layout.spots(Kind.STALL).subList(0, 4)) {
                opens(guest, stall.id(), "Entenmarkt");
            }
            opens(guest, "bank", "Bank");
            opens(guest, FRIDOLIN, "Teichrennen");
            opens(guest, "workshop", "Erfindungen bauen");
            opens(guest, FRIDOLIN, "Führung starten");
            guides(guest, other);
        } finally {
            this.server.space("disable station_shops");
            this.server.space("disable missions");
            this.server.space("disable shop");
        }
    }

    private void greets(TestPlayer guest) throws Exception {
        guest.teleport(spot(TownBlueprint.ARRIVAL));
        eventually(() -> guest.act(() -> guest.chat()).contains("willkommen in Quakenburg"), "no greeting");
        forget(guest);
        Thread.sleep(3000);
        isTrue(!guest.act(() -> guest.chat()).contains("willkommen"), "he greets twice");
    }

    /** Only who wants to change a sign hears that everything is protected. */
    private void readsSign(TestPlayer guest) throws Exception {
        BlockPos pos = TownBlueprint.create().blocks().entrySet().stream()
                .filter(block -> block.getValue().contains("_wall_sign"))
                .map(Map.Entry::getKey)
                // Those call the gondola
                .filter(sign -> Stream.of(CableStation.values())
                        .noneMatch(station -> station.signs().contains(sign)))
                .findFirst()
                .orElseThrow();
        Location place =
                new Location(this.earth, this.middle[0] + pos.x(), this.middle[1] + pos.y(), this.middle[2] + pos.z());
        guest.teleport(place.clone().add(0.5, 0, 0.5));
        isTrue(Tag.ALL_SIGNS.isTagged(guest.act(() -> place.getBlock().getType())), "no sign");
        isTrue(!clicksSign(guest, place, null).contains("geschützt"), "a word about building");
        isTrue(clicksSign(guest, place, ItemStack.of(Material.RED_DYE)).contains("geschützt"), "nothing with a dye");
    }

    /** @return what is over his hotbar then */
    private static String clicksSign(TestPlayer guest, Location place, @Nullable ItemStack item) throws Exception {
        guest.act(() -> {
            guest.player().getInventory().setItemInMainHand(item);
            guest.forgetPackets();
            guest.rightClick(place.getBlock());
            return true;
        });
        // Paper sends it at the end of the tick
        Thread.sleep(300);
        return guest.act(() -> {
            guest.player().getInventory().setItemInMainHand(null);
            return guest.actionBar();
        });
    }

    /** What the duck at this spot offers. */
    private void opens(TestPlayer guest, String spot, String offer) throws Exception {
        forget(guest);
        click(guest, spot);
        eventually(() -> guest.act(() -> guest.content(DIALOG)).contains(offer), "no " + offer + " at " + spot);
    }

    /** Walks to the duck and clicks the chicken he sees there. */
    void click(TestPlayer guest, String spot) throws Exception {
        Location place = spot(spot);
        guest.teleport(place.clone().add(1, 0, 0));
        eventually(() -> guest.act(() -> figures(guest, place).findAny().isPresent()), "nobody is seen at " + spot);
        guest.act(() -> {
            guest.rightClick(figures(guest, place).findAny().orElseThrow());
            return true;
        });
    }

    /** Chickens that this player sees near a place. */
    private static Stream<Chicken> figures(TestPlayer guest, Location place) {
        return place.getWorld().getNearbyEntitiesByType(Chicken.class, place, 0.7).stream()
                .filter(TownVisitChecks::isDuck)
                .filter(chicken -> !chicken.isInvisible() && guest.player().canSee(chicken));
    }

    private static boolean isDuck(Entity entity) {
        return entity.getPersistentDataContainer().has(Ducks.MARK);
    }

    /** Each has his own Fridolin, and nobody has two. */
    private void guides(TestPlayer guest, TestPlayer other) throws Exception {
        Location pond = spot(FRIDOLIN);
        other.teleport(pond.clone().add(2, 0, 0));
        guest.teleport(pond.clone().add(1, 0, 0));
        eventually(() -> fridolins(guest, pond) == 1 && fridolins(other, pond) == 1, "Fridolin is not there");
        // The very same one: ducks on their way pass here, and a lost one would come again
        Chicken resident = guest.act(() -> carriers(pond, 1).stream()
                .min(Comparator.comparingDouble(chicken -> chicken.getLocation().distanceSquared(pond)))
                .orElseThrow());
        int before = carriers(pond).size();
        guest.act(() -> guest.player().performCommand("town tour"));
        eventually(() -> carriers(pond).size() == before + 1, "no other Fridolin comes");
        eventually(() -> fridolins(guest, pond) == 1 && fridolins(other, pond) == 1, "somebody sees two or none");
        forget(guest);
        // He tells about the pond at once, then walks to the harbour and waits on the way
        eventually(() -> guest.act(() -> guest.chat()).contains("Ich warte auf dich"), "he does not wait");
        asksBefore(guest, other, pond);
        guest.quit();
        eventually(() -> carriers(pond).size() == before, "his Fridolin stays");
        isTrue(other.act(() -> resident.isValid() && other.player().canSee(resident)), "the other one is gone, too");
    }

    /** A right click wants to skip a stop, a hit to end the tour. Without the answer nothing happens. */
    private void asksBefore(TestPlayer guest, TestPlayer other, Location pond) throws Exception {
        Chicken guide = guest.act(() -> carriers(pond, 2 * TownBlueprint.RADIUS).stream()
                .filter(chicken ->
                        guest.player().canSee(chicken) && !other.player().canSee(chicken))
                .findAny()
                .orElseThrow());
        guest.teleport(guide.getLocation());
        forget(guest);
        guest.act(() -> {
            guest.rightClick(figure(guest, guide));
            return true;
        });
        eventually(() -> guest.act(() -> guest.content(DIALOG)).contains("Halt überspringen"), "no question to skip");
        forget(guest);
        guest.act(() -> {
            guest.hit(figure(guest, guide));
            return true;
        });
        eventually(() -> guest.act(() -> guest.content(DIALOG)).contains("wirklich abbrechen"), "no question to stop");
        isTrue(guest.act(guide::isValid), "he goes without an answer");
    }

    private static Chicken figure(TestPlayer guest, Chicken carrier) {
        return figures(guest, carrier.getLocation()).findAny().orElse(carrier);
    }

    /** How many a player sees close to the pond; the other ducks are elsewhere. */
    private long fridolins(TestPlayer guest, Location pond) throws Exception {
        return guest.act(() -> carriers(pond, 1).stream()
                .filter(chicken -> guest.player().canSee(chicken))
                .count());
    }

    private Collection<Chicken> carriers(Location pond) throws Exception {
        return this.server.at(pond, () -> carriers(pond, 2 * TownBlueprint.RADIUS));
    }

    private static List<Chicken> carriers(Location place, double radius) {
        return place.getWorld().getNearbyEntitiesByType(Chicken.class, place, radius).stream()
                .filter(TownVisitChecks::isDuck)
                .filter(Entity::isInvisible)
                .toList();
    }

    private void forget(TestPlayer guest) throws Exception {
        guest.act(() -> {
            guest.forgetPackets();
            return true;
        });
    }

    private Location spot(String id) {
        BlockPos pos = this.layout.spot(id).orElseThrow().feet();
        return new Location(
                this.earth, this.middle[0] + pos.x() + 0.5, this.middle[1] + pos.y(), this.middle[2] + pos.z() + 0.5);
    }
}
