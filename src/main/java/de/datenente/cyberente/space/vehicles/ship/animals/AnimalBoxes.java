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

import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipTag;
import de.datenente.cyberente.space.worlds.SafeFall;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntSupplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * Creatures on board of a {@link Ship}. They are not in the world then, but saved in the root of the ship, so they survive
 * whatever happens to its body, and they move into the item when it is packed. On the region of the ship.
 */
public final class AnimalBoxes {

    private final Ship ship;

    /** How many can be on board. */
    private final IntSupplier places;

    public AnimalBoxes(Ship ship, IntSupplier places) {
        this.ship = ship;
        this.places = places;
    }

    int load() {
        return pictures().size();
    }

    int places() {
        return this.places.getAsInt();
    }

    boolean hasRoom() {
        return load() < places();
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
        aboard.add(AnimalItems.picture(animal));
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
        Entity fresh = this.ship.services().animals().spawn(animal, exit == null ? this.ship.place() : exit);
        boolean inTheAir = this.ship.gap() >= RescueBoxes.LANDED_GAP;
        if (inTheAir && fresh instanceof LivingEntity guest) SafeFall.slowAnimal(guest);
        return fresh;
    }

    List<byte[]> pictures() {
        return ShipTag.boxes(container());
    }

    /** What a picture shows; it does not appear in the world. Null if it cannot be read. */
    @Nullable Entity look(byte[] picture) {
        return this.ship.services().animals().look(picture, this.ship.seat().getWorld());
    }

    /** @return false if it is no longer here */
    boolean remove(byte[] picture) {
        List<byte[]> aboard = new ArrayList<>(pictures());
        for (int index = aboard.size() - 1; index >= 0; index--) {
            if (!Arrays.equals(aboard.get(index), picture)) continue;
            aboard.remove(index);
            ShipTag.writeBoxes(container(), aboard);
            return true;
        }
        return false;
    }

    /**
     * One of them gets out and sinks slowly.
     *
     * @return false if it is no longer here, or cannot get out: then it stays
     */
    boolean release(byte[] picture, Location place, Player pilot) {
        if (!remove(picture)) return false;
        Entity fresh = this.ship.services().animals().spawn(picture, place);
        if (fresh == null) {
            List<byte[]> aboard = new ArrayList<>(pictures());
            aboard.add(picture);
            ShipTag.writeBoxes(container(), aboard);
            return false;
        }
        if (fresh instanceof LivingEntity guest) {
            SafeFall.slowAnimal(guest);
            this.ship.services().rescue().unloaded(guest, pilot);
        }
        this.ship.sound(Sound.BLOCK_BEACON_DEACTIVATE, 0.7f, 1.8f);
        return true;
    }

    private PersistentDataContainer container() {
        return this.ship.root().getPersistentDataContainer();
    }
}
