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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Who has the {@link GravityLaser} in the hand and what it holds: one thing at a time. */
public final class LaserHands {

    private static final int TICKS_PER_SECOND = 20;

    private final GravityLaser laser;
    private final Track<GravityPower> levels;
    private final DevicePower battery;
    private final Map<UUID, Held> held = new ConcurrentHashMap<>();

    /**
     * @param levels what the levels of the laser bring
     * @param battery drained while it holds something
     */
    public LaserHands(GravityLaser laser, Track<GravityPower> levels, DevicePower battery) {
        this.laser = laser;
        this.levels = levels;
        this.battery = battery;
    }

    boolean isArmed(LivingEntity holder) {
        return this.laser.isHeldBy(holder);
    }

    /** Of the laser in the hand right now: who changes it for another one has the strength of that. */
    GravityPower power(LivingEntity holder) {
        EntityEquipment equipment = holder.getEquipment();
        return this.levels.at(equipment == null ? Levels.NONE : this.laser.levels(equipment.getItemInMainHand()));
    }

    // region Battery
    /** Whether the laser in the hand can hold something right now. */
    boolean canHold(LivingEntity holder) {
        return isArmed(holder)
                && (!(holder instanceof Player player)
                        || this.battery.works(player, inHand(player), DeviceKind.GRAVITY_LASER));
    }

    /** The same for who wants to take something: they read why it does not work. */
    boolean checkBattery(Player player) {
        return this.battery.check(player, inHand(player), DeviceKind.GRAVITY_LASER);
    }

    /** It holds something for this long. */
    void drain(LivingEntity holder, int ticks) {
        if (!(holder instanceof Player player)) return;
        this.battery.use(player, inHand(player), DeviceKind.GRAVITY_LASER, (double) ticks / TICKS_PER_SECOND);
    }

    /** For the end of the action bar. */
    Component batteryHint(Player player) {
        return this.battery.hint(player, inHand(player), DeviceKind.GRAVITY_LASER);
    }

    private static ItemStack inHand(Player player) {
        return player.getInventory().getItemInMainHand();
    }
    // endregion

    GravityLaser laser() {
        return this.laser;
    }

    /** Null if it holds nothing. */
    public @Nullable Held heldBy(UUID holder) {
        return this.held.get(holder);
    }

    void take(UUID holder, Held thing) {
        this.held.put(holder, thing);
    }

    void drop(UUID holder, Held thing) {
        this.held.remove(holder, thing);
    }
}
