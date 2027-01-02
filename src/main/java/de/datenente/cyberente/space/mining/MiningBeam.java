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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.moon.laser.LaserBeam;
import de.datenente.cyberente.space.ores.DigSpeed;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.tools.HandMotion;
import de.datenente.cyberente.space.tools.HandTool;
import de.datenente.cyberente.space.upgrades.MiningPower;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * The beam of one {@link MiningLaser} while it is on: each tick a bit of the block the player looks at breaks. It is on for
 * as long as somebody presses the button; where the server does not hear that, it ends when there is nothing to mine for a while.
 * On the region of the player.
 */
final class MiningBeam {

    /** A held button clicks about every four ticks. */
    static final int HELD_TICKS = 8;

    /** Without a button to hold: this long without a block, and it is off. */
    static final int IDLE_TICKS = 40;

    /** Between two blocks, as by hand. */
    private static final int PAUSE_TICKS = 5;

    private static final int SHOW_TICKS = 3;
    private static final int SOUND_TICKS = 4;

    /** Cracks have this many pictures. */
    private static final int CRACKS = 9;

    private static final LaserBeam.Look LOOK = new LaserBeam.Look(
            Material.ORANGE_CONCRETE,
            0.05f,
            Material.ORANGE_STAINED_GLASS,
            0.13f,
            new Particle.DustOptions(Color.fromRGB(0xFF8A1E), 0.7f),
            1.2,
            SHOW_TICKS + 1L);

    /** What all beams need. */
    record Services(
            TaskScheduler scheduler,
            Messages messages,
            MiningTools tools,
            BlockMiner miner,
            HandMotion motion,
            BooleanSupplier enabled) {}

    private final Services services;
    private final Player player;
    private final boolean isHeld;
    private final Runnable onEnd;

    /** From another thread when the player leaves. */
    private volatile boolean isOff;

    private int tick;
    private int lastPress;
    private int lastBlock;
    private int nextBlock;

    private @Nullable Block target;

    /** It cannot be mined, or somebody was against it. */
    private boolean isRefused;

    private double progress;
    private int cracks;

    /**
     * @param isHeld whether the button has to be held
     * @param onEnd once, when it is off
     */
    MiningBeam(Services services, Player player, boolean isHeld, Runnable onEnd) {
        this.services = services;
        this.player = player;
        this.isHeld = isHeld;
        this.onEnd = onEnd;
    }

    void start() {
        this.services.motion().works(this.player);
        TaskHandle task = this.services.scheduler().runOnTimer(this.player, this::tick, this::end, 1, 1);
        if (task == null) end();
    }

    /** The button is still down. */
    void press() {
        this.lastPress = this.tick;
    }

    void stop() {
        if (this.isOff) return;
        leave();
        end();
    }

    private void end() {
        if (this.isOff) return;
        this.isOff = true;
        this.services.motion().stops(this.player);
        this.onEnd.run();
    }

    private void tick(TaskHandle task) {
        if (this.isOff) {
            task.cancel();
            return;
        }
        this.tick++;
        if (!goesOn()) {
            stop();
            task.cancel();
            return;
        }
        Location eye = this.player.getEyeLocation();
        MiningPower power = this.services.tools().power(this.player);
        RegionRay.Aim aim = RegionRay.aim(eye, eye.getDirection(), power.reach());
        if (this.tick % SHOW_TICKS == 1) show(eye, aim);
        if (aim.block() == null || aim.face() == null) {
            leave();
            return;
        }
        if (!aim.block().equals(this.target)) look(aim.block());
        if (this.isRefused) return;
        this.lastBlock = this.tick;
        if (this.tick < this.nextBlock) return;
        this.progress += DigSpeed.of(
                PlanetOre.mined(aim.block()), this.player.getInventory().getItemInMainHand());
        if (this.progress < 1) {
            crack(aim.block(), (int) (this.progress * CRACKS));
            return;
        }
        crack(aim.block(), 0);
        this.progress = 0;
        this.nextBlock = this.tick + PAUSE_TICKS;
        // What is protected is not tried again and again
        this.isRefused = !this.services.miner().mine(this.player, aim.block(), aim.face());
        this.services.motion().works(this.player);
        // Nobody holds the button of an empty one, and on Bedrock nobody has to switch it off
        if (!this.services.tools().checkBattery(this.player)) stop();
    }

    private boolean goesOn() {
        boolean isWanted =
                this.isHeld ? this.tick - this.lastPress <= HELD_TICKS : this.tick - this.lastBlock <= IDLE_TICKS;
        return isWanted
                && canUse(this.player)
                && this.services.enabled().getAsBoolean()
                && this.services.tools().laser().isHeldBy(this.player);
    }

    static boolean canUse(Player player) {
        boolean isBuilding = player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.CREATIVE;
        return isBuilding && !player.isDead() && !player.isInsideVehicle();
    }

    // region Block
    private void look(Block block) {
        leave();
        this.target = block;
        this.isRefused = !MiningRules.allows(block);
        if (this.isRefused) this.player.sendActionBar(this.services.messages().text("mining.refused"));
    }

    private void leave() {
        if (this.target != null) crack(this.target, 0);
        this.target = null;
        this.progress = 0;
        this.isRefused = false;
    }

    /** @param stage 0 = none */
    private void crack(Block block, int stage) {
        if (stage == this.cracks) return;
        this.cracks = stage;
        // The own number of the player is for what they mine by hand
        int source = -1 - this.player.getEntityId();
        for (Player viewer : viewers(block)) {
            viewer.sendBlockDamage(block.getLocation(), (float) stage / CRACKS, source);
        }
    }

    private Collection<Player> viewers(Block block) {
        if (RegionRay.isHere(block.getWorld(), BoundingBox.of(block))) {
            return block.getWorld().getPlayersSeeingChunk(block.getX() >> 4, block.getZ() >> 4);
        }
        return block.getWorld().equals(this.player.getWorld()) ? List.of(this.player) : List.of();
    }
    // endregion

    private void show(Location eye, RegionRay.Aim aim) {
        Location muzzle = HandTool.muzzle(eye).toLocation(eye.getWorld());
        LaserBeam.show(muzzle, aim.end(), LOOK, this.services.scheduler());
        if (this.tick % (SHOW_TICKS * SOUND_TICKS) == 1) {
            SoundGroup.BEAMS.around(muzzle, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 0.6f, 2f);
        }
        if (aim.block() == null || this.isRefused) return;
        eye.getWorld()
                .spawnParticle(
                        Particle.BLOCK,
                        aim.end(),
                        4,
                        0.1,
                        0.1,
                        0.1,
                        0,
                        aim.block().getBlockData());
        eye.getWorld()
                .playSound(aim.end(), aim.block().getBlockSoundGroup().getHitSound(), SoundCategory.BLOCKS, 0.3f, 0.8f);
    }
}
