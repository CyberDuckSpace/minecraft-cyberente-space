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
import de.datenente.cyberente.space.upgrades.MiningPower;
import org.bukkit.Material;
import org.bukkit.Tag;

/** Mines from far away, see {@link MiningBeam}; as good as a pickaxe of diamond. */
public final class MiningLaser extends MiningTool {

    /** Of the extra item and of the look in the resource pack. */
    public static final String ID = "mining_laser";

    private static final float SPEED = 8;

    public MiningLaser(Messages messages) {
        super(messages, ID, "mining.laser.name", "mining.laser.about", MiningPower.LASER, SPEED);
    }

    @Override
    protected Tag<Material> tooHard() {
        return Tag.INCORRECT_FOR_DIAMOND_TOOL;
    }
}
