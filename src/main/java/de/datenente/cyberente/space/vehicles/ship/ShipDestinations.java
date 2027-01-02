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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * The worlds a spaceship flies to: the space worlds that are switched on, and the main world as the earth as long as space has
 * none of its own.
 */
public final class ShipDestinations {

    private static final String KEY_PREFIX = "ufo.destination.";
    private static final String EARTH_KEY = "ufo.destination.earth";

    private final List<Kind> kinds;
    private final Predicate<World> hasTrade;

    /**
     * @param kinds the kinds of space worlds, in the order they are offered
     * @param hasTrade whether ships leave this world: not out of a minigame
     */
    public ShipDestinations(List<Kind> kinds, Predicate<World> hasTrade) {
        this.kinds = List.copyOf(kinds);
        this.hasTrade = hasTrade;
    }

    /**
     * A kind of space world.
     *
     * @param feature its name is in {@code ufo.destination.<word>}
     * @param open whether it is switched on
     * @param pads the landing places built in such a world, the best first; empty if there are none. On the global
     *     region
     */
    public record Kind(
            Feature feature, Predicate<World> isKind, BooleanSupplier open, Function<World, List<Location>> pads) {}

    /**
     * One choice.
     *
     * @param nameKey the key of its name
     * @param several there are more worlds like it: the name of the world is shown too
     * @param spots where to land, the best first; their height is the one of the ground there
     */
    public record Destination(World world, String nameKey, boolean several, List<Location> spots) {

        /** For {@code /vehicle fly}. */
        public String word() {
            return this.nameKey.substring(KEY_PREFIX.length());
        }

        /** What the ground is made of there. */
        public Material icon() {
            return switch (word()) {
                case "moon" -> Material.END_STONE;
                case "mars" -> Material.RED_SAND;
                case "space_station" -> Material.QUARTZ_BLOCK;
                case "end" -> Material.PURPUR_BLOCK;
                case "verdania" -> Material.MOSS_BLOCK;
                default -> Material.GRASS_BLOCK;
            };
        }

        public Component name(Messages messages) {
            String name = messages.raw(this.nameKey);
            return this.several
                    ? messages.text("ufo.destination.several", name, this.world.getName())
                    : messages.text("ufo.destination.single", name);
        }
    }

    /** Whether the main world is the earth: a server can have the lobby or the moon as its main world. */
    private boolean isEarth(World main, List<World> worlds) {
        boolean hasOther = this.kinds.stream()
                .filter(kind -> nameKey(kind.feature()).equals(EARTH_KEY))
                .anyMatch(kind -> kind.open().getAsBoolean() && worlds.stream().anyMatch(kind.isKind()));
        return !hasOther && this.kinds.stream().noneMatch(kind -> kind.isKind().test(main));
    }

    /** The words for all of them, whether they can be reached or not. */
    List<String> words() {
        return Stream.concat(Stream.of(EARTH_KEY), this.kinds.stream().map(kind -> nameKey(kind.feature())))
                .map(key -> key.substring(KEY_PREFIX.length()))
                .distinct()
                .toList();
    }

    /** What can be reached from a world. On the global region. */
    public List<Destination> from(World current) {
        if (!this.hasTrade.test(current)) return List.of();
        List<World> worlds = Bukkit.getWorlds();
        World main = worlds.getFirst();
        List<Destination> all = new ArrayList<>();
        if (isEarth(main, worlds)) {
            all.add(new Destination(main, EARTH_KEY, false, ShipLanding.around(main.getSpawnLocation())));
        }
        for (Kind kind : this.kinds) {
            if (!kind.open().getAsBoolean()) continue;
            List<World> same = worlds.stream().filter(kind.isKind()).toList();
            String nameKey = nameKey(kind.feature());
            same.forEach(world -> all.add(new Destination(world, nameKey, same.size() > 1, spots(kind, world))));
        }
        all.removeIf(destination -> destination.world().equals(current));
        return all;
    }

    public static String nameKey(Feature feature) {
        return KEY_PREFIX + feature.word();
    }

    /** Where a ship belongs in this world: the landing places, or around the spawn. On the global region. */
    List<Location> home(World world) {
        return this.kinds.stream()
                .filter(kind -> kind.isKind().test(world))
                .findFirst()
                .map(kind -> spots(kind, world))
                .orElseGet(() -> ShipLanding.around(world.getSpawnLocation()));
    }

    private static List<Location> spots(Kind kind, World world) {
        List<Location> pads = kind.pads().apply(world);
        return pads.isEmpty() ? ShipLanding.around(world.getSpawnLocation()) : pads;
    }
}
