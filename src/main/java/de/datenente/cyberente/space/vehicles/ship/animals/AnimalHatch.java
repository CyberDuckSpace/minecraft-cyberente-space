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
import de.datenente.cyberente.space.upgrades.Numbers;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Set;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** Lets single animals out of a ship: down to the ground, or as an item. Tells the pilot what became of it. */
final class AnimalHatch {

    /** Between the ship and the head of the animal. */
    private static final double MARGIN = 0.5;

    private static final Set<Material> HAZARDS = Set.of(
            Material.LAVA,
            Material.FIRE,
            Material.SOUL_FIRE,
            Material.MAGMA_BLOCK,
            Material.CACTUS,
            Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW,
            Material.SWEET_BERRY_BUSH,
            Material.WITHER_ROSE,
            Material.POINTED_DRIPSTONE,
            Material.LAVA_CAULDRON,
            Material.NETHER_PORTAL,
            Material.END_PORTAL);

    private final Ship ship;
    private final AnimalBoxes boxes;

    AnimalHatch(Ship ship, AnimalBoxes boxes) {
        this.ship = ship;
        this.boxes = boxes;
    }

    // region Down to the ground
    /** @return whether somebody is on the way down */
    boolean letDownLast(Player pilot) {
        List<byte[]> aboard = this.boxes.pictures();
        if (!aboard.isEmpty()) return letDown(pilot, aboard.getLast());
        tell(pilot, "ship.animals.none");
        return false;
    }

    /** @return whether it is on the way down */
    boolean letDown(Player pilot, byte[] picture) {
        World world = this.ship.seat().getWorld();
        Entity animal = this.boxes.look(picture);
        Location spot = animal == null ? null : spot(animal);
        double reach = this.ship.beam().reach();
        if (this.ship.gap() > reach) {
            tell(pilot, "ship.animals.over-reach", Numbers.text(reach));
            return false;
        }
        String problem = LobbyGenerator.isLobby(world) ? "ship.animals.not-at-station" : problem(animal, spot);
        if (problem != null) {
            tell(pilot, problem);
            return false;
        }
        // Another click may have been faster
        if (!this.boxes.release(picture, spot, pilot)) {
            tell(pilot, "ship.animals.gone");
            return false;
        }
        tell(pilot, "ship.animals.let-down", this.boxes.load());
        return true;
    }

    /** Below the ship, or next to it if there is no room below; null if there is none there either. */
    private @Nullable Location spot(Entity animal) {
        double needed = animal.getHeight() + MARGIN;
        if (this.ship.gap() < needed) return this.ship.exit(this.ship.seat());
        return this.ship.place().subtract(0, needed, 0);
    }

    /** @return the key of the message that says why not, null if nothing is in the way */
    private @Nullable String problem(@Nullable Entity animal, @Nullable Location spot) {
        if (animal == null || spot == null) return "ship.animals.no-room";
        double half = animal.getWidth() / 2;
        BoundingBox body = new BoundingBox(
                spot.getX() - half,
                spot.getY() + 0.05,
                spot.getZ() - half,
                spot.getX() + half,
                spot.getY() + animal.getHeight(),
                spot.getZ() + half);
        if (spot.getWorld().hasCollisionsIn(body)) return "ship.animals.no-room";
        return isSafeBelow(spot, this.ship.beam().reach()) ? null : "ship.animals.unsafe";
    }

    private static boolean isSafeBelow(Location spot, double reach) {
        Location start = spot.clone().add(0, 0.1, 0);
        RayTraceResult ground = spot.getWorld()
                .rayTraceBlocks(start, new Vector(0, -1, 0), reach + 1, FluidCollisionMode.ALWAYS, false);
        return ground != null
                && ground.getHitBlock() != null
                && !HAZARDS.contains(ground.getHitBlock().getType());
    }
    // endregion

    /** Into the inventory of the pilot; without a free slot there it stays on board. */
    void takeAsItem(Player pilot, byte[] picture) {
        if (pilot.getInventory().firstEmpty() < 0) {
            tell(pilot, "ship.animals.inventory-full");
            return;
        }
        Entity animal = this.boxes.look(picture);
        // Whom a mission waits for must arrive as they are
        if (!(animal instanceof LivingEntity living)
                || this.ship.services().rescue().isGuest(living)
                || picture.length > AnimalItems.MAX_SIZE) {
            tell(pilot, "ship.animals.not-as-item");
            return;
        }
        ItemStack item = this.ship.services().animals().create(picture, animal);
        if (!this.boxes.remove(picture)) {
            tell(pilot, "ship.animals.gone");
            return;
        }
        WaitingItems.addTo(pilot, List.of(item));
        tell(pilot, "ship.animals.as-item");
    }

    private void tell(Player pilot, String key, Object... values) {
        this.ship.services().messages().send(pilot, key, values);
    }
}
