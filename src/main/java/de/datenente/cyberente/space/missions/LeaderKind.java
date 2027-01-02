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
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.NpcLook;
import java.util.function.BooleanSupplier;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * A leader admins place with {@code /npc create missions luna} or the item of {@code /build}, in addition to the one who
 * stands in the station by herself. Her missions are the same everywhere.
 */
final class LeaderKind implements NpcKind {

    private static final String PREFIX = "missions ";

    private static final Color CLOTHES = Color.fromRGB(0xE0_A8_2E);

    /** Buttons of the menu only work this close (blocks). */
    private static final double REACH = 10;

    private final Messages messages;
    private final MissionDesk desk;
    private final Leader leader;
    private final BooleanSupplier enabled;

    LeaderKind(Messages messages, MissionDesk desk, Leader leader, BooleanSupplier enabled) {
        this.messages = messages;
        this.desk = desk;
        this.leader = leader;
        this.enabled = enabled;
    }

    static String id(Leader leader) {
        return PREFIX + leader.id();
    }

    /** Whether it is the id of one of these. */
    static boolean isOne(String kind) {
        return kind.startsWith(PREFIX);
    }

    @Override
    public String id() {
        return id(this.leader);
    }

    @Override
    public NpcLook look(String target) {
        return new NpcLook(this.leader.name(this.messages), this.messages.text("mission.leader.description"), CLOTHES);
    }

    @Override
    public void click(Player player, String target) {
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(player, "mission.disabled");
            return;
        }
        Location here = player.getLocation();
        this.desk.visit(player, new Talk(this.leader, () -> isNear(player, here)));
    }

    private boolean isNear(Player player, Location place) {
        return this.enabled.getAsBoolean()
                && place.getWorld().equals(player.getWorld())
                && place.distanceSquared(player.getLocation()) <= REACH * REACH;
    }
}
