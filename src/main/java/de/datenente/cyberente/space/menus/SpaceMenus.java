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
package de.datenente.cyberente.space.menus;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.menu.PluginTab;
import de.datenente.cyberente.messages.Messages;
import org.bukkit.Material;

/** What the menus of this plugin have in common in {@code /settings}. */
public final class SpaceMenus {

    private static final String ID = "space";
    private static final String MISSIONS = "missions";
    private static final String SUIT = "suit";

    /** Never change it, the settings of the players are saved with it. There were only the races at first. */
    private static final String GAMES = "races";

    /** All plugins put their destinations there. */
    private static final String TRAVEL = "travel";

    /** Shops, storage and everything else that deals with items and money. */
    private static final String TRADE = "trade";

    private SpaceMenus() {}

    public static PluginTab tab(Messages messages) {
        return new PluginTab(ID, messages.text("settings.plugin.space"), MenuIcon.of(Material.ENDER_EYE));
    }

    /** For the leaders and {@code /mission}. */
    public static Menus missions(CyberEnteCore core, Messages messages) {
        return share(core, messages, MISSIONS, "settings.area.missions", Material.SUNFLOWER);
    }

    /** For the space suit and its bench, which has a window of its own as well. */
    public static MenuArea suit(CyberEnteCore core, Messages messages) {
        return area(core, messages, SUIT, "settings.area.suit", Material.NETHERITE_CHESTPLATE);
    }

    /** For {@code /game} and everything below it. */
    public static Menus games(CyberEnteCore core, Messages messages) {
        return share(core, messages, GAMES, "settings.area.games", Material.CLOCK);
    }

    private static Menus share(CyberEnteCore core, Messages messages, String id, String nameKey, Material icon) {
        return core.getMenus().in(area(core, messages, id, nameKey, icon));
    }

    private static MenuArea area(CyberEnteCore core, Messages messages, String id, String nameKey, Material icon) {
        MenuArea area = new MenuArea(id, messages.text(nameKey), MenuIcon.of(icon));
        return core.getMenuAreas().share(tab(messages), area);
    }

    /** For menus that ask where to go. */
    public static Menus travel(CyberEnteCore core, Messages messages) {
        MenuArea area = new MenuArea(TRAVEL, messages.text("settings.area.travel"), MenuIcon.of(Material.COMPASS));
        return core.getMenus().in(core.getMenuAreas().share(tab(messages), area));
    }

    /** For shops, storage, auction house and orders. */
    public static Menus trade(CyberEnteCore core, Messages messages) {
        MenuArea area = new MenuArea(TRADE, messages.text("settings.area.trade"), MenuIcon.of(Material.EMERALD));
        return core.getMenus().in(core.getMenuAreas().share(tab(messages), area));
    }
}
