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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * A Lucky Block somebody has just opened, and what an outcome can do with it. Everything happens around the block or the
 * player, on his thread, and nothing changes the start island or another world.
 *
 * @param block where it was
 */
public record Opening(Player player, Block block, Random random, LuckyItem luckyItem, TaskScheduler scheduler) {

    private static final int TICKS = 20;

    /** Mobs come this close around the block. */
    private static final int MOB_RANGE = 3;

    World world() {
        return this.block.getWorld();
    }

    Location center() {
        return this.block.getLocation().add(0.5, 0.5, 0.5);
    }

    private static boolean isHere(Location place) {
        return Bukkit.isOwnedByCurrentRegion(place);
    }

    // region Items
    void drop(Material material, int amount) {
        drop(ItemStack.of(material, amount));
    }

    /** They do not jump over the edge. */
    void drop(ItemStack item) {
        world().dropItem(center(), item).setVelocity(new Vector(0, 0.1, 0));
    }

    Material pick(List<Material> materials) {
        return materials.get(this.random.nextInt(materials.size()));
    }
    // endregion

    // region Mobs and other entities
    /** They go when nobody is near any more. */
    <T extends LivingEntity> void mobs(Class<T> type, int count, Consumer<T> look) {
        List<Location> places = mobPlaces();
        for (int i = 0; i < count; i++) {
            entity(type, places.get(i % places.size()), mob -> {
                mob.setPersistent(false);
                mob.setRemoveWhenFarAway(true);
                look.accept(mob);
            });
        }
    }

    <T extends LivingEntity> void mobs(Class<T> type, int count) {
        mobs(type, count, mob -> {});
    }

    <T extends Entity> void entity(Class<T> type, Location place, Consumer<T> look) {
        if (isHere(place)) world().spawn(place, type, look::accept);
    }

    /** Free places with ground around the block, the nearest not first; the place of the block if there is none. */
    private List<Location> mobPlaces() {
        List<Location> places = new ArrayList<>();
        for (int x = -MOB_RANGE; x <= MOB_RANGE; x++) {
            for (int z = -MOB_RANGE; z <= MOB_RANGE; z++) {
                Block feet = this.block.getRelative(x, 0, z);
                if (isHere(feet.getLocation())
                        && feet.isPassable()
                        && feet.getRelative(BlockFace.UP).isPassable()
                        && feet.getRelative(BlockFace.DOWN).isSolid()) {
                    places.add(feet.getLocation().add(0.5, 0, 0.5));
                }
            }
        }
        if (places.isEmpty()) return List.of(this.block.getLocation().add(0.5, 0, 0.5));
        Collections.shuffle(places, this.random);
        return places;
    }

    /** Somewhere above the player, at most {@code range} beside him. */
    Location above(int height, double range) {
        return this.player
                .getLocation()
                .add((this.random.nextDouble() * 2 - 1) * range, height, (this.random.nextDouble() * 2 - 1) * range);
    }
    // endregion

    // region Player
    void effect(PotionEffectType type, int seconds, int level) {
        this.player.addPotionEffect(new PotionEffect(type, seconds * TICKS, level - 1));
    }

    void sound(Sound sound, float pitch) {
        this.player.playSound(this.player.getLocation(), sound, 1f, pitch);
    }

    /** On the player's thread, if he is still alive in this world. */
    void later(int ticks, Runnable action) {
        this.scheduler.runOnLater(
                this.player,
                () -> {
                    if (!this.player.isDead() && this.player.getWorld().equals(world())) action.run();
                },
                null,
                ticks);
    }
    // endregion

    // region Blocks
    /** Only where nothing is, or only light. */
    void place(Block place, Material material) {
        if (isHere(place.getLocation()) && LuckyLook.isFree(place) && !StartIsland.isReserved(StartIsland.pos(place))) {
            place.setType(material);
        }
    }

    /** A row of blocks that grows from here, each on its own region. */
    void row(Block from, BlockFace direction, List<Material> materials) {
        for (int i = 0; i < materials.size(); i++) {
            Block next = from.getRelative(direction, i + 1);
            Material material = materials.get(i);
            this.scheduler.runAtLater(next.getLocation(), () -> place(next, material), i + 1);
        }
    }

    /** Takes ground away, but nothing with a content. */
    void dig(Block place) {
        BlockPos pos = StartIsland.pos(place);
        if (!isHere(place.getLocation()) || StartIsland.isPart(pos) || LuckyItem.isLuckyBlock(place)) return;
        if (!(place.getState(false) instanceof TileState)) place.setType(Material.AIR);
    }
    // endregion
}
