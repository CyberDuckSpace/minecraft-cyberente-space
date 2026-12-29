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

/** The {@link BoxWorld} that comes later: it needs the orders, and they need it. */
final class BoxLink implements BoxWorld {

    private volatile BoxWorld world = NONE;

    void connect(BoxWorld found) {
        this.world = found;
    }

    @Override
    public boolean isOn() {
        return this.world.isOn();
    }

    @Override
    public void changed(UUID box) {
        this.world.changed(box);
    }

    @Override
    public boolean stands(UUID box, Location near, double distance) {
        return this.world.stands(box, near, distance);
    }

    @Override
    public boolean isShipNear(UUID ship, Location near, double distance) {
        return this.world.isShipNear(ship, near, distance);
    }

    @Override
    public void showOwn(Player player) {
        this.world.showOwn(player);
    }
}
