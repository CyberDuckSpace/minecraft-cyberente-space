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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.features.Feature;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Defense lasers that shoot at more than meteoroids: that of the moon station and those of players. */
final class DefenseChecks {

    private static final NamespacedKey TARGETS = new NamespacedKey("cyberente", "laser_targets");

    /** The usual number in config.json. */
    private static final int PER_PLAYER = 3;

    /** Between two lasers of a player. */
    private static final int APART = 5;

    private final SpaceServerTest server;
    private final World moon;

    DefenseChecks(SpaceServerTest server, World moon) {
        this.server = server;
        this.moon = moon;
    }

    void run() {
        // In the air, far from every zone
        Location place = new Location(this.moon, 1208.5, 180, 1208.5);
        this.server.check("the laser of the station shoots monsters at the edge of its zone", this::station);
        this.server.check("a player has only so many lasers, and they shoot at monsters", () -> own(place));
        this.server.check("a laser shoots at players only if its owner wants it", () -> players(place));
        this.server.check("without the switch a laser belongs to nobody", () -> {
            this.server.space("disable " + Feature.DEFENSE.word());
            Location here = place.clone().add(-APART, 0, 0);
            try (TestPlayer owner = TestPlayer.joined(this.server, "Wächter")) {
                owner.teleport(place.clone().add(0, 3, 6));
                isTrue(owner.act(() -> places(owner, here.getBlock())), "not placed");
                boolean hasTargets = this.server.at(
                        here,
                        () -> ((TileState) here.getBlock().getState())
                                .getPersistentDataContainer()
                                .has(TARGETS));
                isTrue(!hasTargets, "it has targets");
            }
        });
    }

    private void station() throws Exception {
        this.server.space("enable " + Feature.LASERS.word());
        this.server.space("enable " + Feature.DEFENSE.word());
        int[] middle = this.server.onServer(() -> this.moon
                .getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
        Location edge = new Location(this.moon, middle[0] + 70.5, middle[1] + 12, middle[2] + 17.5);
        try (TestPlayer player = TestPlayer.joined(this.server, "Zuschauer")) {
            player.teleport(edge.clone().add(-20, 10, 0));
            Zombie zombie = this.server.at(edge, () -> floating(edge));
            eventually(() -> !zombie.isValid() || zombie.isDead(), "the zombie is still there");
        }
    }

    private static Zombie floating(Location place) {
        return place.getWorld().spawn(place, Zombie.class, zombie -> {
            zombie.setGravity(false);
            zombie.setShouldBurnInDay(false);
            zombie.setAdult();
        });
    }

    private void own(Location place) throws Exception {
        try (TestPlayer owner = TestPlayer.joined(this.server, "Wächter")) {
            owner.teleport(place.clone().add(0, 3, 6));
            List<Boolean> placed = new ArrayList<>();
            for (int index = 0; index <= PER_PLAYER; index++) {
                Location here = place.clone().add(index * APART, 0, 0);
                placed.add(owner.act(() -> places(owner, here.getBlock())));
            }
            isTrue(placed.equals(List.of(true, true, true, false)), "placed: " + placed);
            Location near = place.clone().add(4, 4, 8);
            Zombie zombie = this.server.at(near, () -> floating(near));
            eventually(() -> !zombie.isValid() || zombie.isDead(), "the zombie is still there");
        }
    }

    /** As with the item in his hand. */
    private static boolean places(TestPlayer owner, Block block) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) block.getRelative(dx, -1, dz).setType(Material.IRON_BLOCK);
        }
        ItemStack laser = SpaceServerTest.extraItems().create("moon_laser").orElseThrow();
        var before = block.getState();
        block.setType(Material.BLAST_FURNACE);
        boolean isAllowed = new BlockPlaceEvent(
                        block, before, block.getRelative(0, -1, 0), laser, owner.player(), true, EquipmentSlot.HAND)
                .callEvent();
        if (!isAllowed) before.update(true);
        return isAllowed;
    }

    private void players(Location place) throws Exception {
        try (TestPlayer owner = TestPlayer.joined(this.server, "Wächter");
                TestPlayer guest = TestPlayer.joined(this.server, "Gast")) {
            owner.teleport(place.clone().add(2, 2, 6));
            guest.teleport(place.clone().add(0, 2, 6));
            for (TestPlayer player : List.of(owner, guest)) {
                player.act(() -> {
                    player.player().setGameMode(GameMode.SURVIVAL);
                    player.player().setInvulnerable(false);
                    TestPlayer.call(player.handle(), "hasChangedDimension");
                    return true;
                });
            }
            // Longer than it takes to aim and shoot
            Thread.sleep(3000);
            isTrue(guest.act(() -> guest.player().getHealth()) == 20, "shot without being asked");
            this.server.at(place, () -> {
                TileState laser = (TileState) place.getBlock().getState();
                laser.getPersistentDataContainer().set(TARGETS, PersistentDataType.LIST.strings(), List.of("players"));
                return laser.update();
            });
            eventually(() -> guest.act(() -> guest.player().getHealth()) < 20, "the guest is not shot");
            isTrue(owner.act(() -> owner.player().getHealth()) == 20, "the owner is shot");
        }
    }
}
