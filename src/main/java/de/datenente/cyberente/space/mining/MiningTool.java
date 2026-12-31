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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.tools.HandTool;
import de.datenente.cyberente.space.upgrades.Device;
import de.datenente.cyberente.space.upgrades.MiningPower;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.ToolComponent;

/**
 * A {@link HandTool} the game itself knows as a tool for stone and earth: so clients of Java and Bedrock calculate the same
 * speed, and drops are as with a pickaxe. It has no durability of the game, so it never breaks.
 */
public abstract class MiningTool extends HandTool {

    /** Its speed without levels; an iron pickaxe has 6, one of diamond 8. */
    private final float speed;

    protected MiningTool(Messages messages, String id, String nameKey, String loreKey, Device device, float speed) {
        super(messages, id, nameKey, loreKey, device);
        this.speed = speed;
    }

    /** What is too hard for it: nothing drops from that. */
    protected abstract Tag<Material> tooHard();

    @Override
    protected void equip(ItemMeta meta) {
        equip(meta, MiningPower.USUAL);
    }

    private void equip(ItemMeta meta, MiningPower power) {
        ToolComponent tool = meta.getTool();
        tool.setRules(List.of());
        tool.setDefaultMiningSpeed(1);
        tool.setDamagePerBlock(0);
        // The first rule that fits counts
        tool.addRule(tooHard(), null, false);
        float faster = (float) (this.speed * power.speed());
        tool.addRule(Tag.MINEABLE_PICKAXE, faster, true);
        tool.addRule(Tag.MINEABLE_SHOVEL, faster, true);
        meta.setTool(tool);
        meta.removeEnchant(Enchantment.FORTUNE);
        if (power.luck() > 0) meta.addEnchant(Enchantment.FORTUNE, power.luck(), true);
        // The lore has the level
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.setEnchantmentGlintOverride(false);
    }

    /** The same item, as strong as this. The levels say what somebody has bought, and this what counts at the moment. */
    public final ItemStack fitted(ItemStack item, MiningPower power) {
        ItemStack fitted = item.clone();
        fitted.editMeta(meta -> equip(meta, power));
        return fitted;
    }
}
