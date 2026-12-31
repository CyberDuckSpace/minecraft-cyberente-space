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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.datacomponent.item.UseCooldown;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** The inventions as items: things of the game with a mark, the resource pack gives them their look. */
public final class InventionItems {

    /** On every invention: its id. Never change it. */
    private static final NamespacedKey KIND = SpaceKeys.of("invention");

    /** Between two quacks of the same player. */
    static final int QUACK_PAUSE_SECONDS = 8;

    private static final int WATER_LEVEL = 3;

    /** As much as boots of iron. */
    private static final int BOOTS_DURABILITY = 195;

    /** Green like the pond. */
    private static final Color BOOTS_COLOR = Color.fromRGB(0x4F9D5D);

    private final Messages messages;

    public InventionItems(Messages messages) {
        this.messages = messages;
    }

    /** For {@code /give}. */
    public void addTo(ExtraItems extras, BooleanSupplier enabled) {
        for (Invention invention : Invention.values()) {
            extras.add(invention.id(), enabled, () -> create(invention));
        }
    }

    public ItemStack create(Invention invention) {
        ItemStack item = ItemStack.of(invention.material());
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addString(SpaceKeys.of(invention.id()).asString()));
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.editMeta(meta -> {
            meta.itemName(this.messages.text(invention.nameKey()));
            meta.lore(this.messages.lines(invention.loreKey()).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, invention.id());
        });
        switch (invention) {
            case POND_BOOTS -> boots(item);
            case QUACKOPHONE -> quackophone(item);
            case FEATHER_UMBRELLA, WIND_UP_DUCKLING -> {}
        }
        return item;
    }

    /** The enchantment of the game, so they work without any task and on Bedrock as well. */
    private static void boots(ItemStack item) {
        item.addUnsafeEnchantment(Enchantment.DEPTH_STRIDER, WATER_LEVEL);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
        item.setData(DataComponentTypes.MAX_DAMAGE, BOOTS_DURABILITY);
        item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(BOOTS_COLOR));
        item.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay()
                        .addHiddenComponents(DataComponentTypes.ENCHANTMENTS, DataComponentTypes.DYED_COLOR));
    }

    /** Without an instrument the horn itself makes no sound. */
    private static void quackophone(ItemStack item) {
        item.unsetData(DataComponentTypes.INSTRUMENT);
        // Not together with other horns
        item.setData(
                DataComponentTypes.USE_COOLDOWN,
                UseCooldown.useCooldown(QUACK_PAUSE_SECONDS).cooldownGroup(SpaceKeys.of(Invention.QUACKOPHONE.id())));
    }

    /** Empty for all other items. */
    public static Optional<Invention> of(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return Optional.empty();
        String id = item.getPersistentDataContainer().get(KIND, PersistentDataType.STRING);
        return Arrays.stream(Invention.values())
                .filter(invention -> invention.id().equals(id))
                .findFirst();
    }

    static boolean is(@Nullable ItemStack item, Invention invention) {
        return of(item).filter(invention::equals).isPresent();
    }
}
