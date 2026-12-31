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
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** Paper with a mark and the look from the resource pack. */
public class PaperItem implements MissionItem {

    private static final Material MATERIAL = Material.PAPER;

    /**
     * How it looks.
     *
     * @param model in the resource pack
     */
    public record Look(NamespacedKey model, String nameKey, String loreKey) {}

    private final Messages messages;
    private final NamespacedKey mark;
    private final Look look;
    private final BooleanSupplier available;

    /**
     * @param mark never change it: the items of the players have it
     * @param available whether there is a way to get it at the moment
     */
    public PaperItem(Messages messages, NamespacedKey mark, Look look, BooleanSupplier available) {
        this.messages = messages;
        this.mark = mark;
        this.look = look;
        this.available = available;
    }

    @Override
    public Component name() {
        return this.messages.text(this.look.nameKey());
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
            meta.lore(this.messages.lines(this.look.loreKey()).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setItemModel(this.look.model());
            meta.getPersistentDataContainer().set(this.mark, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    @Override
    public boolean matches(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(this.mark);
    }
}
