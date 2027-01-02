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
package de.datenente.cyberente.space.upgrades;

import java.util.Locale;
import org.bukkit.Material;

/**
 * What can get better about devices. The same kind has the same name, picture and text everywhere; the numbers in the text are
 * the {@link Figure}s of the {@link DeviceValue}, in their order.
 */
public enum ValueKind {
    DAMAGE(Material.BLAZE_POWDER, "upgrade.damage.name", "upgrade.damage.effect"),
    /** Of a weapon that is no gun: how much more damage. */
    HIT(Material.BLAZE_POWDER, "upgrade.hit.name", "upgrade.hit.effect"),
    RANGE(Material.SPYGLASS, "upgrade.range.name", "upgrade.range.effect"),
    /** Between two shots. */
    PAUSE(Material.CLOCK, "upgrade.pause.name", "upgrade.pause.effect"),
    /** Through how many targets a shot goes. */
    PIERCE(Material.ARROW, "upgrade.pierce.name", "upgrade.pierce.effect"),
    /** In percent. */
    SPEED(Material.SUGAR, "upgrade.speed.name", "upgrade.speed.effect"),
    /** How heavy things can be. */
    STRENGTH(Material.ANVIL, "upgrade.strength.name", "upgrade.strength.effect"),
    /** How fast something is pulled up. */
    LIFT(Material.FEATHER, "upgrade.lift.name", "upgrade.lift.effect"),
    /** How many more at the same time. */
    TARGETS(Material.LEAD, "upgrade.targets.name", "upgrade.targets.effect"),
    /** How many blocks break at once. */
    AREA(Material.STONE, "upgrade.area.name", "upgrade.area.effect"),
    /** Like the enchantment. */
    LUCK(Material.RABBIT_FOOT, "upgrade.luck.name", "upgrade.luck.effect"),
    /** The seconds between two quacks, and how loud and deep they are. */
    QUACK(Material.GOAT_HORN, "upgrade.quack.name", "upgrade.quack.effect");

    private final Material icon;
    private final String nameKey;
    private final String effectKey;

    ValueKind(Material icon, String nameKey, String effectKey) {
        this.icon = icon;
        this.nameKey = nameKey;
        this.effectKey = effectKey;
    }

    /** In files and items, so it never changes. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Material icon() {
        return this.icon;
    }

    public String nameKey() {
        return this.nameKey;
    }

    public String effectKey() {
        return this.effectKey;
    }
}
