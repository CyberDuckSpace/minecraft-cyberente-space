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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.utils.CustomItem;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What players see of a {@link HeavyObject}: the model of the resource pack, blocks without it, and an armor stand that
 * wears the model for Bedrock players. The box to click is the same for all. Nothing of it is saved.
 */
final class HeavyBody {

    /** Clients move the displays over this many ticks, a new position comes as often. */
    static final int MOVE_TICKS = 2;

    /** An item model is drawn around its middle, half a block above its lower edge. */
    private static final float MODEL_HEIGHT = 0.5f;

    private static final float VIEW_RANGE = 1.5f;

    private final Plugin plugin;
    private final CarViewers viewers;
    private final boolean folia;
    private final Interaction box;
    private final ItemDisplay packModel;
    private final List<BlockDisplay> blocks;
    private final ArmorStand bedrockModel;

    HeavyBody(Plugin plugin, CarViewers viewers, boolean folia, Location foot, HeavyKind kind) {
        this.plugin = plugin;
        this.viewers = viewers;
        this.folia = folia;
        World world = foot.getWorld();
        ItemStack model =
                CustomItem.of(Material.PAPER).itemModel(kind.itemModel()).asItemStack();
        this.box = world.spawn(foot, Interaction.class, interaction -> {
            interaction.setInteractionWidth((float) kind.width());
            interaction.setInteractionHeight((float) kind.height());
            interaction.setResponsive(true);
            keepOut(interaction);
        });
        this.packModel = world.spawn(foot, ItemDisplay.class, display -> {
            display.setItemStack(model);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(new Transformation(
                    new Vector3f(0, MODEL_HEIGHT, 0), new Quaternionf(), new Vector3f(1), new Quaternionf()));
            display.setVisibleByDefault(false);
            prepare(display);
        });
        this.blocks = kind.parts().stream()
                .map(part -> world.spawn(foot, BlockDisplay.class, display -> {
                    display.setBlock(part.block().createBlockData());
                    display.setTransformation(new Transformation(
                            new Vector3f(part.size()).mul(-0.5f).add(part.middle()),
                            new Quaternionf(),
                            new Vector3f(part.size()),
                            new Quaternionf()));
                    prepare(display);
                }))
                .toList();
        this.bedrockModel = BedrockStand.spawn(world, foot, model);
        this.bedrockModel.setVisibleByDefault(false);
        keepOut(this.bedrockModel);
        showToPlayers();
    }

    private static void prepare(Display display) {
        display.setTeleportDuration(MOVE_TICKS);
        display.setViewRange(VIEW_RANGE);
        keepOut(display);
    }

    /** Not saved, and marked: what comes back with a chunk belongs to nobody any more. */
    private static void keepOut(Entity entity) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(HeavyObjects.KEY, PersistentDataType.BOOLEAN, true);
    }

    /** What it is known by. */
    Interaction box() {
        return this.box;
    }

    private Stream<Entity> all() {
        return Stream.concat(Stream.of(this.box, this.packModel, this.bedrockModel), this.blocks.stream());
    }

    boolean isComplete() {
        return all().allMatch(Entity::isValid);
    }

    void moveTo(Location foot) {
        all().forEach(entity -> move(entity, foot, this.folia));
    }

    static void move(Entity entity, Location place, boolean folia) {
        // Within one region that is done at once as well
        if (folia) entity.teleportAsync(place);
        else entity.teleport(place);
    }

    /** Who came later or has loaded the pack only now sees the right one too. */
    void showToPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(this.box.getWorld())) continue;
            switch (this.viewers.shipViewOf(player)) {
                case BEDROCK -> {
                    player.showEntity(this.plugin, this.bedrockModel);
                    this.blocks.forEach(block -> player.hideEntity(this.plugin, block));
                }
                case PACK -> {
                    player.showEntity(this.plugin, this.packModel);
                    this.blocks.forEach(block -> player.hideEntity(this.plugin, block));
                }
                default -> {
                    player.hideEntity(this.plugin, this.packModel);
                    this.blocks.forEach(block -> player.showEntity(this.plugin, block));
                }
            }
        }
    }

    /** Those who see it on Bedrock, where beams are no blocks. */
    List<Player> bedrockViewers() {
        return this.box.getTrackedBy().stream().filter(this.viewers::isBedrock).toList();
    }

    void remove() {
        all().filter(entity -> !entity.isDead()).forEach(Entity::remove);
    }
}
