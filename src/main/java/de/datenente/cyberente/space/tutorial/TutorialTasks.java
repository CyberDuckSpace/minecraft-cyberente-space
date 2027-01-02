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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.mining.MiningLaser;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.tools.HandTool;
import de.datenente.cyberente.space.tutorial.BlockTask.Work;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** Gives players their {@link TutorialTask}s. */
final class TutorialTasks {

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final SuitItems suits;
    private final LentCars cars;
    private final DuckTask.Hider ducks;
    private final Supplier<ItemStack> drill;
    private final Supplier<ItemStack> weapon;
    private final Set<Integer> takenLots = ConcurrentHashMap.newKeySet();

    TutorialTasks(
            Plugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            SuitItems suits,
            LentCars cars,
            DuckTask.Hider ducks) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.suits = suits;
        this.cars = cars;
        this.ducks = ducks;
        this.drill = () -> lookOf(new MiningLaser(messages), MiningLaser.ID);
        this.weapon = () -> lookOf(new LaserGun(messages), LaserGun.ID);
    }

    /** Without what makes it work: nobody can shoot or mine with it. */
    private static ItemStack lookOf(HandTool tool, String id) {
        ItemStack item = tool.create();
        item.editPersistentDataContainer(data -> data.remove(SpaceKeys.of(id)));
        return item;
    }

    /** Empty if he cannot do it at the moment. On his thread. */
    Optional<TutorialTask> begin(TutorialStop.TaskKind kind, Player player, World lobby) {
        return switch (kind) {
            case MENU -> Optional.of(new MenuTask());
            case SUIT -> SuitTask.begin(player, this.suits);
            case RIDE -> RideTask.begin(player, lobby, this.scheduler, this.cars, this.takenLots);
            case CRYSTAL -> block(player, lobby, Work.MINE, this.drill);
            case TARGETS -> block(player, lobby, Work.SHOOT, this.weapon);
            case DUCK -> Optional.of(DuckTask.begin(player, lobby, this.scheduler, this.ducks));
            case PLANTS -> block(player, lobby, Work.COLLECT, null);
        };
    }

    private Optional<TutorialTask> block(Player player, World lobby, Work work, @Nullable Supplier<ItemStack> tool) {
        return BlockTask.begin(this.plugin, this.scheduler, player, lobby, work, tool);
    }
}
