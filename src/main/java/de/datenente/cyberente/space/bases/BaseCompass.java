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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CompassMeta;
import org.jspecify.annotations.Nullable;

/**
 * The compass that leads a player to a base. There is one for each player, only in the own inventory, and it is gone as soon as
 * it is not needed: at the base, in another world, after leaving or dying, or when it is thrown away. It is {@link Gear}, so it
 * cannot be used for anything else.
 */
final class BaseCompass implements Listener {

    /** Blocks to the middle of the base. */
    static final double ARRIVAL_DISTANCE = 30;

    private static final long PERIOD_TICKS = 10L;

    /** Other inventories of the player are there by then. */
    private static final long CLEAN_DELAY_TICKS = 20L;

    private static final String RUN = Gear.outsideRun("base_compass");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;

    private final Map<UUID, Trip> trips = new ConcurrentHashMap<>();
    private final AtomicLong count = new AtomicLong();

    /** @param run the mark of the compass, never the same twice */
    private record Trip(
            String run, OfficialBase base, @Nullable TaskHandle task) {}

    /** @param enabled whether there are compasses at the moment */
    BaseCompass(TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
    }

    // region Trip
    /** Replaces the one the player has. On the player's thread, for a base in the same world. */
    void give(Player player, OfficialBase base) {
        end(player);
        if (distance(player, base) <= ARRIVAL_DISTANCE) {
            this.messages.send(player, "base.compass.arrived", base.name());
            return;
        }
        PlayerInventory inventory = player.getInventory();
        int slot = freeSlot(inventory);
        if (slot < 0) {
            this.messages.send(player, "base.compass.no-room");
            return;
        }
        String run = RUN + "/" + player.getUniqueId() + "/" + System.currentTimeMillis() + "/"
                + this.count.incrementAndGet();
        inventory.setItem(slot, create(run, base));
        TaskHandle task = this.scheduler.runOnTimer(
                player,
                handle -> tick(handle, player, run),
                () -> this.trips.remove(player.getUniqueId()),
                PERIOD_TICKS,
                PERIOD_TICKS);
        this.trips.put(player.getUniqueId(), new Trip(run, base, task));
        this.messages.send(player, "base.compass.given", base.name(), distance(player, base));
    }

    /** In the hand if that is empty, otherwise the hotbar first. */
    private static int freeSlot(PlayerInventory inventory) {
        ItemStack held = inventory.getItemInMainHand();
        return held.isEmpty() ? inventory.getHeldItemSlot() : inventory.firstEmpty();
    }

    private ItemStack create(String run, OfficialBase base) {
        ItemStack compass = Gear.create(
                Material.COMPASS,
                run,
                this.messages.text("base.compass.name", base.name()),
                this.messages.lines("base.compass.lore"),
                null);
        compass.editMeta(CompassMeta.class, meta -> {
            meta.setLodestone(base.place());
            // There is no lodestone
            meta.setLodestoneTracked(false);
        });
        return compass;
    }

    private void tick(TaskHandle task, Player player, String run) {
        Trip trip = this.trips.get(player.getUniqueId());
        if (trip == null || !trip.run().equals(run)) {
            task.cancel();
            return;
        }
        OfficialBase base = trip.base();
        if (!player.getWorld().equals(base.place().getWorld())) {
            leave(player);
        } else if (!this.enabled.getAsBoolean() || compasses(player, run) != 1) {
            end(player);
        } else if (distance(player, base) <= ARRIVAL_DISTANCE) {
            end(player);
            this.messages.send(player, "base.compass.arrived", base.name());
        } else if (isHeld(player, run) && !player.isInsideVehicle()) {
            // The driver sees the speed there
            player.sendActionBar(this.messages.text("base.compass.distance", base.name(), distance(player, base)));
        }
    }

    /** Without the height, in whole blocks. */
    private static int distance(Player player, OfficialBase base) {
        Location place = player.getLocation();
        return (int) Math.round(Math.hypot(
                place.getX() - base.place().getX(), place.getZ() - base.place().getZ()));
    }

