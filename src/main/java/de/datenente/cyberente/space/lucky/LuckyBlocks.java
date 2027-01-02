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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.modes.MinigameMode;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

/**
 * Whoever breaks a Lucky Block opens it: one of the {@link LuckyOutcomes} happens, and there are always a few blocks to go on
 * building with.
 */
final class LuckyBlocks implements Listener {

    private static final int MIN_BRICKS = 5;
    private static final int MORE_BRICKS = 4;

    private static final List<Material> BRICKS = List.of(
            Material.RED_WOOL,
            Material.ORANGE_WOOL,
            Material.YELLOW_WOOL,
            Material.LIME_WOOL,
            Material.LIGHT_BLUE_WOOL,
            Material.PURPLE_WOOL,
            Material.PINK_WOOL);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BuildMode buildMode;
    private final BooleanSupplier enabled;
    private final MinigameMode mode;
    private final LuckyRefill refill;
    private final LuckyItem item;
    private final Consumer<Player> onOpened;
    private final LuckyDraw draw = new LuckyDraw(LuckyOutcomes.all());

    LuckyBlocks(
            TaskScheduler scheduler,
            Messages messages,
            BuildMode buildMode,
            BooleanSupplier enabled,
            MinigameMode mode,
            LuckyRefill refill,
            LuckyItem item,
            Consumer<Player> onOpened) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.buildMode = buildMode;
        this.enabled = enabled;
        this.mode = mode;
        this.refill = refill;
        this.item = item;
        this.onOpened = onOpened;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        if (!LuckyItem.isLuckyBlock(block) || this.buildMode.isOn(player)) return;
        if (!this.enabled.getAsBoolean() || !this.mode.isIn(block.getWorld()) || !this.mode.isIn(player)) {
            event.setCancelled(true);
            player.sendActionBar(this.messages.text("lucky.shut"));
            return;
        }
        event.setDropItems(false);
        event.setExpToDrop(0);
        this.refill.opened(block);
        // The block is still there until the event is over
        this.scheduler.runOn(player, () -> open(player, block), null);
    }

    private void open(Player player, Block block) {
        if (player.isDead() || !player.getWorld().equals(block.getWorld())) return;
        this.onOpened.accept(player);
        Random random = ThreadLocalRandom.current();
        Opening opening = new Opening(player, block, random, this.item, this.scheduler);
        show(opening, this.draw.draw(random, StartIsland.isNear(block)));
    }

    /** Lets an outcome happen. On the player's thread. */
    void show(Opening opening, LuckyOutcome outcome) {
        opening.world().spawnParticle(Particle.FIREWORK, opening.center(), 20, 0.3, 0.3, 0.3, 0.1);
        opening.world().playSound(opening.center(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1.2f);
        opening.drop(opening.pick(BRICKS), MIN_BRICKS + opening.random().nextInt(MORE_BRICKS));
        opening.player().sendActionBar(this.messages.text(outcome.textKey()));
        outcome.effect().apply(opening);
    }
}
