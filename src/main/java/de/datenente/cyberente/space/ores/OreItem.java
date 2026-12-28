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
package de.datenente.cyberente.space.ores;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** What a {@link PlanetOre} drops: paper with a mark and the look from the resource pack. */
public final class OreItem implements MissionItem {

    private static final Material MATERIAL = Material.PAPER;

    private final Messages messages;
    private final PlanetOre ore;
    private final BooleanSupplier available;
    private final NamespacedKey key;

    /** @param available whether its planet is switched on */
    public OreItem(Messages messages, PlanetOre ore, BooleanSupplier available) {
        this.messages = messages;
        this.ore = ore;
        this.available = available;
        this.key = SpaceKeys.of(ore.id());
    }

    /** In {@code missions.json}. */
    public static String keyOf(PlanetOre ore) {
        return SpaceKeys.of(ore.id()).asString();
    }

    @Override
    public Component name() {
        return this.messages.text(this.ore.nameKey());
    }

    @Override
    public Optional<Planet> planet() {
        return Planet.of(this.ore.planet());
    }

    @Override
    public boolean isAvailable() {
        return this.available.getAsBoolean();
    }

    @Override
    public ItemStack create(int amount) {
        ItemStack item = ItemStack.of(MATERIAL, amount);
        item.editMeta(meta -> {
            meta.displayName(name().decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines(this.ore.loreKey()).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            // The model has the same name
            meta.setItemModel(this.key);
            meta.getPersistentDataContainer().set(this.key, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    @Override
    public boolean matches(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(this.key);
    }
}
