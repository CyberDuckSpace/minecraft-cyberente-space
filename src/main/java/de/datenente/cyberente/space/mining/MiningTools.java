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

import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.upgrades.MiningPower;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.Optional;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/** Both mining tools with what their levels bring. */
final class MiningTools {

    private final MiningDrill drill;
    private final MiningLaser laser;
    private final Track<MiningPower> drillLevels;
    private final Track<MiningPower> laserLevels;
    private final DevicePower battery;

    MiningTools(
            MiningDrill drill,
            MiningLaser laser,
            Track<MiningPower> drillLevels,
            Track<MiningPower> laserLevels,
            DevicePower battery) {
        this.drill = drill;
        this.laser = laser;
        this.drillLevels = drillLevels;
        this.laserLevels = laserLevels;
        this.battery = battery;
    }

    MiningDrill drill() {
        return this.drill;
    }

    MiningLaser laser() {
        return this.laser;
    }

    Optional<MiningTool> of(@Nullable ItemStack item) {
        if (this.drill.is(item)) return Optional.of(this.drill);
        return this.laser.is(item) ? Optional.of(this.laser) : Optional.empty();
    }

    boolean isHeldBy(Player player) {
        return of(player.getInventory().getItemInMainHand()).isPresent();
    }

    /** Of what the player has in the main hand. */
    MiningPower power(Player player) {
        return power(player.getInventory().getItemInMainHand());
    }

    private MiningPower power(ItemStack item) {
        if (this.drill.is(item)) return this.drillLevels.at(this.drill.levels(item));
        return this.laser.is(item) ? this.laserLevels.at(this.laser.levels(item)) : MiningPower.USUAL;
    }

    /** Levels are bought, switched off and changed in the file: before it is used, the item gets what counts now. */
    void fit(Player player) {
        PlayerInventory items = player.getInventory();
        ItemStack held = items.getItemInMainHand();
        of(held).ifPresent(tool -> {
            ItemStack fitted = tool.fitted(held, power(held));
            if (!fitted.equals(held)) items.setItemInMainHand(fitted);
        });
    }

    // region Battery
    /** Whether the tool in the main hand can mine right now; if not the player reads why. */
    boolean checkBattery(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        return this.battery.check(player, held, kind(held));
    }

    /** It mined something, one block or several at once. */
    void drain(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        this.battery.use(player, held, kind(held), 1);
        this.battery.show(player, held, kind(held));
    }

    private DeviceKind kind(ItemStack held) {
        return this.laser.is(held) ? DeviceKind.MINING_LASER : DeviceKind.MINING_DRILL;
    }
    // endregion

    /** 0 for everything else: only these find more of the ores of the planets. */
    int luck(ItemStack item) {
        return of(item).isPresent() ? item.getEnchantmentLevel(Enchantment.FORTUNE) : 0;
    }
}
