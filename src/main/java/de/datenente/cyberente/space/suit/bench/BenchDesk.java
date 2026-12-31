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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Result;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent.Reason;
import org.bukkit.inventory.ItemStack;

/**
 * Opens the {@link BenchWindow}, does what is clicked and looks after the part on the {@link BenchTray}: when the window
 * closes it goes back, and falls to the ground if there is no room. Whoever dies loses it with the rest. When the player
 * leaves or the server stops it waits for him. All on the player's thread.
 */
final class BenchDesk {

    /**
     * What the desk needs.
     *
     * @param vanishes whether an item is gone with the death of its owner
     */
    record Services(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            SlotPictures pictures,
            MenuArea area,
            Predicate<Player> bedrock,
            Predicate<ItemStack> vanishes) {}

    private static final int REPAINT_TICKS = 20;

    private final Services services;
    private final BenchTray tray;
    private final SuitWorkshop workshop;
    private final BenchSteps steps;
    private final BenchRepairs repairs;
    private final BenchPainter painter;
    private final BenchAccess access;
    private final BooleanSupplier hasWindow;

    private final Map<UUID, BenchWindow> open = new ConcurrentHashMap<>();

    /** What those lose from the bench whose death is being decided. */
    private final Map<UUID, List<ItemStack>> dying = new ConcurrentHashMap<>();

    /** @param hasWindow whether there is this window at all */
    BenchDesk(
            Services services,
            BenchTray tray,
            SuitWorkshop workshop,
            BenchSteps steps,
            BenchRepairs repairs,
            BenchPainter painter,
            BenchAccess access,
            BooleanSupplier hasWindow) {
        this.services = services;
        this.tray = tray;
        this.workshop = workshop;
        this.steps = steps;
        this.repairs = repairs;
        this.painter = painter;
        this.access = access;
        this.hasWindow = hasWindow;
    }

    // region Opening
    /** Only for who chose chests for his menus, whatever his game mode; the others and Bedrock get lists. */
    boolean isFor(Player player) {
        return this.hasWindow.getAsBoolean()
                && canMoveItems(player)
                && !this.services.bedrock().test(player)
                && this.services.area().styleOf(player) == MenuStyle.CHEST;
    }

    /** Spectators cannot click on items. */
    private static boolean canMoveItems(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR;
    }

    void open(Player player, Location bench) {
        if (!this.access.allows(player, bench)) return;
        BenchWindow window = new BenchWindow(
                bench, this.tray.group(player), this.services.messages().text("suit.bench.title"));
        // Closes the one before, whose part goes back
        this.services.pictures().open(player, window.getInventory(), this.painter.pictures(player));
        // Another plugin does not want it
        if (!window.isShownTo(player)) return;
        // Of a crash, before the welcome
        this.tray.keep(player);
        this.open.put(player.getUniqueId(), window);
        this.painter.paint(player, window);
        this.services.scheduler().runOnTimer(player, task -> watch(player, window, task), null, 1, 1);
    }

    private void watch(Player player, BenchWindow window, TaskHandle task) {
        if (!isOpen(player, window)) {
            task.cancel();
        } else if (!window.isShownTo(player)) {
            closed(player, window, Reason.UNKNOWN);
        } else if (!canStay(player, window)) {
            player.closeInventory();
        } else if (player.getTicksLived() % REPAINT_TICKS == 0) {
            // Armor can break or be put on by a dispenser
            this.painter.paint(player, window);
        }
    }

    private boolean isOpen(Player player, BenchWindow window) {
        return this.open.get(player.getUniqueId()) == window;
    }

    private boolean canStay(Player player, BenchWindow window) {
        return this.hasWindow.getAsBoolean()
                && canMoveItems(player)
                && this.access.problem(player, window.bench()).isEmpty()
                && this.tray.group(player).equals(window.group());
    }

