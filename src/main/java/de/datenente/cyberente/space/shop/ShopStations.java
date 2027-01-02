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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.bases.OfficialBase;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;

/**
 * Which goods somebody of the shop has, and what the stations are called. Admins choose it for the NPCs they place; the
 * choice is saved with the NPC as {@link ShopStation#id}, empty for the station it stands in. From any thread, except
 * for {@link #at(Location)}.
 */
final class ShopStations {

    private static final Comparator<ShopStation> BY_ID = Comparator.comparing(ShopStation::id);

    private final Messages messages;
    private final BaseDirectory bases;
    private final BaseSight sight;

    ShopStations(Messages messages, BaseDirectory bases, BaseSight sight) {
        this.sight = sight;
        this.messages = messages;
        this.bases = bases;
    }

    // region Choosing
    /** The side bases there are, by their id. */
    List<ShopStation> sideBases() {
        return this.bases.all().stream()
                .filter(base -> base.kind() == OfficialBase.Kind.SIDE)
                .map(base -> new ShopStation(BaseDirectory.baseId(base)))
                .distinct()
                .toList();
    }

    /** For the suggestions of the command. */
    List<String> targets() {
        return Stream.of(
                        Stream.of(ShopStation.EVERYWHERE.id()),
                        ShopStation.MAIN.stream().map(ShopStation::word),
                        sideBases().stream().map(base -> BaseDirectory.shortName(base.id())))
                .flatMap(names -> names)
                .toList();
    }

    /** Those with goods of their own that somebody knows, for {@code /shop base}. */
    List<String> places(CommandSender sender) {
        Stream<String> known = this.bases.all().stream()
                .filter(base -> base.kind() == OfficialBase.Kind.SIDE && this.sight.isKnown(sender, base))
                .map(base -> BaseDirectory.shortName(BaseDirectory.baseId(base)));
        return Stream.concat(ShopStation.MAIN.stream().map(ShopStation::word), known)
                .distinct()
                .toList();
    }

    /** By id or name. Empty if there is no such station or base. */
    Optional<ShopStation> findPlace(String typed) {
        return findTarget(typed)
                .filter(id -> !id.isEmpty() && !id.equals(ShopStation.EVERYWHERE.id()))
                .map(ShopStation::new);
    }

    /** By id or name; nothing is a choice, too. Empty for a base that does not exist. */
    Optional<String> findTarget(String typed) {
        String id = BaseDirectory.idOf(typed.strip());
        if (id.isEmpty()) return Optional.of(id);
        return Stream.concat(
                        Stream.concat(Stream.of(ShopStation.EVERYWHERE), ShopStation.MAIN.stream()),
                        sideBases().stream())
                .filter(station -> station.isCalled(id))
                .map(ShopStation::id)
                .findFirst();
    }
    // endregion

    /**
     * What an NPC with this target has. A base keeps its goods when it is gone; a name nobody knows any more counts as
     * no choice.
     */
    ShopStation of(String target, Location place) {
        return target.isEmpty() ? at(place) : ShopStation.byId(target).orElseGet(() -> at(place));
    }

    /** The station around a place. On the region of the place. */
    ShopStation at(Location place) {
        return this.bases
                .sideBaseAt(place.getBlock())
                .map(base -> new ShopStation(BaseDirectory.baseId(base)))
                .orElseGet(() -> ShopStation.of(place.getWorld()));
    }

    // region Names
    Component name(ShopStation station) {
        return station.planet().isPresent()
                ? this.bases.nameOf(BaseDirectory.warpId(station.id()))
                : this.messages.text(station.nameKey());
    }

    /** All of them, in the order of the menus. */
    Component names(Set<ShopStation> stations) {
        if (stations.contains(ShopStation.EVERYWHERE) || stations.containsAll(ShopStation.MAIN)) {
            return name(ShopStation.EVERYWHERE);
        }
        Stream<ShopStation> main = ShopStation.MAIN.stream().filter(stations::contains);
        Stream<ShopStation> others = stations.stream()
                .filter(station -> !ShopStation.MAIN.contains(station))
                .sorted(BY_ID);
        return Component.join(
                JoinConfiguration.commas(true),
                Stream.concat(main, others).map(this::name).toList());
    }
    // endregion
}
