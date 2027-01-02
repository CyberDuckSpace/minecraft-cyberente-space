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

import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.space.features.Feature;
import org.bukkit.Material;

/** What can be switched on and off in the sidebar: by admins for everybody, by each player for himself. */
enum SidebarPart {
    SERVER(Feature.SIDEBAR_SERVER, "sidebar-server", "scoreboard.part.server", Material.NAME_TAG),
    WORLD(Feature.SIDEBAR_WORLD, "sidebar-world", "scoreboard.part.world", Material.COMPASS),
    MONEY(Feature.SIDEBAR_MONEY, "sidebar-money", "scoreboard.part.money", Material.GOLD_NUGGET),
    MISSION(Feature.SIDEBAR_MISSION, "sidebar-mission", "scoreboard.part.mission", Material.WRITABLE_BOOK),
    /** No line of its own: what each line is, in front of its value. */
    NAMES(Feature.SIDEBAR_NAMES, "sidebar-names", "scoreboard.part.names", Material.OAK_SIGN);

    private final Feature usual;
    private final Setting<Boolean> choice;
    private final String nameKey;
    private final Material icon;

    /** @param id of the choice, saved for all servers, never changes */
    SidebarPart(Feature usual, String id, String nameKey, Material icon) {
        this.usual = usual;
        this.choice = Setting.flag(id, true);
        this.nameKey = nameKey;
        this.icon = icon;
    }

    /** What counts for players without a choice. */
    Feature usual() {
        return this.usual;
    }

    Setting<Boolean> choice() {
        return this.choice;
    }

    String nameKey() {
        return this.nameKey;
    }

    Material icon() {
        return this.icon;
    }
}
