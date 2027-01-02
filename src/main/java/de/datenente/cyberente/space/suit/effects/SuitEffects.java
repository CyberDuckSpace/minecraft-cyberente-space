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
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Lets the modules work that a player wears. What only changes attributes is set once; only players with one of the
 * {@link #TIMED} modules have a task of their own. All on the player's thread.
 */
public final class SuitEffects {

    private static final Set<SuitModule> TIMED =
            Set.of(SuitModule.NIGHT_VISION, SuitModule.SHIELD, SuitModule.MAGNET, SuitModule.JETPACK);

    private static final int INTERVAL_TICKS = 10;

    /**
     * What the effects ask about the server and its players.
     *
     * @param battery of the jetpack
     */
    public record Surroundings(
            Predicate<World> spaceWorld, Predicate<Player> bedrock, Predicate<Player> hidden, DevicePower battery) {}

    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;
    private final SuitRules rules;
    private final NightVision nightVision;
    private final Shield shield = new Shield();
    private final Magnet magnet = new Magnet();
    private final Jetpack jetpack;
    private final Scanner scanner;
    private final Swimming swimming;

    private final Map<UUID, Worn> wearers = new ConcurrentHashMap<>();
    private final Map<UUID, TaskHandle> tasks = new ConcurrentHashMap<>();

    public SuitEffects(
            Plugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            BooleanSupplier enabled,
            SuitRules rules,
            Surroundings surroundings) {
        this.scheduler = scheduler;
        this.rules = rules;
        this.enabled = enabled;
        this.nightVision = new NightVision(surroundings.spaceWorld());
        this.jetpack = new Jetpack(scheduler, messages, surroundings.battery(), surroundings.hidden());
        this.scanner = new Scanner(plugin, scheduler, messages, surroundings.bedrock());
        this.swimming = new Swimming(scheduler, surroundings.bedrock(), this::worn);
    }

    // region Wearers
    /** The switch was used. */
    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) this.scheduler.runOn(player, () -> refresh(player), null);
    }

    /** Looks at what the player wears now. */
    void refresh(Player player) {
        Worn before = worn(player);
        Worn now = this.enabled.getAsBoolean() ? Worn.by(player, this.rules) : Worn.NOTHING;
        // Also if nothing changed: after a death the player has new attributes
        AttributeModules.apply(player, now);
        if (now.equals(before)) return;
        if (now.isEmpty()) this.wearers.remove(player.getUniqueId());
        else this.wearers.put(player.getUniqueId(), now);

        if (now.level(SuitModule.SHIELD) != before.level(SuitModule.SHIELD)) this.shield.rest(player);
        if (now.level(SuitModule.JETPACK) != before.level(SuitModule.JETPACK)) this.jetpack.stop(player);
        if (now.level(SuitModule.NIGHT_VISION) == 0 && before.level(SuitModule.NIGHT_VISION) > 0) {
            NightVision.end(player);
        }
        if (TIMED.stream().anyMatch(module -> now.level(module) > 0)) start(player);
        else stop(player.getUniqueId());
    }

    private Worn worn(Player player) {
        return this.wearers.getOrDefault(player.getUniqueId(), Worn.NOTHING);
    }

    void left(Player player) {
        stop(player.getUniqueId());
        this.jetpack.forget(player);
        this.shield.forget(player);
        this.scanner.forget(player);
        this.swimming.stop(player);
        // It would be saved with the player
        NightVision.end(player);
        this.wearers.remove(player.getUniqueId());
    }
    // endregion

    // region Task
    private void start(Player player) {
        this.tasks.computeIfAbsent(
                player.getUniqueId(),
                uuid -> this.scheduler.runOnTimer(player, task -> tick(player), null, 1L, INTERVAL_TICKS));
    }

    private void stop(UUID uuid) {
        TaskHandle task = this.tasks.remove(uuid);
        if (task != null) task.cancel();
    }

    private void tick(Player player) {
        if (player.isDead()) return;
        Worn worn = worn(player);
        this.nightVision.tick(player, worn);
        this.shield.tick(player, worn);
        this.magnet.tick(player, worn);
        this.jetpack.fill(player, INTERVAL_TICKS);
    }
    // endregion

    // region What happens to a wearer
    void hurt(Player player) {
        if (worn(player).level(SuitModule.SHIELD) > 0) this.shield.rest(player);
    }

    void jump(Player player) {
        this.jetpack.press(player, worn(player));
    }

    void swim(Player player) {
        this.swimming.start(player);
    }

    boolean stopsDarkness(Player player) {
        return NightVision.stopsDarkness(worn(player));
    }

    /** What is left of the damage of a laser: 1 for everybody without armor against it. From any thread. */
    public double laserShare(LivingEntity target) {
        Worn worn = this.wearers.getOrDefault(target.getUniqueId(), Worn.NOTHING);
        return SuitRules.laserShare(worn.value(Improvement.LASER_PROTECTION));
    }

    /** Shows the ores around the player. */
    public void scan(Player player) {
        this.scanner.scan(player, worn(player));
    }
    // endregion

    /** The server stops: nothing of the effects is saved with the players. */
    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (Bukkit.isOwnedByCurrentRegion(player)) left(player);
        }
    }
}
