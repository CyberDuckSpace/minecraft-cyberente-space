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
package de.datenente.cyberente.space.combat;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.utils.CustomItem;
import io.papermc.paper.math.Rotations;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What players see of a flying {@link Rocket}: the model of the resource pack, a firework rocket without it, and an armor
 * stand that wears the model for Bedrock players. Nothing of it is saved, so it is gone with its chunk.
 */
final class RocketBody {
    private static final float VIEW_RANGE = 1.5f;

    // An armor stand has no pitch: its left leg tells the resource pack (scripts/generate_rocket.py has the same
    // numbers)
    private static final int SIGNAL_STEP = 4;
    private static final int SIGNAL_LEVEL = 13;
    private static final int SIGNAL_MAX = 24;
    private static final double SIGNAL_DEGREES = 7.5;

    private final boolean folia;
    private final ItemDisplay packModel;
    private final ItemDisplay plainModel;
    private final ArmorStand bedrockModel;

    /** @param place its middle, looking where it flies */
    RocketBody(Plugin plugin, CarViewers viewers, boolean folia, Location place) {
        this.folia = folia;
        World world = place.getWorld();
        ItemStack model = CustomItem.of(Material.PAPER)
                .itemModel(SpaceKeys.of(RocketItem.ID).asString())
                .asItemStack();
        this.packModel = display(place, model, new Quaternionf());
        this.packModel.setVisibleByDefault(false);
        // The picture of the item points up
        this.plainModel =
                display(place, ItemStack.of(RocketItem.LOOK), new Quaternionf().rotateX((float) (Math.PI / 2)));
        this.bedrockModel = BedrockStand.spawn(world, level(place), model);
        this.bedrockModel.setVisibleByDefault(false);
        this.bedrockModel.setLeftLegRotations(Rotations.ofDegrees(0, 0, signal(place.getPitch())));
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().equals(world)) show(plugin, viewers, player);
        }
    }

    private static ItemDisplay display(Location place, ItemStack item, Quaternionf rotation) {
        return place.getWorld().spawn(place, ItemDisplay.class, display -> {
            display.setItemStack(item);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(new Transformation(new Vector3f(), rotation, new Vector3f(1), new Quaternionf()));
            display.setTeleportDuration(1);
            display.setViewRange(VIEW_RANGE);
            display.setPersistent(false);
        });
    }

    private void show(Plugin plugin, CarViewers viewers, Player player) {
        ArmorStand bedrock = this.bedrockModel;
        switch (viewers.shipViewOf(player)) {
            case BEDROCK -> {
                player.showEntity(plugin, bedrock);
                player.hideEntity(plugin, this.plainModel);
            }
            case PACK -> {
                player.showEntity(plugin, this.packModel);
                player.hideEntity(plugin, this.plainModel);
            }
            default -> {
                // Sees the firework rocket like everybody
            }
        }
    }

    /** Degrees of the left leg for this pitch. In the middle of the step, so it does not matter how Geyser rounds. */
    static double signal(float pitch) {
        long step = SIGNAL_LEVEL + Math.round(pitch / SIGNAL_DEGREES);
        return Math.clamp(step, 1, SIGNAL_MAX) * SIGNAL_STEP + SIGNAL_STEP / 2.0;
    }

    private static Location level(Location place) {
        Location level = place.clone();
        level.setPitch(0f);
        return level;
    }

    /** What keeps the time of the rocket. */
    Entity anchor() {
        return this.packModel;
    }

    private Stream<Entity> all() {
        return Stream.of(this.packModel, this.plainModel, this.bedrockModel);
    }

    /** Another plugin can forbid entities. */
    boolean isComplete() {
        return all().allMatch(Entity::isValid);
    }

    void moveTo(Location place) {
        move(this.packModel, place);
        move(this.plainModel, place);
        move(this.bedrockModel, level(place));
    }

    private void move(Entity entity, Location place) {
        // Within one region that is done at once as well
        if (this.folia) entity.teleportAsync(place);
        else entity.teleport(place);
    }

    void remove() {
        all().filter(entity -> !entity.isDead()).forEach(Entity::remove);
    }
}
