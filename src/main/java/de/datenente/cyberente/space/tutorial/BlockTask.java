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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.lobby.TutorialPlaces;
import de.datenente.cyberente.space.tools.HandTool;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Mines, hits or collects blocks that are only there for him: his game is told about them, and an invisible entity at the same place
 * takes the clicks. In the world nothing changes.
 */
final class BlockTask implements TutorialTask {

    /** What he does with them. */
    enum Work {
        /** With a lent mining laser, a few times. */
        MINE(
                "tutorial.task.crystal",
                TutorialPlaces.CRYSTAL,
                Material.AMETHYST_CLUSTER,
                5,
                true,
                Sound.BLOCK_AMETHYST_CLUSTER_BREAK),
        /** With a lent weapon, from where he stands. */
        SHOOT("tutorial.task.targets", TutorialPlaces.TARGETS, Material.TARGET, 1, true, Sound.BLOCK_NOTE_BLOCK_BELL),
        /** With the bare hand. */
        COLLECT(
                "tutorial.task.plants",
                TutorialPlaces.PLANTS,
                Material.TORCHFLOWER,
                1,
                false,
                Sound.BLOCK_CAVE_VINES_PICK_BERRIES);

        private final String textKey;
        private final TutorialPlaces places;
        private final Material look;
        private final int hits;
        private final boolean needsTool;
        private final Sound done;

        Work(String textKey, TutorialPlaces places, Material look, int hits, boolean needsTool, Sound done) {
            this.textKey = textKey;
            this.places = places;
            this.look = look;
            this.hits = hits;
            this.needsTool = needsTool;
            this.done = done;
        }
    }

    /** A click can come as several events. */
    private static final long PAUSE_NANOS = 200_000_000;

    /** His game forgets them when it gets the chunk again. */
    private static final int SHOW_EVERY = 4;

    private static final double RANGE = 24;
    private static final double BEAM_STEP = 0.4;

    /** A little larger than the block, so the click never goes to the block itself. */
    private static final float SIZE = 1.1F;

    /** One block. */
    private static final class Goal {
        private final Location corner;
        private int hits;
        private @Nullable Interaction box;

        private Goal(Location corner, int hits) {
            this.corner = corner;
            this.hits = hits;
        }

        private Location middle() {
            return this.corner.clone().add(0.5, 0.5, 0.5);
        }

        private boolean isDone() {
            return this.hits <= 0;
        }
    }

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Player player;
    private final Work work;
    private final BlockData look;
    private final int slotBefore;
    private final List<Goal> goals;

    private int looks;
    private long lastHit;
    private boolean isOver;

