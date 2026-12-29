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
package de.datenente.cyberente.space.guns;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.tools.HandTool;
import de.datenente.cyberente.space.upgrades.GunPower;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.UseCooldownComponent;

/** The laser gun as item; what it does is a {@link LaserShot}. */
public final class LaserGun extends HandTool {

    /** Of the extra item and of the look in the resource pack. */
    public static final String ID = "laser_gun";

    private static final float TICKS_PER_SECOND = 20;

    public LaserGun(Messages messages) {
        super(messages, ID, "guns.laser.name", "guns.laser.about", GunPower.DEVICE);
    }

    /** Its own group: all laser guns cool down together, other items of the same material do not. */
    @Override
    protected void equip(ItemMeta meta) {
        UseCooldownComponent cooldown = meta.getUseCooldown();
        cooldown.setCooldownSeconds(LaserShot.COOLDOWN_TICKS / TICKS_PER_SECOND);
        cooldown.setCooldownGroup(SpaceKeys.of(ID));
        meta.setUseCooldown(cooldown);
    }
}
