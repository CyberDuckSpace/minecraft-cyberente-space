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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/**
 * The people who hand out missions, each with their own ones. Another one needs a constant here and a name in {@code
 * messages.json}, or a plugin that registers it, and missions with its id in {@code missions.json}. In the order they were
 * registered.
 */
public final class Leader implements Comparable<Leader> {

    private static final List<Leader> ALL = new CopyOnWriteArrayList<>();

    /** Fits into the column of the database. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,32}");

    public static final Leader LUNA = builtIn("luna", "mission.leader.luna", NamedTextColor.AQUA, Home.MOON_STATION);
    public static final Leader ARES = builtIn("ares", "mission.leader.ares", NamedTextColor.RED, Home.MARS_STATION);

    public static final Leader GAIA = builtIn("gaia", "mission.leader.gaia", NamedTextColor.GREEN, Home.EARTH_STATION);

    public static final Leader SILVA =
            builtIn("silva", "mission.leader.silva", NamedTextColor.DARK_AQUA, Home.VERDANIA_STATION);

    /** For missions on several planets. */
    public static final Leader ORION =
            builtIn("orion", "mission.leader.orion", NamedTextColor.LIGHT_PURPLE, Home.LOBBY);

    /** The mayor of the town. One of its ducks, so nobody else appears for her. */
    public static final Leader MATHILDE =
            builtIn("mathilde", "mission.leader.mathilde", NamedTextColor.GOLD, Home.QUAKENBURG);

    /** The buildings with a place for leaders. */
    public enum Home {
        MOON_STATION("mission.leader.place.moon", Planet.MOON),
        MARS_STATION("mission.leader.place.mars", Planet.MARS),
        EARTH_STATION("mission.leader.place.earth", Planet.EARTH),
        VERDANIA_STATION("mission.leader.place.verdania", Planet.VERDANIA),
        LOBBY("mission.leader.place.space-station", null),
        /** On the earth, but not in its station. */
        QUAKENBURG("mission.leader.place.quakenburg", null);

        private final String nameKey;
        private final @Nullable Planet planet;

        Home(String nameKey, @Nullable Planet planet) {
            this.nameKey = nameKey;
            this.planet = planet;
        }
    }

    private final String id;
    private final Function<Messages, Component> name;
    private final Home home;
    private final int aside;

    private Leader(String id, Function<Messages, Component> name, Home home, int aside) {
        if (!ID.matcher(id).matches()) throw new IllegalArgumentException("a leader needs a-z, 0-9 and _: " + id);
        this.id = id;
        this.name = name;
        this.home = home;
        this.aside = aside;
    }

    /**
     * One of another plugin, for {@link Missions#registerLeader}.
     *
     * @param aside this many blocks to the left of the place in the building, seen from the front; free floor is needed. 0 is
     *     taken by the leader of the building
     */
    public static Leader of(String id, Component name, Home home, int aside) {
        return new Leader(id, messages -> name, home, aside);
    }

    private static Leader builtIn(String id, String nameKey, NamedTextColor color, Home home) {
        Leader leader = new Leader(id, messages -> messages.text(nameKey).color(color), home, 0);
        ALL.add(leader);
        return leader;
    }

    static synchronized void register(Leader leader) {
        for (Leader other : ALL) {
            if (other.id.equals(leader.id))
                throw new IllegalArgumentException("there is already a leader " + leader.id);
            if (other.home == leader.home && other.aside == leader.aside) {
                throw new IllegalArgumentException(leader.id + " would stand in " + other.id);
            }
        }
        ALL.add(leader);
    }

    static List<Leader> all() {
        return List.copyOf(ALL);
    }

    /** In {@code missions.json} and in the database. */
    public String id() {
        return this.id;
    }

    static Optional<Leader> byId(String id) {
        return ALL.stream().filter(leader -> leader.id.equals(id)).findFirst();
    }

    Home home() {
        return this.home;
    }

    int aside() {
        return this.aside;
    }

    /** The building of a planet for its leaders; empty if nobody hands out missions there. */
    static Optional<Home> homeOn(Planet planet) {
        return Arrays.stream(Home.values())
                .filter(home -> home.planet == planet)
                .findFirst();
    }

    /** Everybody who stands in a building. */
    static List<Leader> in(Home home) {
        return ALL.stream().filter(leader -> leader.home == home).toList();
    }

    /** Where this one stands, next to the others: {@code place} is the one of the building, looking into the room. */
    Location beside(Location place) {
        double yaw = Math.toRadians(place.getYaw());
        return place.clone().add(-Math.cos(yaw) * this.aside, 0, -Math.sin(yaw) * this.aside);
    }

    /** Who has the missions of a planet if they do not say more: the first one there. */
    static Leader on(Planet planet) {
        return ALL.stream()
                .filter(leader -> leader.home.planet == planet)
                .findFirst()
                .orElseThrow();
    }

    /** The leaders from before there were different ones: both had all missions. */
    static Set<Leader> stationed() {
        return Set.of(LUNA, ARES);
    }

    public Component name(Messages messages) {
        return this.name.apply(messages);
    }

    /** The building this one stands in. */
    Component place(Messages messages) {
        return messages.text(this.home.nameKey);
    }

    @Override
    public int compareTo(Leader other) {
        return Integer.compare(ALL.indexOf(this), ALL.indexOf(other));
    }

    @Override
    public String toString() {
        return this.id;
    }
}
