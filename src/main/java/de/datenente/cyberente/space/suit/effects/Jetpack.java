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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Lifts the player while they hold the jump key in the air, on Java and Bedrock alike. The lift is the levitation of the
 * game: the client flies by itself without jerking, the server does not kick for flying, and low gravity makes no
 * difference. On the ground the tank fills up again.
 */
final class Jetpack {

    /** What a level can do: ticks of flight and the strength of the levitation. */
    private record Engine(int ticks, int amplifier) {}

    private static final List<Engine> ENGINES = List.of(new Engine(40, 3), new Engine(70, 4), new Engine(100, 5));

    private static final long STEP_TICKS = 2;
    private static final int TICKS_PER_SECOND = 20;

    /** Also in weak armor. */
    private static final int MIN_TICKS = 10;

    /** So long the lift stays if nobody renews it, e.g. after a crash. */
    private static final int LIFT_TICKS = 10;

    private static final int RENEW_BELOW_TICKS = 6;

    /** Filling takes twice as long as flying. */
    private static final int FILL_PER_TWO_TICKS = 1;

    private static final int BARS = 20;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final DevicePower battery;
    private final Predicate<Player> hidden;

    /** Ticks of flight that were used since the tank was full. */
    private final Map<UUID, Integer> used = new ConcurrentHashMap<>();

    private final Map<UUID, TaskHandle> flying = new ConcurrentHashMap<>();

    /**
     * @param battery drained while it flies; the tank is only for one flight
     * @param hidden whether somebody is invisible: fire and noise would give them away
     */
    Jetpack(TaskScheduler scheduler, Messages messages, DevicePower battery, Predicate<Player> hidden) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.battery = battery;
        this.hidden = hidden;
    }

    // region Flying
    /** The jump key was pressed. On the ground that is a normal jump. */
    void press(Player player, Worn worn) {
        int level = worn.level(SuitModule.JETPACK);
        if (level == 0 || !canFly(player) || this.flying.containsKey(player.getUniqueId())) return;
        if (!this.battery.check(player, suit(player), DeviceKind.JETPACK)) return;
        Engine full = ENGINES.get(level - 1);
        int ticks = Math.max(MIN_TICKS, (int) Math.round(worn.scaled(SuitModule.JETPACK, full.ticks())));
        Engine engine = new Engine(ticks, full.amplifier());
        if (used(player) >= engine.ticks()) {
            player.sendActionBar(this.messages.text("suit.jetpack.empty"));
            return;
        }
        this.flying.put(
                player.getUniqueId(),
                this.scheduler.runOnTimer(player, task -> fly(player, engine), null, 1L, STEP_TICKS));
    }

    @SuppressWarnings("deprecation") // The client says whether it stands on the ground: nothing depends on it but fuel
    private static boolean canFly(Player player) {
        boolean isBusy = player.isInsideVehicle() || player.isGliding() || player.isInWater() || player.isClimbing();
        boolean canFlyAnyway = player.getAllowFlight() || player.getGameMode() == GameMode.SPECTATOR;
        return !isBusy && !canFlyAnyway && !player.isDead() && !player.isOnGround();
    }

    private void fly(Player player, Engine engine) {
        int used = used(player);
        if (used >= engine.ticks() || !player.getCurrentInput().isJump() || !canFly(player)) {
            stop(player);
            return;
        }
        this.used.put(player.getUniqueId(), used + (int) STEP_TICKS);
        lift(player, engine);
        player.setFallDistance(0);
        ItemStack suit = suit(player);
        this.battery.use(player, suit, DeviceKind.JETPACK, (double) STEP_TICKS / TICKS_PER_SECOND);
        if (!this.battery.works(player, suit, DeviceKind.JETPACK)) {
            stop(player);
            return;
        }
        if (player.getTicksLived() % 4 < STEP_TICKS) show(player, engine);
    }

    /** The part it is built into. */
    private static ItemStack suit(Player player) {
        return player.getInventory().getItem(EquipmentSlot.CHEST);
    }

    private static void lift(Player player, Engine engine) {
        PotionEffect present = player.getPotionEffect(PotionEffectType.LEVITATION);
        // That of a shulker goes on
        if (present != null && (!isOurs(present) || present.getDuration() > RENEW_BELOW_TICKS)) return;
        player.addPotionEffect(
                new PotionEffect(PotionEffectType.LEVITATION, LIFT_TICKS, engine.amplifier(), true, false, false));
    }

    private static boolean isOurs(PotionEffect effect) {
        return effect.isAmbient() && !effect.hasIcon() && effect.getDuration() <= LIFT_TICKS;
    }

    /** They let go, took it off or left. */
    void stop(Player player) {
        TaskHandle task = this.flying.remove(player.getUniqueId());
        if (task == null) return;
        task.cancel();
        PotionEffect present = player.getPotionEffect(PotionEffectType.LEVITATION);
        if (present != null && isOurs(present)) player.removePotionEffect(PotionEffectType.LEVITATION);
    }
    // endregion

    // region Tank
    private int used(Player player) {
        return this.used.getOrDefault(player.getUniqueId(), 0);
    }

    /** @param ticks since the last time */
    @SuppressWarnings("deprecation")
    void fill(Player player, int ticks) {
        if (!player.isOnGround() || this.flying.containsKey(player.getUniqueId())) return;
        int left = used(player) - ticks * FILL_PER_TWO_TICKS / 2;
        if (left > 0) this.used.put(player.getUniqueId(), left);
        else this.used.remove(player.getUniqueId());
    }

    /** They left the server. Next time the tank is full: it is not worth saving. */
    void forget(Player player) {
        stop(player);
        this.used.remove(player.getUniqueId());
    }
    // endregion

    private void show(Player player, Engine engine) {
        int left = Math.max(0, engine.ticks() - used(player));
        int full = Math.ceilDiv(left * BARS, engine.ticks());
        player.sendActionBar(this.messages
                .text("suit.jetpack.tank", "|".repeat(full), "|".repeat(BARS - full))
                .append(this.battery.hint(player, suit(player), DeviceKind.JETPACK)));
        if (this.hidden.test(player)) return;
        Location back = player.getLocation();
        back.add(back.getDirection().setY(0).multiply(-0.35)).add(0, 0.7, 0);
        player.getWorld().spawnParticle(Particle.FLAME, back, 4, 0.12, 0.05, 0.12, 0.02);
        player.getWorld().spawnParticle(Particle.SMOKE, back, 3, 0.12, 0.05, 0.12, 0.02);
        SoundGroup.JETPACK.around(back, Sound.ENTITY_BREEZE_IDLE_AIR, SoundCategory.PLAYERS, 0.4f, 1.6f);
    }
}