    /** The switch was used. */
    void closeAll() {
        for (UUID uuid : this.open.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) this.services.scheduler().runOn(player, player::closeInventory, null);
        }
    }
    // endregion

    // region Clicks
    /** After the click event: only then items may be moved. */
    private void later(Player player, BenchWindow window, Runnable step) {
        this.services
                .scheduler()
                .runOn(
                        player,
                        () -> {
                            if (!isOpen(player, window) || !canStay(player, window)) return;
                            step.run();
                            if (isOpen(player, window)) this.painter.paint(player, window);
                        },
                        null);
    }

    /** @param isBack whether the right button was used */
    void clicked(Player player, BenchWindow window, int slot, boolean isBack) {
        BenchClick click = window.click(slot);
        later(player, window, () -> {
            if (!player.getItemOnCursor().isEmpty()) putIn(player, window, SuitWorkshop.CURSOR);
            else if (click != null) step(player, window, click, isBack);
        });
    }

    /** A click with shift on something in the inventory. */
    void moved(Player player, BenchWindow window, int slot) {
        later(player, window, () -> putIn(player, window, slot));
    }

    private void step(Player player, BenchWindow window, BenchClick click, boolean isBack) {
        switch (click) {
            case BenchClick.Select select -> window.select(select.part());
            case BenchClick.PickUp ignored -> {
                Result result = this.workshop.pickUp(player);
                if (result == Result.INVENTORY_FULL) this.services.messages().send(player, "suit.bench.full");
            }
            case BenchClick.Remove remove -> tell(player, this.steps.remove(player, remove.part(), remove.module()));
            case BenchClick.Buy buy -> {
                if (window.canBuy()) this.steps.buy(player, buy.part(), buy.kind(), bought(player, window));
            }
            case BenchClick.Improve improve -> {
                if (!window.canBuy()) return;
                this.steps.improve(player, improve.part(), improve.upgrade(), improve.level(), bought(player, window));
            }
            case BenchClick.Repair repair -> {
                if (!window.canBuy()) return;
                this.repairs.repair(player, repair.part(), repair.way(), bought(player, window));
            }
            case BenchClick.Paint paint -> paint(player, paint.part(), isBack);
        }
    }

    private void paint(Player player, Part part, boolean isBack) {
        this.workshop
                .item(player, part)
                .map(SuitItems::colorOf)
                .map(color -> BenchColors.beside(color, isBack ? -1 : 1))
                .ifPresent(color -> this.workshop.paint(player, part, color.orElse(null)));
    }

    private BenchSteps.Done bought(Player player, BenchWindow window) {
        return (text, isTold) -> {
            if (!isTold) tell(player, text);
            window.bought();
            if (isOpen(player, window)) this.painter.paint(player, window);
        };
    }

    /** A part comes onto the bench, a module into the part that is selected. */
    private void putIn(Player player, BenchWindow window, int from) {
        ItemStack item = this.workshop.get(player, from);
        Kind kind = ModuleItems.kindOf(item).orElse(null);
        Part selected = window.selected();
        if (kind != null && selected != null) {
            tell(player, this.steps.install(player, selected, kind, from));
        } else if (this.workshop.putDown(player, from) == Result.DONE) {
            this.workshop.part(player, SuitWorkshop.TRAY).ifPresent(window::select);
        }
    }

    private static void tell(Player player, Component text) {
        player.sendMessage(text);
    }
    // endregion

    // region Closing
    /** The window closes, for whatever reason. */
    void closed(Player player, BenchWindow window, Reason reason) {
        if (!this.open.remove(player.getUniqueId(), window)) return;
        // While changing the world, isDead() is true for the living as well
        boolean isHere = reason != Reason.DISCONNECT && player.getHealth() > 0;
        // Items must not get into the inventory of other worlds
        if (isHere && this.tray.group(player).equals(window.group())) giveBack(player, this.tray.take(player));
        else this.tray.keep(player);
    }

    private static void giveBack(Player player, List<ItemStack> items) {
        for (ItemStack rest : WaitingItems.addTo(player, items)) {
            player.getWorld().dropItem(player.getLocation(), rest);
        }
    }

    /**
     * The player dies at the bench: the part on it is lost like his inventory, or stays like it.
     *
     * @param drops of the death, before others look at them
     */
    void died(Player player, boolean keepsInventory, List<ItemStack> drops) {
        if (this.open.remove(player.getUniqueId()) == null) return;
        List<ItemStack> items = this.tray.take(player);
        List<ItemStack> lost = keepsInventory ? WaitingItems.addTo(player, items) : items;
        this.dying.put(player.getUniqueId(), lost);
        lost.stream().filter(item -> !this.services.vanishes().test(item)).forEach(drops::add);
    }

    /** All others have seen the death. Somebody may have saved the player: then his part comes back. */
    void survived(Player player, boolean isAlive) {
        List<ItemStack> items = this.dying.remove(player.getUniqueId());
        if (items != null && isAlive) giveBack(player, items);
    }

    /** After a join or a respawn: what still lies on the bench comes back. */
    void welcome(Player player) {
        if (!this.open.containsKey(player.getUniqueId())) this.tray.keep(player);
    }

    /** The server stops: no events and tasks come any more. */
    void shutdown() {
        this.open.forEach((uuid, window) -> {
            Player player = Bukkit.getPlayer(uuid);
            // Else the part is saved on the player and waits for the next join
            if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) return;
            try {
                closed(player, window, Reason.DISCONNECT);
                player.closeInventory();
            } catch (RuntimeException ex) {
                this.services.logger().log(Level.WARNING, "The part of " + uuid + " waits for the next join", ex);
            }
        });
    }
    // endregion
}
