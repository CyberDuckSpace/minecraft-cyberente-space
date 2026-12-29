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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.space.guns.LaserShot;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/** Finds the places where guards come out of the ground. */
final class GuardPosts {

    private static final int TRIES = 24;

    /** From the monster (blocks). */
    private static final double CLOSEST = 3;

    private static final double FURTHEST = 9;

    /** The ground is searched from here above the feet of the monster ... */
    private static final int ABOVE = 2;

    /** ... down to here, for those that fly. */
    static final int BELOW = 24;

    /** Free blocks above the ground. */
    private static final int ROOM = (int) Math.ceil(GuardFigure.HEIGHT);

    /** Its feet touch the ground, which is not in its way. */
    private static final double GAP = 0.05;

    /** The blocks of one column, by height. */
    interface Column {

        /** Somebody can stand on it. */
        boolean isGround(int y);

        /** Somebody can stand in it. */
        boolean isFree(int y);
    }

    private final Predicate<Block> isProtected;

    /** @param isProtected guards stay inside */
    GuardPosts(Predicate<Block> isProtected) {
        this.isProtected = isProtected;
    }

    /** With a clear view of the monster, or null. On its region. */
    @Nullable Location near(Mob mob) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location around = mob.getLocation();
        for (int attempt = 0; attempt < TRIES; attempt++) {
            double angle = random.nextDouble(2 * Math.PI);
            double distance = random.nextDouble(CLOSEST, FURTHEST);
            Location place = around.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            if (!place.isChunkLoaded() || !Bukkit.isOwnedByCurrentRegion(place)) continue;
            OptionalInt feet = feet(columnOf(place), around.getBlockY() + ABOVE);
            if (feet.isEmpty()) continue;
            Location post =
                    new Location(around.getWorld(), place.getBlockX() + 0.5, feet.getAsInt(), place.getBlockZ() + 0.5);
            if (isGood(post, mob)) return facing(post, mob);
        }
        return null;
    }

    private boolean isGood(Location post, Mob mob) {
        return this.isProtected.test(post.getBlock())
                && isEmpty(post)
                && LaserShot.isClear(post.clone().add(0, GuardFigure.EYES, 0), mob);
    }

    /** No wall and nobody is in its way. */
    private static boolean isEmpty(Location post) {
        BoundingBox body = GuardFigure.body(post.clone().add(0, GAP, 0));
        return !post.getWorld().hasCollisionsIn(body)
                && post.getWorld()
                        .getNearbyEntities(body, LivingEntity.class::isInstance)
                        .isEmpty();
    }

    private static Location facing(Location post, Mob mob) {
        Location look = post.clone();
        look.setDirection(mob.getLocation().subtract(post).toVector());
        look.setPitch(0);
        return look;
    }

    /** The highest place with enough room for a body, searching downwards. */
    static OptionalInt feet(Column column, int from) {
        for (int y = from; y >= from - BELOW; y--) {
            if (column.isGround(y - 1) && IntStream.range(y, y + ROOM).allMatch(column::isFree))
                return OptionalInt.of(y);
        }
        return OptionalInt.empty();
    }

    private static Column columnOf(Location place) {
        World world = place.getWorld();
        int x = place.getBlockX();
        int z = place.getBlockZ();
        return new Column() {
            @Override
            public boolean isGround(int y) {
                Block block = world.getBlockAt(x, y, z);
                // Only whole blocks: on a slab or a fence it would not stand on the ground
                return block.isSolid() && block.getBoundingBox().getVolume() == 1;
            }

            @Override
            public boolean isFree(int y) {
                Block block = world.getBlockAt(x, y, z);
                return block.isPassable() && !block.isLiquid();
            }
        };
    }
}
