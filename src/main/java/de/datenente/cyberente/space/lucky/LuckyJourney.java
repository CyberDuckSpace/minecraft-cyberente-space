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
import de.datenente.cyberente.space.modes.PlayMode;
import de.datenente.cyberente.travel.TravelFade;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The way into the minigame and back. */
final class LuckyJourney {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TravelFade fade;
    private final BooleanSupplier enabled;
    private final LuckyGroup group;
    private final Supplier<Location> home;

    /** @param home where players go who leave, asked on the global region */
    LuckyJourney(
            TaskScheduler scheduler,
            Messages messages,
            TravelFade fade,
            BooleanSupplier enabled,
            LuckyGroup group,
            Supplier<Location> home) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.fade = fade;
        this.enabled = enabled;
        this.group = group;
        this.home = home;
    }

    /** The first world with islands and inventories of its own, if they are switched on. From any thread. */
    Optional<World> world() {
        if (!this.enabled.getAsBoolean()) return Optional.empty();
        return Bukkit.getWorlds().stream()
                .filter(world -> PlayMode.of(world) == PlayMode.LUCKY)
                .filter(world -> this.group.isSeparate(world.getName()))
                .findFirst();
    }

    /** On the player's thread. */
    void enter(Player player) {
        if (PlayMode.of(player) == PlayMode.LUCKY) {
            this.messages.send(player, "lucky.already-here");
            return;
        }
        travel(player, () -> world().map(StartIsland::arrival).orElse(null));
    }

    /** On the player's thread. */
    void leave(Player player) {
        if (PlayMode.of(player) == PlayMode.LUCKY) travel(player, this.home);
        else this.messages.send(player, "lucky.not-there");
    }

    private void travel(Player player, Supplier<@Nullable Location> place) {
        this.scheduler.runGlobal(() -> {
            Location target = place.get();
            if (target == null) this.messages.send(player, "lucky.no-world");
            else this.scheduler.runOn(player, () -> depart(player, target), null);
        });
    }

    private void depart(Player player, Location target) {
        this.fade.depart(player, target, () -> {
            // What it drops belongs to this world
            player.closeInventory();
            // Folia moves nobody who rides something
            player.leaveVehicle();
            return player.teleportAsync(target);
        });
    }
}
