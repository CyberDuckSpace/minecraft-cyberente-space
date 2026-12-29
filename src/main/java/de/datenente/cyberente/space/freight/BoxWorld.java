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
package de.datenente.cyberente.space.freight;

import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What the pickup orders need to know about cargo boxes in the world and in ships. */
public interface BoxWorld {

    /** Before there is a world for them. */
    BoxWorld NONE = new BoxWorld() {
        @Override
        public boolean isOn() {
            return false;
        }

        @Override
        public void changed(UUID box) {}

        @Override
        public boolean stands(UUID box, Location near, double distance) {
            return false;
        }

        @Override
        public boolean isShipNear(UUID ship, Location near, double distance) {
            return false;
        }

        @Override
        public void showOwn(Player player) {}
    };

    /** Whether there are cargo boxes instead of loading crates. */
    boolean isOn();

    /** The database has something new about it. From any thread. */
    void changed(UUID box);

    /** Whether the box lies on the ground there, in the same station. On the region of the place. */
    boolean stands(UUID box, Location near, double distance);

    /** @param ship as {@link CargoBox#ship} names it. On the region of the place */
    boolean isShipNear(UUID ship, Location near, double distance);

    /** The window with all boxes of the player. On the player's thread. */
    void showOwn(Player player);
}
