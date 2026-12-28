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
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jspecify.annotations.Nullable;

/** The people who hand out missions, each with their own ones. */
public enum Leader {
    /** In the moon station. */
    LUNA("mission.leader.luna", "mission.leader.place.moon", NamedTextColor.AQUA, Planet.MOON),
    /** In the station on Mars. */
    ARES("mission.leader.ares", "mission.leader.place.mars", NamedTextColor.RED, Planet.MARS),
    /** In the lobby, for missions on several planets. */
    ORION("mission.leader.orion", "mission.leader.place.lobby", NamedTextColor.LIGHT_PURPLE, null);

    private final String nameKey;
    private final String placeKey;
    private final NamedTextColor color;
    private final @Nullable Planet planet;

    Leader(String nameKey, String placeKey, NamedTextColor color, @Nullable Planet planet) {
        this.nameKey = nameKey;
        this.placeKey = placeKey;
        this.color = color;
        this.planet = planet;
    }

    /** In {@code missions.json}, in the database and the skin of the figure. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<Leader> byId(String id) {
        return Arrays.stream(values()).filter(leader -> leader.id().equals(id)).findFirst();
    }

    /** Who stands on a planet. */
    static Leader on(Planet planet) {
        return Arrays.stream(values())
                .filter(leader -> leader.planet == planet)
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
        return messages.text(this.placeKey);
    }
}
