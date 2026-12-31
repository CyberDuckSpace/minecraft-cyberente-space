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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.waiting.GroupItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Items for a mission are either counted or with the player, also after a crash. They leave the inventory in the same save
 * that puts them aside in the player file as a {@link HandIn}. Its id is written in the transaction that counts them. So as
 * long as something is put aside the database knows the answer: counted, then it goes, or not, then it comes back.
 */
final class HandIns {

    /** While the database cannot be reached it is asked again after this long. */
    private static final long RETRY_TICKS = 10 * 20L;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final MissionSteps steps;
    private final Messages messages;
    private final MissionDatabase database;
    private final WaitingRoom room;

    HandIns(
            Logger logger,
            TaskScheduler scheduler,
            MissionSteps steps,
            Messages messages,
            MissionDatabase database,
            WaitingRoom room) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.steps = steps;
        this.messages = messages;
        this.database = database;
        this.room = room;
    }

    /**
     * Puts aside what has just left the inventory, before the database hears of it. On the player's thread.
     *
     * @return the id for the database
     */
    String hold(Player player, List<ItemStack> items) {
        String id = UUID.randomUUID().toString();
        new HandIn(id, new GroupItems(this.room.of(player).group(), List.copyOf(items)))
                .add(player.getPersistentDataContainer());
        // Before it is counted: otherwise a crash would bring the items back from an older file
        WaitingItems.save(player);
        return id;
    }

    /**
     * The database has counted it. That needs no save: a file from before is settled at the next join. On the player's
     * thread.
     */
    void counted(Player player, String id) {
        HandIn.remove(player.getPersistentDataContainer(), id);
    }

    /** It is certain that it does not count. On the player's thread. */
    void giveBack(Player player, String id) {
        HandIn.remove(player.getPersistentDataContainer(), id).ifPresent(handIn -> {
            WaitingItems waiting = this.room.of(player);
            waiting.keep(handIn.items().group(), handIn.items().items());
            waiting.handBack();
        });
    }

    /**
     * Something went wrong, and nobody knows whether it was counted: asks the database, until it answers. On the player's
     * thread.
     */
    void settle(Player player) {
        UUID uuid = player.getUniqueId();
        Set<String> held = held(player);
        if (held.isEmpty()) return;
        // Behind the step of a player who has left and come back: it can still count
        this.steps
                .inTurn(uuid, () -> this.database.countedHandIns(uuid, held))
                .whenComplete((counted, error) -> answered(player, held, counted, error));
    }

    /**
     * When the player joins. What the file has put aside is all that can still be asked for, so the database forgets the
     * rest. Later the file can be older than what is known here.
     */
    void arrive(Player player) {
        UUID uuid = player.getUniqueId();
        Set<String> held = held(player);
        if (!this.steps.begin(uuid)) {
            settle(player);
            return;
        }
        this.database.forgetHandIns(uuid, held).whenComplete((counted, error) -> {
            this.steps.end(uuid);
            answered(player, held, counted, error);
        });
    }

    private void answered(Player player, Set<String> held, @Nullable Set<String> counted, @Nullable Throwable error) {
        if (held.isEmpty()) return;
        this.steps.run(player, () -> {}, () -> {
            if (counted != null) finish(player, held, counted);
            else askAgain(player, error);
        });
    }

    private static Set<String> held(Player player) {
        return HandIn.all(player.getPersistentDataContainer()).stream()
                .map(HandIn::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    private void finish(Player player, Set<String> held, Set<String> counted) {
        for (String id : held) {
            if (counted.contains(id)) counted(player, id);
            else giveBack(player, id);
        }
    }

    private void askAgain(Player player, @Nullable Throwable error) {
        this.logger.warning("Items " + player.getUniqueId()
                + " has handed in wait until the database says whether they count: " + error);
        this.messages.send(player, "mission.hand-in.waiting");
        this.scheduler.runOnLater(player, () -> settle(player), () -> {}, RETRY_TICKS);
    }
}
