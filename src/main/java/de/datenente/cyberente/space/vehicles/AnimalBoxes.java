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

import io.papermc.paper.entity.EntitySerializationFlag;
import de.datenente.cyberente.space.worlds.SafeFall;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * Creatures on board of a {@link Ship}. They are not in the world then, but saved in the root of the ship, so they survive
 * whatever happens to its body, and they move into the item when it is packed. On the region of the ship.
 */
final class AnimalBoxes {

    private final Ship ship;

    /** How many can be on board at the moment. */
    private final IntSupplier places;

    AnimalBoxes(Ship ship, IntSupplier places) {
        this.ship = ship;
        this.places = places;
    }

    int load() {
        return ShipTag.load(container());
    }

    boolean hasRoom() {
        return load() < this.places.getAsInt();
    }

    /** Nobody takes the tame animals of others away. */
    static boolean belongsToOther(LivingEntity animal, Player pilot) {
        return animal instanceof Tameable pet
                && pet.isTamed()
                && !pilot.getUniqueId().equals(pet.getOwnerUniqueId());
    }

    /**
     * Takes somebody on board; then the entity is gone.
     *
     * @param pilot who did it, null if it was not a click
     * @return false if there is no room
     */
    boolean take(LivingEntity animal, @Nullable Player pilot) {
        if (!hasRoom() || !animal.isValid()) return false;
        Location place = animal.getLocation();
        if (animal.isLeashed() && animal.setLeashHolder(null)) {
            place.getWorld().dropItemNaturally(place, ItemStack.of(Material.LEAD));
        }
        animal.setFallDistance(0f);
        List<byte[]> aboard = new ArrayList<>(ShipTag.boxes(container()));
        // Also those that would not be saved with the world
        aboard.add(Bukkit.getUnsafe().serializeEntity(animal, EntitySerializationFlag.FORCE));
        this.ship.services().rescue().loaded(animal, pilot);
        animal.remove();
        ShipTag.writeBoxes(container(), aboard);
        place.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, place.add(0, 0.8, 0), 12, 0.4, 0.4, 0.4);
        this.ship.sound(Sound.ENTITY_ITEM_PICKUP, 1f, 0.7f);
        return true;
    }

    /**
     * Everybody gets out next to the ship; whoever cannot stays on board.
     *
     * @return how many got out
     */
    int letOut(Player pilot) {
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
        return out.size();
    }

    private @Nullable Entity spawn(byte[] animal) {
        Location exit = this.ship.exit(this.ship.seat());
        Location place = exit == null ? this.ship.place() : exit;
        try {
            Entity fresh = Bukkit.getUnsafe().deserializeEntity(animal, place.getWorld(), false);
            fresh.setFallDistance(0f);
            boolean inTheAir = this.ship.gap() >= RescueBoxes.LANDED_GAP;
            if (inTheAir && fresh instanceof LivingEntity guest) SafeFall.slowAnimal(guest);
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
}
