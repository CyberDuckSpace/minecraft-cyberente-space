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

import de.datenente.cyberente.space.bases.own.OwnBase;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.warps.StationWarps;
import java.util.Arrays;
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
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The bases players can ask about at the moment: the Space Station, those of the planets and the town, each with its own switch.
 * What the {@link BaseSight} hides is only counted: where it stands is for the players to find out. From any thread.
 */
final class KnownBases {

    /** What the Space Station was called up to 2.10. */
    private static final String OLD_STATION = "lobby";

    /** Behind the planet in the names of the main stations. */
    private static final String STATION = "_station";

    private final BaseDirectory directory;
    private final Predicate<Planet> enabled;
    private final Supplier<List<OfficialBase>> others;
    private final BaseSight sight;

    /**
     * @param enabled whether the bases of a planet are shown
     * @param others the ones that are not in the directory, as long as they are there
     */
    KnownBases(
            BaseDirectory directory, Predicate<Planet> enabled, Supplier<List<OfficialBase>> others, BaseSight sight) {
        this.directory = directory;
        this.enabled = enabled;
        this.others = others;
        this.sight = sight;
    }

    /** Every id once: the one in the world of the player, if several worlds have it. The Space Station comes first. */
    Collection<OfficialBase> known(CommandSender sender) {
        World here = sender instanceof Player player ? player.getWorld() : null;
        Map<String, OfficialBase> known = new LinkedHashMap<>();
        existing()
                .filter(base -> this.sight.isKnown(sender, base))
                .sorted(Comparator.comparing((OfficialBase base) -> base.kind() != OfficialBase.Kind.SPACE_STATION)
                        .thenComparing(base -> !base.place().getWorld().equals(here)))
                .forEach(base -> known.putIfAbsent(base.id(), base));
        return known.values();
    }

    /** Also those nobody knows of. */
    Stream<OfficialBase> existing() {
        return Stream.concat(onPlanets(), this.others.get().stream());
    }

    private Stream<OfficialBase> onPlanets() {
        return this.directory.all().stream()
                .filter(base ->
                        Planet.of(base.place().getWorld()).filter(this.enabled).isPresent());
    }

    /** How many bases of these worlds somebody does not know yet. */
    long hidden(CommandSender sender, Predicate<World> where) {
        return existing()
                .filter(base -> where.test(base.place().getWorld()) && !this.sight.isKnown(sender, base))
                .count();
    }

    /** By one of its {@link #names}. Says nothing else about a base that is hidden than about one that does not exist. */
    Optional<OfficialBase> find(CommandSender sender, String typed) {
        return named(known(sender).stream(), typed);
    }

    /** The same, also for hidden ones. */
    Optional<OfficialBase> findAny(String typed) {
        return named(existing(), typed);
    }

    private static Optional<OfficialBase> named(Stream<OfficialBase> bases, String typed) {
        String wanted = typed.toLowerCase(Locale.ROOT);
        return bases.filter(base -> names(base).contains(wanted)).findFirst();
    }

    /** Whether it is still there and switched on. */
    boolean isOpen(OfficialBase base) {
        return switch (base.kind()) {
            case MAIN, SIDE ->
                Planet.of(base.place().getWorld()).filter(this.enabled).isPresent();
            case OWN -> onPlanets().anyMatch(other -> other.id().equals(base.id()));
            case SPACE_STATION, TOWN ->
                this.others.get().stream().anyMatch(other -> other.id().equals(base.id()));
        };
    }

    /** Whether a new base cannot be called like this: another one is, or a word of the command. */
    boolean isTaken(String word) {
        boolean isReserved = Stream.of(StationWarps.SPACE_STATION, OLD_STATION, BasesCommand.ADMIN, BaseGuide.COMPASS)
                        .anyMatch(word::equals)
                || Arrays.stream(Planet.values())
                        .anyMatch(planet -> word.equals(planet.id()) || word.equals(planet.id() + STATION))
                || BaseDirectory.planetOf(word).isPresent();
        return isReserved
                || Stream.concat(this.directory.all().stream(), this.others.get().stream())
                        .anyMatch(base -> names(base).contains(word));
    }

    // region Names
    /** What players read and type: {@code space_station}, {@code moon_station}, {@code aurora} or {@code quakenburg}. */
    static String word(OfficialBase base) {
        return names(base).getFirst();
    }

    /** The word first, then what means it as well: a side base by its warp, a main station by its planet. */
    static List<String> names(OfficialBase base) {
        return switch (base.kind()) {
            case MAIN ->
                Stream.concat(Stream.of(base.id()), Planet.of(base.place().getWorld()).map(Planet::id).stream())
                        .toList();
            case SIDE -> List.of(BaseDirectory.baseId(base), base.id());
            case OWN ->
                List.of(OwnBase.word(PlainTextComponentSerializer.plainText().serialize(base.name())), base.id());
            case SPACE_STATION -> List.of(base.id(), OLD_STATION);
            case TOWN -> List.of(base.id());
        };
    }
    // endregion
}
