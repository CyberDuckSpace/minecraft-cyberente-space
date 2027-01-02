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
package de.datenente.cyberente.space.vehicles.ship.cargo;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The {@link ShipCargo} that comes later: it needs the storage, and the ships are there before it. */
public final class CargoLink implements ShipCargo {

    private volatile ShipCargo cargo = NONE;

    public void connect(ShipCargo found) {
        this.cargo = found;
    }

    @Override
    public boolean isOn() {
        return this.cargo.isOn();
    }

    @Override
    public int count(Ship ship) {
        return this.cargo.count(ship);
    }

    @Override
    public void tick(Ship ship) {
        this.cargo.tick(ship);
    }

    @Override
    public void gone(Ship ship) {
        this.cargo.gone(ship);
    }

    @Override
    public void show(Player player, Ship ship, List<MenuEntry> more, @Nullable Consumer<Player> back) {
        this.cargo.show(player, ship, more, back);
    }

    @Override
    public boolean letDownLast(Player pilot, Ship ship, Location place) {
        return this.cargo.letDownLast(pilot, ship, place);
    }

    @Override
    public int beam(Player pilot, Ship ship, boolean pulls) {
        return this.cargo.beam(pilot, ship, pulls);
    }

    @Override
    public void dropBeam(Ship ship) {
        this.cargo.dropBeam(ship);
    }
}
