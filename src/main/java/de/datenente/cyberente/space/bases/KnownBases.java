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

import de.datenente.cyberente.space.missions.Planet;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The bases players can ask about at the moment: those of the planets, and the town, each with its own switch. Side bases that
 * nobody has found are only counted: where they stand is for the players to find out. From any thread.
 */
final class KnownBases {

    private final BaseDirectory directory;
    private final Predicate<Planet> enabled;
    private final Supplier<Optional<OfficialBase>> town;

    /**
     * @param enabled whether the bases of a planet are shown
     * @param town empty while there is none
     */
    KnownBases(BaseDirectory directory, Predicate<Planet> enabled, Supplier<Optional<OfficialBase>> town) {
        this.directory = directory;
        this.enabled = enabled;
        this.town = town;
    }

    /** Every id once: the one in the world of the player, if several worlds have it. */
    Collection<OfficialBase> known(CommandSender sender) {
        World here = sender instanceof Player player ? player.getWorld() : null;
        Map<String, OfficialBase> known = new LinkedHashMap<>();
        Stream.concat(onPlanets().filter(OfficialBase::isFound), this.town.get().stream())
                .sorted(Comparator.comparing(base -> !base.place().getWorld().equals(here)))
                .forEach(base -> known.putIfAbsent(base.id(), base));
        return known.values();
    }

    private Stream<OfficialBase> onPlanets() {
        return this.directory.all().stream()
                .filter(base ->
                        Planet.of(base.place().getWorld()).filter(this.enabled).isPresent());
    }

    /** How many side bases nobody has found yet. */
    long hidden() {
        return onPlanets().filter(base -> !base.isFound()).count();
    }

    /** By one of its {@link #names}. Says nothing else about a base that nobody has found than about one that does not exist. */
    Optional<OfficialBase> find(CommandSender sender, String typed) {
        String wanted = typed.toLowerCase(Locale.ROOT);
        return known(sender).stream()
                .filter(base -> names(base).contains(wanted))
                .findFirst();
    }

    /** Whether it is still there and switched on. */
    boolean isOpen(OfficialBase base) {
        if (base.kind() == OfficialBase.Kind.TOWN) return this.town.get().isPresent();
        return Planet.of(base.place().getWorld()).filter(this.enabled).isPresent();
    }

    // region Names
    /** What players read and type: {@code moon_station}, {@code aurora} or {@code quakenburg}. */
    static String word(OfficialBase base) {
        return names(base).getFirst();
    }

    /** The word first, then what means it as well: a side base by its warp, a main station by its planet. */
    private static List<String> names(OfficialBase base) {
        return switch (base.kind()) {
            case MAIN ->
                Stream.concat(Stream.of(base.id()), Planet.of(base.place().getWorld()).map(Planet::id).stream())
                        .toList();
            case SIDE -> List.of(BaseDirectory.baseId(base), base.id());
            case TOWN -> List.of(base.id());
        };
    }
    // endregion
}
