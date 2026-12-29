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
package de.datenente.cyberente.space.missions.gear;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionBoard;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Hands out {@link Gear} and takes it away when its run is over. A run is over when the player has no accepted mission it
 * belongs to: handed in, given up, or never theirs because somebody else has the item. While nobody knows, because missions
 * are off or the database has not answered yet, everything stays.
 */
public final class GearKeeper {

    private static final long NEXT_TICK = 1L;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionBoard board;
    private final ToolShop shop;

    public GearKeeper(TaskScheduler scheduler, Messages messages, MissionBoard board, ToolShop shop) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.board = board;
        this.shop = shop;
    }

    // region Handing out
    /** Gives what the mission needs and the player does not have, e.g. because it was lost. On the player's thread. */
    public void supply(Player player, Assignment assignment) {
        List<ItemStack> supplies = new ArrayList<>(assignment.mission().task().supplies(assignment));
        for (Tool tool : assignment.mission().task().tools(assignment)) {
            if (this.shop.whereToBuy(player, tool.item()).isEmpty())
                supplies.add(tool.lent().get());
        }
        List<Component> given = new ArrayList<>();
        for (ItemStack item : supplies) {
            if (!has(player, item) && hand(player, item)) given.add(item.effectiveName());
        }
        if (given.isEmpty()) return;
        this.messages.send(
                player, "mission.gear.given", Component.join(JoinConfiguration.separator(Component.text(", ")), given));
    }

    /** What the player has to buy for the mission and where, one line each. On the player's thread. */
    public List<Component> toBuy(Player player, Assignment assignment) {
        List<Component> lines = new ArrayList<>();
        for (Tool tool : assignment.mission().task().tools(assignment)) {
            if (carries(player, tool)) continue;
            this.shop
                    .whereToBuy(player, tool.item())
                    .ifPresent(where -> lines.add(this.messages.text("mission.gear.needed", tool.name(), where)));
        }
        return lines;
    }

    private static boolean carries(Player player, Tool tool) {
        return Arrays.stream(player.getInventory().getContents())
                .anyMatch(item -> item != null && tool.isIt().test(item));
    }

    private static boolean has(Player player, ItemStack wanted) {
        return Arrays.stream(player.getInventory().getContents()).anyMatch(wanted::isSimilar);
    }

    /**
     * Gives one thing. It would vanish on the ground, so there has to be room for it. On the player's thread.
     *
     * @return false if there is none; the player is told
     */
    public boolean hand(Player player, ItemStack item) {
        if (player.getInventory().firstEmpty() < 0) {
            this.messages.send(player, "mission.gear.no-room", item.effectiveName());
            return false;
        }
        player.give(item);
        return true;
    }
    // endregion

    // region Taking away
    /** The missions of the player have changed, or it is known only now what they are. From any thread. */
    public void clean(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) this.scheduler.runOn(player, () -> clean(player), null);
    }

    private void clean(Player player) {
        UUID uuid = player.getUniqueId();
        this.board.runs(uuid).ifPresent(runs -> {
            GearSweep.sweep(player, run -> Gear.isMissionRun(run) && !runs.contains(run));
            // It can be a chest with things of others
            GearSweep.sweep(player.getOpenInventory().getTopInventory(), isOverFor(uuid, runs));
        });
    }

    private static Predicate<String> isOverFor(UUID player, Set<String> runs) {
        return run -> Gear.isOf(run, player) && !runs.contains(run);
    }

    /** Somebody opens a chest: what they put into it for a mission that is over goes. On the player's thread. */
    void open(Player player, Inventory inventory) {
        UUID uuid = player.getUniqueId();
        this.board.runs(uuid).ifPresent(runs -> GearSweep.sweep(inventory, isOverFor(uuid, runs)));
    }

    /** Afterwards the player can have things of others. What lay in a crafting grid is back in the inventory a tick later. */
    void close(Player player) {
        this.scheduler.runOnLater(player, () -> clean(player), null, NEXT_TICK);
    }

    /** The dead lose all of it, also if they keep the rest. It is handed out again where it came from. */
    void die(Player player, List<ItemStack> drops) {
        GearSweep.sweep(drops, run -> true);
        GearSweep.sweep(player, run -> true);
        GearSweep.sweep(player.getOpenInventory().getTopInventory(), run -> Gear.isOf(run, player.getUniqueId()));
    }

    /** Whether an item cannot be thrown away, because a mission needs it: the drop key is easily hit. */
    boolean keeps(Player player, ItemStack item) {
        String run = Gear.run(item).filter(Gear::isMissionRun).orElse(null);
        if (run == null) return false;
        // Of somebody else, or the mission is over
        if (!this.board
                .runs(player.getUniqueId())
                .map(runs -> runs.contains(run))
                .orElse(true)) return false;
        player.sendActionBar(this.messages.text("mission.gear.kept"));
        return true;
    }

    /** What stays of another item that is thrown away, for example of a bundle with gear in it; null if nothing. */
    @Nullable ItemStack drop(Player player, ItemStack item) {
        ItemStack rest = GearSweep.without(item, run -> true);
        boolean isOutside =
                Gear.run(item).filter(run -> !Gear.isMissionRun(run)).isPresent();
        if (rest != item && !isOutside) this.messages.send(player, "mission.gear.dropped");
        return rest;
    }
    // endregion
}
