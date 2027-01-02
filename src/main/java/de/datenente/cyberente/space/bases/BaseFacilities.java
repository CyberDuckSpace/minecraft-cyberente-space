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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * What there is in a base: what it was built of and who stands there, as long as the switch for it is on. Nothing is written down
 * for a single base, so new ones tell it by themselves. From any thread.
 */
final class BaseFacilities {

    /** In every color. */
    private static final String BED = "_BED";

    private final Messages messages;
    private final Features features;
    private final StationZone zone;
    private final BaseDirectory directory;
    private final BaseOffers offers;
    private final PlacedThings things;

    BaseFacilities(
            Messages messages,
            Features features,
            StationZone zone,
            BaseDirectory directory,
            BaseOffers offers,
            PlacedThings things) {
        this.messages = messages;
        this.features = features;
        this.zone = zone;
        this.directory = directory;
        this.offers = offers;
        this.things = things;
    }

    /** What somebody can use there, each in a word or two. */
    List<Component> in(OfficialBase base) {
        List<Component> all = new ArrayList<>();
        boolean isTown = base.kind() == OfficialBase.Kind.TOWN;
        if (shop(base).isPresent()) all.add(this.messages.text(isTown ? "base.has.market" : "base.has.shop"));
        Set<Material> built = built(base);
        boolean isOwn = base.kind() == OfficialBase.Kind.OWN;
        if (this.features.isOn(Feature.STORAGE) && (isOwn || built.contains(Material.CHEST))) {
            all.add(this.messages.text("base.has.storage"));
        }
        if (this.features.isOn(Feature.STATION_CHEST)
                && (built.contains(Material.TRAPPED_CHEST) || hasPlaced(base, PlacedThings.Kind.STATION_CHEST))) {
            all.add(this.messages.text("base.has.chest"));
        }
        if (built.stream().anyMatch(type -> type.name().endsWith(BED))) all.add(this.messages.text("base.has.beds"));
        addAirfield(all, airfield(base));
        boolean isAirless =
                Planet.of(base.place().getWorld()).filter(Planet::isAirless).isPresent();
        if (isAirless && (!isOwn || hasPlaced(base, PlacedThings.Kind.AIR_GENERATOR))) {
            all.add(this.messages.text("base.has.air"));
        }
        return List.copyOf(all);
    }

    /** Whether an admin has added it. */
    private boolean hasPlaced(OfficialBase base, PlacedThings.Kind kind) {
        Optional<StationZone.Station> station = this.zone.stationAt(base.place().getBlock());
        return station.isPresent()
                && this.things.in(base.place().getWorld(), kind).stream()
                        .anyMatch(block -> this.zone.stationAt(block).equals(station));
    }

    private Airfield airfield(OfficialBase base) {
        return base.kind() == OfficialBase.Kind.SPACE_STATION
                ? new Airfield(LobbyGenerator.docks(base.place().getWorld()), Optional.empty())
                : this.directory.airfield(base);
    }

    private void addAirfield(List<Component> all, Airfield field) {
        boolean hasShips = this.features.isOn(Feature.SHIPS);
        int pads = field.pads().size();
        if (pads > 0 && (hasShips || this.features.isOn(Feature.UFO))) {
            all.add(pads == 1 ? this.messages.text("base.has.pad") : this.messages.text("base.has.pads", pads));
        }
        if (field.runway().isPresent() && (hasShips || this.features.isOn(Feature.PLANES))) {
            all.add(this.messages.text("base.has.runway"));
        }
    }

    private Set<Material> built(OfficialBase base) {
        return this.zone
                .stationAt(base.place().getBlock())
                .map(this.zone::materials)
                .orElse(Set.of());
    }

    /** Shows the goods from anywhere. */
    Optional<Consumer<Player>> shop(OfficialBase base) {
        return this.offers.shop().in(base);
    }

    /** Who has missions there. */
    List<Component> leaders(OfficialBase base) {
        // All of its world is the station
        if (base.kind() == OfficialBase.Kind.SPACE_STATION) {
            World station = base.place().getWorld();
            return this.offers.leaders().in(place -> station.equals(place.getWorld()));
        }
        Optional<StationZone.Station> station = this.zone.stationAt(base.place().getBlock());
        if (station.isEmpty()) return List.of();
        return this.offers.leaders().in(place -> isPartOf(station.get(), place));
    }

    /** What can be played from there. */
    List<Component> games(OfficialBase base) {
        return base.kind() == OfficialBase.Kind.SPACE_STATION
                ? this.offers.games().get()
                : List.of();
    }

    private boolean isPartOf(StationZone.Station station, Location place) {
        return this.zone.stationAt(place.getBlock()).filter(station::equals).isPresent();
    }
}
