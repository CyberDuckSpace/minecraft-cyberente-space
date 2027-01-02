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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.menu.AreaStyle;
import de.datenente.cyberente.menu.ExtraStyle;
import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.SettingStore;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * How a player uses vehicles, chosen in {@code /settings}: with a picture in the bar for each action, which is the standard, or
 * with a single one that opens the menu, as chest, form or in the chat. On their thread.
 */
public final class ControlStyle {

    private static final String AREA = "vehicles";
    private static final String BAR = "bar";

    private final SettingStore store;
    private final ExtraStyle bar;
    private final MenuArea area;

    public ControlStyle(SettingStore store, Messages messages) {
        this.store = store;
        this.bar = new ExtraStyle(BAR, messages.text("controls.style.bar"), MenuIcon.of(Material.ITEM_FRAME));
        this.area = new MenuArea(AREA, messages.text("controls.title"), MenuIcon.of(Material.MINECART), this.bar);
    }

    /** To be added to the {@code MenuAreas}. */
    public MenuArea area() {
        return this.area;
    }

    /** Whether the bar only has the picture for the menu. */
    public boolean isOneItem(Player player) {
        return chosen(player) instanceof MenuStyle;
    }

    AreaStyle chosen(Player player) {
        return this.area.chosen(player).orElse(this.bar);
    }

    /** The bar first. */
    List<AreaStyle> all(Player player) {
        return this.area.styles(player).reversed();
    }

    void choose(Player player, AreaStyle style) {
        this.store.choose(player, this.area.setting(), style.id());
    }

    /** Somebody wanted a single picture before {@code /settings} had it. */
    void takeOverOneItem(Player player) {
        if (this.area.setting().chosen(player).isEmpty()) choose(player, MenuStyle.of(player));
    }
}