    private BlockTask(
            Plugin plugin, TaskScheduler scheduler, Player player, Work work, int slotBefore, List<Goal> goals) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.player = player;
        this.work = work;
        this.look = work.look.createBlockData();
        this.slotBefore = slotBefore;
        this.goals = goals;
    }

    /**
     * Empty if he has no room for what he needs.
     *
     * @param tool what it looks like; on its own it does nothing
     */
    static Optional<TutorialTask> begin(
            Plugin plugin,
            TaskScheduler scheduler,
            Player player,
            World lobby,
            Work work,
            @Nullable Supplier<ItemStack> tool) {
        int slot = player.getInventory().getHeldItemSlot();
        if (tool != null && !LentItems.giveInHand(player, tool.get())) return Optional.empty();
        List<Goal> goals = work.places.in(lobby).stream()
                .map(corner -> new Goal(corner, work.hits))
                .toList();
        BlockTask task = new BlockTask(plugin, scheduler, player, work, slot, goals);
        for (Goal goal : goals) scheduler.runAt(goal.corner, () -> task.prepare(goal));
        return Optional.of(task);
    }

    /** On the region of the block. */
    private void prepare(Goal goal) {
        boolean isFree = goal.corner.getBlock().isPassable();
        Interaction box = isFree ? spawnBox(goal) : null;
        Object shown = this.scheduler.runOn(
                this.player,
                () -> {
                    if (this.isOver || box == null) {
                        // Somebody has built there: nothing to do for him
                        goal.hits = 0;
                        remove(box);
                        return;
                    }
                    goal.box = box;
                    this.player.showEntity(this.plugin, box);
                    this.player.sendBlockChange(goal.corner, this.look);
                },
                () -> remove(box));
        if (shown == null) remove(box);
    }

    private static Interaction spawnBox(Goal goal) {
        Location feet = goal.corner.clone().add(0.5, (1 - SIZE) / 2, 0.5);
        return feet.getWorld().spawn(feet, Interaction.class, made -> {
            made.setPersistent(false);
            made.setVisibleByDefault(false);
            made.setInteractionWidth(SIZE);
            made.setInteractionHeight(SIZE);
            made.setResponsive(true);
        });
    }

    private void remove(@Nullable Interaction box) {
        if (box != null) this.scheduler.runOn(box, box::remove, null);
    }

    // region Work
    @Override
    public String textKey() {
        return this.work.textKey;
    }

    @Override
    public boolean isDone() {
        if (this.looks++ % SHOW_EVERY == 0) {
            for (Goal goal : this.goals) {
                if (!goal.isDone() && goal.box != null) this.player.sendBlockChange(goal.corner, this.look);
            }
        }
        return this.goals.stream().allMatch(Goal::isDone);
    }

    @Override
    public boolean click(Entity clicked) {
        Optional<Goal> found =
                this.goals.stream().filter(goal -> clicked.equals(goal.box)).findFirst();
        if (found.isEmpty()) return false;
        if (this.work == Work.SHOOT) useLent();
        else if (!this.work.needsTool || LentItems.isHeldBy(this.player)) hit(found.get());
        return true;
    }

    /** He shoots at what he looks at; the mining laser reaches as far as his hand. */
    @Override
    public void useLent() {
        if (this.work != Work.SHOOT || !LentItems.isHeldBy(this.player) || isTooSoon()) return;
        Location eye = this.player.getEyeLocation();
        Vector way = eye.getDirection();
        Goal nearest = null;
        double distance = RANGE;
        for (Goal goal : this.goals) {
            if (goal.isDone() || goal.box == null) continue;
            var hit = BoundingBox.of(goal.middle(), SIZE / 2.0, SIZE / 2.0, SIZE / 2.0)
                    .rayTrace(eye.toVector(), way, distance);
            if (hit == null) continue;
            nearest = goal;
            distance = hit.getHitPosition().distance(eye.toVector());
        }
        this.player.playSound(this.player, Sound.ENTITY_BLAZE_SHOOT, 0.4F, 1.8F);
        beam(eye.toVector().add(way.multiply(distance)));
        this.lastHit = System.nanoTime();
        if (nearest != null) chip(nearest);
    }

    private void hit(Goal goal) {
        if (goal.isDone() || isTooSoon()) return;
        this.lastHit = System.nanoTime();
        if (this.work == Work.MINE) beam(goal.middle().toVector());
        chip(goal);
    }

    private boolean isTooSoon() {
        return this.lastHit != 0 && System.nanoTime() - this.lastHit < PAUSE_NANOS;
    }

    private void beam(Vector end) {
        Vector at = HandTool.muzzle(this.player.getEyeLocation());
        Vector step = end.clone().subtract(at);
        int steps = (int) Math.ceil(step.length() / BEAM_STEP);
        if (steps == 0) return;
        step.multiply(1.0 / steps);
        for (int i = 0; i < steps; i++) {
            at.add(step);
            this.player.spawnParticle(Particle.ELECTRIC_SPARK, at.getX(), at.getY(), at.getZ(), 1, 0, 0, 0, 0);
        }
    }

    private void chip(Goal goal) {
        goal.hits--;
        this.player.spawnParticle(Particle.BLOCK, goal.middle(), goal.isDone() ? 30 : 8, 0.25, 0.25, 0.25, this.look);
        if (!goal.isDone()) {
            this.player.playSound(goal.middle(), this.look.getSoundGroup().getHitSound(), 1, 1);
            return;
        }
        this.player.playSound(goal.middle(), this.work.done, 1, 1);
        clear(goal);
    }
    // endregion

    /** On his thread. */
    private void clear(Goal goal) {
        if (goal.box == null) return;
        remove(goal.box);
        goal.box = null;
        if (this.player.getWorld().equals(goal.corner.getWorld())) {
            this.player.sendBlockChange(goal.corner, Material.AIR.createBlockData());
        }
    }

    @Override
    public void end() {
        this.isOver = true;
        this.goals.forEach(this::clear);
        if (!this.work.needsTool) return;
        LentItems.takeBack(this.player);
        this.player.getInventory().setHeldItemSlot(this.slotBefore);
    }
}
