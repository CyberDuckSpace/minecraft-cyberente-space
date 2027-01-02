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
package de.datenente.cyberente.space.scoreboard;

import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.Way;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.Nullable;

/**
 * What the sidebar of a player says. Two that are equal look the same, so nothing has to be sent.
 *
 * @param money with the currency; null if there is no money or it is not known yet
 * @param missions the accepted ones
 * @param position of the player; left out if no mission has coordinates in this world, so walking changes nothing
 */
record SidebarContent(
        String world,
        @Nullable Component money,
        List<MissionBoard.Active> missions,
        @Nullable Position position,
        Set<SidebarPart> parts) {

    /** The block a player is in, as F3 says it. */
    record Position(int x, int z) {}

    /** With everything. */
    SidebarContent(
            String world, @Nullable Component money, List<MissionBoard.Active> missions, @Nullable Position position) {
        this(world, money, missions, position, EnumSet.allOf(SidebarPart.class));
    }

    SidebarContent {
        if (!parts.contains(SidebarPart.MONEY)) money = null;
        if (!parts.contains(SidebarPart.MISSION)) missions = List.of();
        String here = world;
        boolean compared = missions.stream()
                .anyMatch(mission -> isHere(mission.target(), here) || isHere(mission.delivery(), here));
        position = compared ? Objects.requireNonNull(position) : null;
    }

    boolean has(SidebarPart part) {
        return this.parts.contains(part);
    }

    /** Coordinates only help in the world of the player. */
    static boolean isHere(@Nullable Way way, String world) {
        return way instanceof Way.At at && world.equals(at.world());
    }
}
