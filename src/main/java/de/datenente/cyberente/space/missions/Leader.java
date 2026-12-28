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
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/**
 * The people who hand out missions, each with their own ones. Another one needs an entry here, a name in {@code
 * messages.json} and missions with its id in {@code missions.json}.
 */
public enum Leader {
    LUNA("mission.leader.luna", NamedTextColor.AQUA, Home.MOON_STATION, 0),
    ARES("mission.leader.ares", NamedTextColor.RED, Home.MARS_STATION, 0),
    /** For missions on several planets. */
    ORION("mission.leader.orion", NamedTextColor.LIGHT_PURPLE, Home.LOBBY, 0);

    /** The buildings with a place for leaders. */
    public enum Home {
        MOON_STATION("mission.leader.place.moon", Planet.MOON),
        MARS_STATION("mission.leader.place.mars", Planet.MARS),
        LOBBY("mission.leader.place.lobby", null);

        private final String nameKey;
        private final @Nullable Planet planet;

        Home(String nameKey, @Nullable Planet planet) {
            this.nameKey = nameKey;
            this.planet = planet;
        }
    }

    private final String nameKey;
    private final NamedTextColor color;
    private final Home home;
    private final int aside;

    /** @param aside this many blocks to the left of the place in the building, seen from the front; free floor is needed */
    Leader(String nameKey, NamedTextColor color, Home home, int aside) {
        this.nameKey = nameKey;
        this.color = color;
        this.home = home;
        this.aside = aside;
    }

    /** In {@code missions.json}, in the database and the skin of the figure. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<Leader> byId(String id) {
        return Arrays.stream(values()).filter(leader -> leader.id().equals(id)).findFirst();
    }

    Home home() {
        return this.home;
    }

    int aside() {
        return this.aside;
    }

    /** Everybody who stands in a building. */
    static List<Leader> in(Home home) {
        return Arrays.stream(values()).filter(leader -> leader.home == home).toList();
    }

    /** Where this one stands, next to the others: {@code place} is the one of the building, looking into the room. */
    Location beside(Location place) {
        double yaw = Math.toRadians(place.getYaw());
        return place.clone().add(-Math.cos(yaw) * this.aside, 0, -Math.sin(yaw) * this.aside);
    }

    /** Who has the missions of a planet if they do not say more: the first one there. */
    static Leader on(Planet planet) {
        return Arrays.stream(values())
                .filter(leader -> leader.home.planet == planet)
                .findFirst()
                .orElseThrow();
    }

    /** The leaders from before there were different ones: both had all missions. */
    static Set<Leader> stationed() {
        return EnumSet.of(LUNA, ARES);
    }

    public NamedTextColor color() {
        return this.color;
    }

    public Component name(Messages messages) {
        return messages.text(this.nameKey).color(this.color);
    }

    /** The building this one stands in. */
    Component place(Messages messages) {
        return messages.text(this.home.nameKey);
    }
}
