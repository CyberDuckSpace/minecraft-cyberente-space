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
package de.datenente.cyberente.space.tools;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.Tool;
import de.datenente.cyberente.space.upgrades.Device;
import de.datenente.cyberente.space.upgrades.LevelTag;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.Levels;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A device players hold in the hand and that does something when they click. The own one stays, the one of a mission is
 * {@link Gear}. The resource pack knows it by its id. The suit bench can give the own one levels.
 */
public class HandTool implements LeveledItem {

    /** Does nothing on its own. Without the resource pack it still looks like a tool. */
    public static final Material MATERIAL = Material.BREEZE_ROD;

    /** What a gun is instead in the hand of a Java player: only a crossbow is held with both arms. */
    public static final Material AIMED = Material.CROSSBOW;

    /** From the eyes to the hand (blocks). */
    private static final double FORWARD = 0.7;

    private static final double RIGHT = 0.35;
    private static final double DOWN = 0.35;

    /** Of all tools, see {@link LeveledItem}. */
    private static final LevelTag LEVELS = new LevelTag(SpaceKeys.of("tool_level"), SpaceKeys.of("tool_levels"));

    private final Messages messages;
    private final String id;
    private final NamespacedKey key;
    private final String nameKey;
    private final String loreKey;
    private final Device device;

    /**
     * @param id of the extra item and of the look in the resource pack
     * @param device what can get better about it
     */
    protected HandTool(Messages messages, String id, String nameKey, String loreKey, Device device) {
        this.messages = messages;
        this.id = id;
        this.key = SpaceKeys.of(id);
        this.nameKey = nameKey;
        this.loreKey = loreKey;
        this.device = device;
    }

    /** One to keep. */
    public final ItemStack create() {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(name().decoration(TextDecoration.ITALIC, false));
            meta.lore(upright(lore()));
            mark(meta);
        });
        return item;
    }

    /**
     * One that is only lent.
     *
     * @param run of a mission, see {@link Gear}
     */
    public final ItemStack lend(String run) {
        ItemStack item = Gear.create(MATERIAL, run, name(), lore(), null);
        item.editMeta(this::mark);
        return item;
    }

    /**
     * For a mission: players can have their own one.
     *
     * @param run see {@link #lend}
     */
    public final Tool asTool(String run) {
        return new Tool(this.id, name(), this::is, () -> lend(run));
    }

    // region Levels
    /** What is lent goes back: nobody pays for that. */
    @Override
    public final boolean takesLevel(ItemStack item) {
        return is(item) && !Gear.isGear(item) && LEVELS.isReadable(item.getPersistentDataContainer());
    }

    @Override
    public final Levels levels(ItemStack item) {
        return is(item) ? LEVELS.read(item.getPersistentDataContainer()) : Levels.NONE;
    }

    @Override
    public final ItemStack withLevels(ItemStack item, Levels levels) {
        ItemStack better = item.clone();
        better.editMeta(meta -> {
            LEVELS.write(meta.getPersistentDataContainer(), levels);
            List<Component> lines = new ArrayList<>(lore());
            lines.add(this.device.text(this.messages, levels));
            meta.lore(upright(lines));
        });
        return better;
    }

    private static List<Component> upright(List<Component> lines) {
        return lines.stream()
                .map(line -> line.decoration(TextDecoration.ITALIC, false))
                .toList();
    }
    // endregion

    private Component name() {
        return this.messages.text(this.nameKey);
    }

    private List<Component> lore() {
        return this.messages.lines(this.loreKey);
    }

    private void mark(ItemMeta meta) {
        meta.setMaxStackSize(1);
        // The pack replaces the look of items with this name; without it the item keeps its own
        CustomModelDataComponent look = meta.getCustomModelDataComponent();
        look.setStrings(List.of(this.key.asString()));
        meta.setCustomModelDataComponent(look);
        meta.getPersistentDataContainer().set(this.key, PersistentDataType.BOOLEAN, true);
        equip(meta);
    }

    /** What only this one has. */
    protected void equip(ItemMeta meta) {}

    public final boolean is(@Nullable ItemStack item) {
        return item != null
                && (item.getType() == MATERIAL || item.getType() == AIMED)
                && item.getPersistentDataContainer().has(this.key);
    }

    /** Where its beam starts: in the right hand of who looks there. */
    public static Vector muzzle(Location eye) {
        double yaw = Math.toRadians(eye.getYaw());
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        return eye.toVector()
                .add(eye.getDirection().multiply(FORWARD))
                .add(right.multiply(RIGHT))
                .subtract(new Vector(0, DOWN, 0));
    }

    /** Whether somebody has it in the main hand. */
    public final boolean isHeldBy(LivingEntity holder) {
        EntityEquipment equipment = holder.getEquipment();
        return equipment != null && is(equipment.getItemInMainHand());
    }
}
