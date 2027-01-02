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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A parachute of wool above somebody who comes down, until they have landed. It rides on them and is made of blocks, so nobody needs
 * the resource pack. Bedrock players see no displays; for them an invisible armor stand wears a block of wool.
 */
public final class Parachutes {

    /** Of a part before the parachute unfolds. */
    private static final float FOLDED = 0.15f;

    private static final long UNFOLD_TICKS = 2;
    private static final int UNFOLDING_TICKS = 6;
    private static final long LOOK_TICKS = 2;

    /** Nobody falls this long from where it opens. */
    private static final int MAX_LOOKS = 300;

    private static final double BEDROCK_SCALE = 3;

    private static final float THICK = 0.12f;
    private static final float STRING = 0.03f;

    /** Above the head. */
    private static final float TOP = 2.4f;

    private static final float DEPTH = 1.8f;
    private static final float MIDDLE_WIDTH = 1.3f;
    private static final float SIDE_WIDTH = 1.1f;
    private static final float SLOPE = (float) Math.toRadians(32);

    private static final List<Part> PARTS = parts();

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Predicate<Player> isBedrock;

    public Parachutes(Plugin plugin, TaskScheduler scheduler, Predicate<Player> isBedrock) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.isBedrock = isBedrock;
    }

    /** A stretched and turned block, relative to the top of the head. */
    record Part(Material block, Vector3f middle, Vector3f size, Quaternionf turn) {

        /** @param scale below 1 it is folded */
        Transformation at(float scale) {
            Vector3f grown = new Vector3f(this.size).mul(scale);
            // A block is drawn from its corner
            Vector3f corner = this.turn.transform(new Vector3f(grown).mul(-0.5f));
            return new Transformation(
                    new Vector3f(this.middle).mul(scale).add(corner),
                    new Quaternionf(this.turn),
                    grown,
                    new Quaternionf());
        }
    }

    private static List<Part> parts() {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(
                Material.YELLOW_WOOL,
                new Vector3f(0, TOP, 0),
                new Vector3f(MIDDLE_WIDTH, THICK, DEPTH),
                new Quaternionf()));
        for (int side : new int[] {-1, 1}) {
            float halfX = (float) Math.cos(SLOPE) * SIDE_WIDTH / 2;
            float halfY = (float) Math.sin(SLOPE) * SIDE_WIDTH / 2;
            Vector3f middle = new Vector3f(side * (MIDDLE_WIDTH / 2 + halfX), TOP - halfY, 0);
            parts.add(new Part(
                    Material.WHITE_WOOL,
                    middle,
                    new Vector3f(SIDE_WIDTH, THICK, DEPTH),
                    new Quaternionf().rotationZ(-side * SLOPE)));
            for (int end : new int[] {-1, 1}) {
                Vector3f edge = new Vector3f(side * (MIDDLE_WIDTH / 2 + 2 * halfX), TOP - 2 * halfY, end * DEPTH / 2);
                parts.add(string(new Vector3f(side * 0.3f, -0.4f, 0), edge));
            }
        }
        return List.copyOf(parts);
    }

    private static Part string(Vector3f from, Vector3f to) {
        Vector3f way = new Vector3f(to).sub(from);
        return new Part(
                Material.WHITE_CONCRETE,
                new Vector3f(from).add(to).mul(0.5f),
                new Vector3f(STRING, way.length(), STRING),
                new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way.normalize(new Vector3f())));
    }

    static List<Part> model() {
        return PARTS;
    }

    /** On the player's thread. */
    public void open(Player player) {
        if (SafeFall.hasLanded(player) || !player.getPassengers().isEmpty()) return;
        Location place = player.getLocation();
        place.setPitch(0);
        List<BlockDisplay> canopy =
                PARTS.stream().map(part -> display(place, part)).toList();
        List<Entity> all = new ArrayList<>(canopy);
        all.add(stand(place));
        all.forEach(player::addPassenger);
        place.getWorld().playSound(place, Sound.ITEM_ARMOR_EQUIP_ELYTRA, 1f, 0.8f);
        BlockDisplay first = canopy.getFirst();
        this.scheduler.runOnLater(first, () -> unfold(canopy), null, UNFOLD_TICKS);
        Watch watch = new Watch(player, all);
        this.scheduler.runOnTimer(first, watch::look, watch::close, LOOK_TICKS, LOOK_TICKS);
    }

    private static BlockDisplay display(Location place, Part part) {
        return place.getWorld().spawn(place, BlockDisplay.class, made -> {
            made.setPersistent(false);
            made.setBlock(part.block().createBlockData());
            made.setTransformation(part.at(FOLDED));
        });
    }

    private ArmorStand stand(Location place) {
        ArmorStand stand = place.getWorld().spawn(place, ArmorStand.class, made -> {
            made.setPersistent(false);
            made.setVisibleByDefault(false);
            made.setInvisible(true);
            made.setMarker(true);
            made.setInvulnerable(true);
            made.setGravity(false);
            AttributeInstance scale = made.getAttribute(Attribute.SCALE);
            if (scale != null) scale.setBaseValue(BEDROCK_SCALE);
            made.getEquipment().setItem(EquipmentSlot.HEAD, ItemStack.of(Material.YELLOW_WOOL));
        });
        Bukkit.getOnlinePlayers().stream()
                .filter(this.isBedrock)
                .forEach(viewer -> viewer.showEntity(this.plugin, stand));
        return stand;
    }

    private static void unfold(List<BlockDisplay> canopy) {
        for (int i = 0; i < canopy.size(); i++) {
            BlockDisplay display = canopy.get(i);
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(UNFOLDING_TICKS);
            display.setTransformation(PARTS.get(i).at(1));
        }
    }

    /** Takes the parachute away in the end. */
    private static final class Watch {
        private final Player player;
        private final List<Entity> parts;
        private int looks;

        Watch(Player player, List<Entity> parts) {
            this.player = player;
            this.parts = parts;
        }

        void look(TaskHandle task) {
            // Whoever left the server or the world does not carry it any more, and may be on another thread
            boolean isWorn = this.parts.getFirst().getVehicle() == this.player;
            if (isWorn && this.looks++ < MAX_LOOKS && !SafeFall.hasLanded(this.player)) return;
            task.cancel();
            close();
        }

        void close() {
            this.parts.forEach(Entity::remove);
        }
    }
}
