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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * Swimming faster on Bedrock. Java players have an {@linkplain AttributeModules attribute} for it, which Geyser does not pass on:
 * so who swims on Bedrock is pushed to where they look.
 *
 * <p>On the player's thread.
 */
final class Swimming {

    /** Blocks per tick without the module. */
    private static final double USUAL = 0.2;

    /** The same for each level. */
    private static final List<Double> SPEEDS = List.of(0.28, 0.34, 0.4);

    private static final int STEP_TICKS = 3;

    private final TaskScheduler scheduler;
    private final Predicate<Player> isBedrock;
    private final Function<Player, Worn> worn;
    private final Map<UUID, TaskHandle> swimmers = new ConcurrentHashMap<>();

    /**
     * @param isBedrock who plays on Bedrock
     * @param worn what somebody wears right now
     */
    Swimming(TaskScheduler scheduler, Predicate<Player> isBedrock, Function<Player, Worn> worn) {
        this.scheduler = scheduler;
        this.isBedrock = isBedrock;
        this.worn = worn;
    }

    /** They begin to swim. */
    void start(Player player) {
        if (!this.isBedrock.test(player) || speed(player) == 0) return;
        this.swimmers.computeIfAbsent(
                player.getUniqueId(),
                id -> this.scheduler.runOnTimer(player, task -> push(player), null, 1L, STEP_TICKS));
    }

    void stop(Player player) {
        TaskHandle task = this.swimmers.remove(player.getUniqueId());
        if (task != null) task.cancel();
    }

    private void push(Player player) {
        double speed = speed(player);
        boolean isSwimming = player.isSwimming() && player.isInWater() && !player.isInsideVehicle();
        if (speed == 0 || !isSwimming || player.isDead()) {
            stop(player);
            return;
        }
        player.setVelocity(player.getLocation().getDirection().multiply(speed));
    }

    /** 0 without the module. In weak armor it is between swimming and the full speed. */
    private double speed(Player player) {
        Worn suit = this.worn.apply(player);
        int level = suit.level(SuitModule.SWIMMING);
        return level == 0 ? 0 : USUAL + suit.scaled(SuitModule.SWIMMING, SPEEDS.get(level - 1) - USUAL);
    }
}
