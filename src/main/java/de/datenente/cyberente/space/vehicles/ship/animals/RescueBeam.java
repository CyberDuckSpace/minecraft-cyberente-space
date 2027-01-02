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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import java.util.List;
import org.bukkit.entity.Animals;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * The tractor beam of the ships that got it later: it takes players, animals and guests of the missions, and leaves monsters
 * and the tame animals of others where they are. Only while the switch is on.
 */
public final class RescueBeam {

    private final Ship ship;
    private final BeamAbility beam;
    private boolean wasOn;

    public RescueBeam(Ship ship, AnimalBoxes boxes) {
        this.ship = ship;
        this.beam = new BeamAbility(ship, boxes, this::wants);
    }

    boolean isOn() {
        return this.ship.services().hasBeams().getAsBoolean();
    }

    private boolean wants(Player pilot, LivingEntity target) {
        if (this.ship.services().rescue().isGuest(target)) return true;
        if (target.isInvulnerable()) return false;
        if (target instanceof Player) return true;
        return target instanceof Animals
                && !LobbyGenerator.isLobby(target.getWorld())
                && !AnimalBoxes.belongsToOther(target, pilot);
    }

    public List<VehicleTool> tools() {
        return this.beam.tools(this::isOn);
    }

    public void tick(Player pilot) {
        boolean isOn = isOn();
        if (isOn) this.beam.tick(pilot);
        else if (this.wasOn) this.beam.stop();
        this.wasOn = isOn;
    }

    public void stop() {
        this.beam.stop();
    }
}