    private static boolean isHeld(Player player, String run) {
        PlayerInventory inventory = player.getInventory();
        return isOf(inventory.getItemInMainHand(), run) || isOf(inventory.getItemInOffHand(), run);
    }

    /** Creative players can make more of them. */
    private static int compasses(Player player, String run) {
        return Stream.concat(Arrays.stream(player.getInventory().getContents()), Stream.of(player.getItemOnCursor()))
                .filter(item -> isOf(item, run))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    private static boolean isOf(@Nullable ItemStack item, String run) {
        return Gear.run(item).filter(run::equals).isPresent();
    }

    private static boolean isCompass(@Nullable ItemStack item) {
        return Gear.run(item).filter(BaseCompass::isCompass).isPresent();
    }

    private static boolean isCompass(String run) {
        return run.startsWith(RUN);
    }

    /** Takes it away. @return whether the player had one */
    private boolean end(Player player) {
        Trip trip = this.trips.remove(player.getUniqueId());
        if (trip != null && trip.task() != null) trip.task().cancel();
        GearSweep.sweep(player, BaseCompass::isCompass);
        return trip != null;
    }

    private void leave(Player player) {
        if (end(player)) this.messages.send(player, "base.compass.other-world");
    }
    // endregion

    // region Never kept
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        end(event.getPlayer());
    }

    /** After a crash, or in an inventory that belongs to other worlds. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        cleanLater(event.getPlayer());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        leave(event.getPlayer());
        cleanLater(event.getPlayer());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) cleanLater(player);
    }

    private void cleanLater(Player player) {
        this.scheduler.runOnLater(
                player,
                () -> {
                    Trip trip = this.trips.get(player.getUniqueId());
                    GearSweep.sweep(player, run -> isCompass(run) && (trip == null || !run.equals(trip.run())));
                },
                null,
                CLEAN_DELAY_TICKS);
    }

    /** Before the death skull of CyberEnte takes the drops. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        end(event.getPlayer());
        GearSweep.sweep(event.getDrops(), BaseCompass::isCompass);
    }

    /** It vanishes, see {@link de.datenente.cyberente.space.missions.gear.GearListener}. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!isCompass(event.getItemDrop().getItemStack())) return;
        event.getItemDrop().remove();
        end(event.getPlayer());
        this.messages.send(event.getPlayer(), "base.compass.dropped");
    }

    /** It can only be moved around in the own inventory. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        boolean isMoved = touched(event).anyMatch(BaseCompass::isCompass);
        if (isMoved && !staysInOwnInventory(event)) event.setCancelled(true);
    }

    private static Stream<ItemStack> touched(InventoryClickEvent event) {
        PlayerInventory inventory = event.getWhoClicked().getInventory();
        ItemStack swapped = switch (event.getClick()) {
            case NUMBER_KEY -> inventory.getItem(event.getHotbarButton());
            case SWAP_OFFHAND -> inventory.getItemInOffHand();
            default -> null;
        };
        return Stream.of(event.getCurrentItem(), event.getCursor(), swapped).filter(Objects::nonNull);
    }

    private static boolean staysInOwnInventory(InventoryClickEvent event) {
        InventoryView view = event.getView();
        boolean isCraftingGrid = event.getClickedInventory() == view.getTopInventory();
        // A bundle would take it in
        return hasNoContainer(view)
                && !isCraftingGrid
                && touched(event).noneMatch(item -> Tag.ITEMS_BUNDLES.isTagged(item.getType()));
    }

    private static boolean hasNoContainer(InventoryView view) {
        return view.getTopInventory().getType() == InventoryType.CRAFTING;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!isCompass(event.getOldCursor())) return;
        int above = event.getView().getTopInventory().getSize();
        if (!hasNoContainer(event.getView()) || event.getRawSlots().stream().anyMatch(slot -> slot < above)) {
            event.setCancelled(true);
        }
    }
    // endregion
}
