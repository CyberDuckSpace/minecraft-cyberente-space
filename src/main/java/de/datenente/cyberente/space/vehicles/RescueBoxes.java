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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import io.papermc.paper.entity.EntitySerializationFlag;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * The four boxes of the rescue ship: a right click of the pilot takes animals and guests of the missions
 * ({@link RescueShips}) below the ship on board, or lets them out on the ground. Whoever is in a box is saved in the root
 * of the ship ({@link ShipTag}) and is no entity until then.
 */
final class RescueBoxes implements ShipAbility {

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
    private final HeldButton button = new HeldButton();

    /** Where somebody got in last; null after a restart or when the ship was packed: then it is somewhere else. */
    private @Nullable Location loadedAt;

    RescueBoxes(Ship ship) {
        this.ship = ship;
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
    public void use(Player pilot) {
        if (!this.button.press(this.ship.ticks())) return;
        List<LivingEntity> near = near(pilot);
        boolean landed = this.ship.gap() < LANDED_GAP;
        switch (choose(load(), !near.isEmpty(), landed, isAway())) {
            case LOAD -> {
                int before = load();
                for (LivingEntity animal : near) take(animal, pilot);
                tell(pilot, "ship.boxes.loaded", load() - before, load());
            }
            case UNLOAD -> {
                int before = load();
                letOut(pilot);
                tell(pilot, load() == 0 ? "ship.boxes.unloaded" : "ship.boxes.stuck", before - load(), load());
            }
            case FULL -> tell(pilot, "ship.boxes.full");
            case LAND_FIRST -> tell(pilot, "ship.boxes.land-first");
            case NOBODY -> tell(pilot, "ship.boxes.nobody");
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
        return !(animal instanceof Tameable pet && pet.isTamed())
                || pilot.getUniqueId().equals(ownerOf(animal));
    }

    private static @Nullable UUID ownerOf(LivingEntity animal) {
        return animal instanceof Tameable pet ? pet.getOwnerUniqueId() : null;
    }

    /**
     * Puts somebody into a free box.
     *
     * @param pilot who did it, null if it was not a click
     * @return false if there is no free box
     */
    boolean take(LivingEntity animal, @Nullable Player pilot) {
        List<byte[]> aboard = new ArrayList<>(ShipTag.boxes(container()));
        if (aboard.size() >= BOXES || !animal.isValid()) return false;
        Location place = animal.getLocation();
        if (animal.isLeashed() && animal.setLeashHolder(null)) {
            place.getWorld().dropItemNaturally(place, ItemStack.of(Material.LEAD));
        }
        animal.setFallDistance(0f);
        // Also those that would not be saved with the world
        aboard.add(Bukkit.getUnsafe().serializeEntity(animal, EntitySerializationFlag.FORCE));
        this.ship.services().rescue().loaded(animal, pilot);
        animal.remove();
        ShipTag.writeBoxes(container(), aboard);
        this.loadedAt = this.ship.place();
        place.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, place.add(0, 0.8, 0), 12, 0.4, 0.4, 0.4);
        this.ship.sound(Sound.ENTITY_ITEM_PICKUP, 1f, 0.7f);
        return true;
    }

    /** Everybody gets out next to the ship; whoever cannot stays in their box. */
    private void letOut(Player pilot) {
        List<byte[]> stuck = new ArrayList<>();
        List<Entity> out = new ArrayList<>();
        for (byte[] animal : ShipTag.boxes(container())) {
            Entity fresh = spawn(animal);
            if (fresh == null) stuck.add(animal);
            else out.add(fresh);
        }
        // Before others hear of it: whatever they do, nobody is there twice
        ShipTag.writeBoxes(container(), stuck);
        this.ship.sound(Sound.BLOCK_PISTON_EXTEND, 0.6f, 1.6f);
        for (Entity fresh : out) {
            if (fresh instanceof LivingEntity guest)
                this.ship.services().rescue().unloaded(guest, pilot);
        }
    }

    private @Nullable Entity spawn(byte[] animal) {
        Location exit = this.ship.exit(this.ship.seat());
        Location place = exit == null ? this.ship.place() : exit;
        try {
            Entity fresh = Bukkit.getUnsafe().deserializeEntity(animal, place.getWorld(), false);
            fresh.setFallDistance(0f);
            return fresh.spawnAt(place, SpawnReason.CUSTOM) ? fresh : null;
        } catch (RuntimeException problem) {
            this.ship
                    .services()
                    .plugin()
                    .getLogger()
                    .log(Level.SEVERE, "Cannot let an animal out of the ship " + this.ship.root(), problem);
            return null;
        }
    }

    private PersistentDataContainer container() {
        return this.ship.root().getPersistentDataContainer();
    }
    // endregion

    @Override
    public String statusKey() {
        return "ship.status.animals";
    }

    @Override
    public int load() {
        return ShipTag.load(container());
    }
}
