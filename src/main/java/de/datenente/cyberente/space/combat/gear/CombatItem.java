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
package de.datenente.cyberente.space.combat.gear;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Arrays;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** What players fight with in space. Each one is made from a normal item and looks like it without the resource pack. */
public enum CombatItem {
    /** Pushes away who it hits. */
    BLADE("energy_blade", Material.IRON_SWORD, "combat.energy-blade.name", "combat.energy-blade.info"),
    /** Stops lasers too. */
    SHIELD("energy_shield", Material.SHIELD, "combat.energy-shield.name", "combat.energy-shield.info"),
    /** Keeps full for longer than a steak. */
    RATION("space_ration", Material.COOKED_BEEF, "combat.space-ration.name", "combat.space-ration.info"),
    /** Heals at once, then it needs a break. */
    MED_KIT("med_kit", Material.GOLDEN_APPLE, "combat.med-kit.name", "combat.med-kit.info");

    private final String id;
    private final Material material;
    private final NamespacedKey key;
    private final String nameKey;
    private final String loreKey;

    CombatItem(String id, Material material, String nameKey, String loreKey) {
        this.id = id;
        this.material = material;
        this.key = SpaceKeys.of(id);
        this.nameKey = nameKey;
        this.loreKey = loreKey;
    }

    /** Of the extra item, the recipe, the shop and the look in the resource pack. */
    public String id() {
        return this.id;
    }

    /** What it is made from. */
    public Material material() {
        return this.material;
    }

    /** The mark on the item, and its name in the resource pack. */
    NamespacedKey key() {
        return this.key;
    }

    String nameKey() {
        return this.nameKey;
    }

    String loreKey() {
        return this.loreKey;
    }

    /** Whether the item is one of these. */
    public boolean is(@Nullable ItemStack item) {
        return item != null
                && item.getType() == this.material
                && item.getPersistentDataContainer().has(this.key);
    }

    /** Which one the item is. */
    static Optional<CombatItem> of(@Nullable ItemStack item) {
        return Arrays.stream(values()).filter(each -> each.is(item)).findFirst();
    }
}
