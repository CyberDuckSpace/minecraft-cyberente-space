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
import de.datenente.cyberente.space.upgrades.Device;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.UseCooldownComponent;

/** A weapon for the hand; what it does is a {@link LaserShot}. */
public abstract class Gun extends HandTool {

    private static final float TICKS_PER_SECOND = 20;

    private final String id;
    private final int pause;

    /** @param pause between two shots without any level (ticks) */
    Gun(Messages messages, String id, String nameKey, String loreKey, Device device, int pause) {
        super(messages, id, nameKey, loreKey, device);
        this.id = id;
        this.pause = pause;
    }

    /** Its own group: all guns of a kind cool down together, other items of the same material do not. */
    @Override
    protected final void equip(ItemMeta meta) {
        UseCooldownComponent cooldown = meta.getUseCooldown();
        cooldown.setCooldownSeconds(this.pause / TICKS_PER_SECOND);
        cooldown.setCooldownGroup(SpaceKeys.of(this.id));
        meta.setUseCooldown(cooldown);
    }
}
