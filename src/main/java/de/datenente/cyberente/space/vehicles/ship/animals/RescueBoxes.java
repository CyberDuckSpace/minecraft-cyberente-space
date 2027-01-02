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
import de.datenente.cyberente.space.vehicles.controls.HeldButton;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.CargoDoor;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipAbility;
import de.datenente.cyberente.space.vehicles.ship.ShipTag;
import de.datenente.cyberente.space.vehicles.weapons.GunSight;
import de.datenente.cyberente.space.vehicles.weapons.VehicleLaser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Animals;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * The places for animals in the rescue ship. With the {@link RescueBeam} it pulls them in; without it a right click of the pilot takes animals and guests of the missions
 * ({@link RescueShips}) below the ship on board, or lets them out on the ground. Whoever is in a box is saved in the root
 * of the ship ({@link ShipTag}) and is no entity until then.
 */
public final class RescueBoxes implements ShipAbility {

    static final int BOXES = 4;

    /** From the middle of the ship to the sides: in the air what is right below, on the ground what stands around it. */
    static final double RADIUS = 3.5;

    static final double STANDING_RADIUS = 6;

    /** How far down the pilot reaches from the air. */
    static final double DEPTH = 10;

    /** Lower than this, the ship is on the ground. */
    static final double LANDED_GAP = 1;

    /** This far from where they got in, they are let out before others get in. */
    static final double AWAY = 16;

    /** What a click does. */
    enum Action {
        LOAD,
        UNLOAD,
        FULL,
        LAND_FIRST,
        NOBODY
    }

    private final Ship ship;
    private final AnimalBoxes boxes;
    private final RescueBeam beam;
    private final CargoDoor cargo;
    private final VehicleTool laser;
    private final HeldButton button = new HeldButton();

    /** Where somebody got in last; null after a restart or when the ship was packed: then it is somewhere else. */
    private @Nullable Location loadedAt;

    public RescueBoxes(Ship ship) {
        this.ship = ship;
        this.boxes = new AnimalBoxes(ship, this::places);
        this.beam = new RescueBeam(ship, this.boxes);
        this.cargo = new CargoDoor(ship);
        this.laser = new VehicleLaser(ship, new GunSight(ship), VehicleLaser.RESCUE).tool();
    }

    // region Clicks
    static Action choose(int aboard, boolean somebodyNear, boolean landed, boolean away) {
        if (aboard > 0 && landed && away) return Action.UNLOAD;
        if (somebodyNear && aboard < BOXES) return Action.LOAD;
        if (aboard == 0) return Action.NOBODY;
        if (landed) return Action.UNLOAD;
        return somebodyNear ? Action.FULL : Action.LAND_FIRST;
    }

    @Override
    public List<VehicleTool> tools() {
        List<VehicleTool> tools = new ArrayList<>(this.beam.tools());
        tools.add(VehicleTool.of(VehicleAction.BOXES, this::load, this::use).when(() -> !this.beam.isOn()));
        tools.add(this.cargo.tool());
        tools.add(this.laser);
        return tools;
    }

    private int places() {
        return this.beam.isOn()
                ? this.ship.beam().animals(this.ship.passengers().size())
                : BOXES;
    }

    @Override
    public void tick(Player pilot) {
        this.beam.tick(pilot);
    }

    @Override
    public void stop() {
        this.beam.stop();
    }

    @Override
    public Optional<Consumer<Player>> hold() {
        return this.cargo.hold();
    }

    @Override
    public Optional<AnimalBoxes> animals() {
        return Optional.of(this.boxes);
    }

    private void use(Player pilot) {
        if (!this.button.press(this.ship.ticks())) return;
        List<LivingEntity> near = near(pilot);
        boolean landed = this.ship.gap() < LANDED_GAP;
        switch (choose(load(), !near.isEmpty(), landed, isAway())) {
            case LOAD -> {
                int before = load();
                for (LivingEntity animal : near) take(animal, pilot);
                tell(pilot, "ship.places.loaded", load() - before, load());
            }
            case UNLOAD -> {
                int out = this.boxes.letOut(pilot);
                tell(pilot, load() == 0 ? "ship.places.unloaded" : "ship.places.stuck", out, load());
            }
            case FULL -> tell(pilot, "ship.places.full");
            case LAND_FIRST -> tell(pilot, "ship.places.land-first");
            case NOBODY -> tell(pilot, "ship.places.no-animal");
        }
    }

    private void tell(Player pilot, String key, Object... values) {
        this.ship.services().messages().send(pilot, key, values);
    }

    private boolean isAway() {
        Location place = this.ship.place();
        return this.loadedAt == null
                || this.loadedAt.getWorld() != place.getWorld()
                || this.loadedAt.distanceSquared(place) > AWAY * AWAY;
    }
    // endregion

    // region On board
    private List<LivingEntity> near(Player pilot) {
        Location place = this.ship.place();
        double gap = this.ship.gap();
        double radius = gap < LANDED_GAP ? STANDING_RADIUS : RADIUS;
        double depth = Math.min(gap + 2, DEPTH);
        BoundingBox below = BoundingBox.of(place, radius, 0, radius).expand(0, depth, 0, 0, 2, 0);
        return place
                .getWorld()
                .getNearbyEntities(below, entity -> entity instanceof LivingEntity animal && fits(animal, pilot))
                .stream()
                .map(LivingEntity.class::cast)
                .toList();
    }

    private boolean fits(LivingEntity animal, Player pilot) {
        // Folia: only what this thread may touch
        if (!Bukkit.isOwnedByCurrentRegion(animal) || animal.isDead() || animal instanceof Player) return false;
        if (animal.isInsideVehicle() || !animal.getPassengers().isEmpty()) return false;
        if (this.ship.services().rescue().isGuest(animal)) return true;
        // Seats of vehicles and mobs of other plugins; and in the lobby nothing is taken away
        if (!(animal instanceof Animals) || animal.isInvulnerable() || LobbyGenerator.isLobby(animal.getWorld())) {
            return false;
        }
        return !AnimalBoxes.belongsToOther(animal, pilot);
    }

    /**
     * Puts somebody into a free box.
     *
     * @param pilot who did it, null if it was not a click
     * @return false if there is no free box
     */
    boolean take(LivingEntity animal, @Nullable Player pilot) {
        if (!this.boxes.take(animal, pilot)) return false;
        this.loadedAt = this.ship.place();
        return true;
    }

    boolean hasRoom() {
        return this.boxes.hasRoom();
    }
    // endregion

    @Override
    public int load() {
        return this.boxes.load();
    }
}
