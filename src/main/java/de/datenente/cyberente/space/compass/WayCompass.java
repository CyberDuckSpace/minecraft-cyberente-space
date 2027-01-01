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
package de.datenente.cyberente.space.compass;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/**
 * The one {@link Destination} of each player, a base or the place of a mission: the last one they chose. On foot a compass in the
 * own inventory leads there, on board of a vehicle the needle there ({@link Needle}), and one goes on where the other ends. In
 * another world the destination waits. Without one the needle shows the main base, and so does any ordinary compass.
 *
 * <p>It is over when they are there, when nobody wants them to go there any more, after leaving or dying, and when the compass is
 * thrown away. The compass is {@link Gear}, so it cannot be used for anything else. Everything runs on the thread of the player.
 */
public final class WayCompass implements Listener {

    /** Brings players to other worlds. */
    @FunctionalInterface
    public interface Carrier {

        /** @return false if it cannot bring this player there */
        boolean offer(Player player, Destination destination);
    }

    private static final int PERIOD_TICKS = 10;

    /** Other inventories of the player are there by then. */
    private static final int SETTLE_TICKS = 20;

    /** From when only bases had one: those that are left over still have to go. */
    private static final String RUN = Gear.outsideRun("base_compass");

    private final TaskScheduler scheduler;
    private final Messages messages;

    private final Map<UUID, Trip> trips = new ConcurrentHashMap<>();
    private final AtomicLong count = new AtomicLong();

    /** Who has a needle on board. */
    private final Set<UUID> aboard = ConcurrentHashMap.newKeySet();

    private final List<Carrier> carriers = new CopyOnWriteArrayList<>();

    /** The main base of a world. */
    private volatile Function<World, Optional<Location>> home = world -> Optional.empty();

    /** The way of one player. Only on their thread. */
    private static final class Trip {

        /** The mark of the compass, never the same twice. */
        private final String run;

        private final Destination destination;

        /** The compass has to be in the inventory. */
        private boolean isCarried;

        /** How long it could be there again. */
        private int waited;

        private boolean isRoomMissing;

        private Trip(String run, Destination destination) {
            this.run = run;
            this.destination = destination;
        }
    }

    public WayCompass(TaskScheduler scheduler, Messages messages) {
        this.scheduler = scheduler;
        this.messages = messages;
    }

    /** Asked when somebody chooses a destination in another world. */
    public void add(Carrier carrier) {
        this.carriers.add(carrier);
    }

    /** @param home the main base of a world, from any thread */
    public void setHome(Function<World, Optional<Location>> home) {
        this.home = home;
    }

    // region Destination
    /**
     * From now on this is where the player goes.
     *
     * @return false if it is in another world and the player has to find the way there
     */
    public boolean give(Player player, Destination destination) {
        end(player);
        boolean isHere = isHere(player, destination);
        if (isHere && distance(player, destination) <= destination.arrival()) {
            this.messages.send(player, "compass.arrived", destination.name());
            return true;
        }
        UUID id = player.getUniqueId();
        String run = RUN + "/" + id + "/" + System.currentTimeMillis() + "/" + this.count.incrementAndGet();
        Trip trip = new Trip(run, destination);
        this.trips.put(id, trip);
        this.scheduler.runOnTimer(
                player,
                task -> {
                    if (this.trips.get(id) == trip) tick(player, trip);
                    else task.cancel();
                },
                () -> this.trips.remove(id, trip),
                PERIOD_TICKS,
                PERIOD_TICKS);
        if (!isHere) return this.carriers.stream().anyMatch(carrier -> carrier.offer(player, destination));
        if (this.aboard.contains(id)) {
            this.messages.send(player, "compass.aboard", destination.name(), way(player, destination));
        } else if (put(player, trip)) {
            this.messages.send(player, "compass.given", destination.name(), distance(player, destination));
        }
        return true;
    }

    /** Where the player goes, maybe in another world. */
    public Optional<Destination> destination(Player player) {
        return Optional.ofNullable(this.trips.get(player.getUniqueId())).map(trip -> trip.destination);
    }

    /** The same, but only if a needle can point there. */
    public Optional<Destination> destinationHere(Player player) {
        return destination(player).filter(destination -> isHere(player, destination));
    }

    /** Where the needle on board points, empty if there is nothing to show in this world. */
    public Optional<Location> needle(Player player) {
        return Optional.ofNullable(Needle.target(
                player.getWorld(),
                destination(player).orElse(null),
                home(player).orElse(null)));
    }

    /** The main base of the world the player is in. */
    public Optional<Location> home(Player player) {
        return this.home.apply(player.getWorld());
    }

    /** The player does not want to go there any more. */
    public void forget(Player player) {
        end(player);
    }

    /** How far and in which direction, for a destination in the same world. */
    public Component way(Player player, Destination destination) {
        return way(player, destination.place());
    }

    /** The same for a place in the same world. */
    public Component way(Player player, Location to) {
        Location from = player.getLocation();
        Direction direction = Direction.of(to.getX() - from.getX(), to.getZ() - from.getZ());
        return this.messages.text("compass.way", distance(player, to), this.messages.text(direction.nameKey()));
    }

    private static boolean isHere(Player player, Destination destination) {
        return player.getWorld().equals(destination.place().getWorld());
    }
    // endregion

    // region On board
    /** The player drives a vehicle with a needle now. */
    public void board(Player player) {
        this.aboard.add(player.getUniqueId());
        Trip trip = this.trips.get(player.getUniqueId());
        if (trip != null) putAway(player, trip);
    }

    /** On foot again. The compass comes a little later: whoever flies to another world gets in again there. */
    public void leaveBoard(Player player) {
        this.aboard.remove(player.getUniqueId());
    }
    // endregion

    // region Compass
    /** In the hand if that is empty, otherwise the hotbar first. */
    private static int freeSlot(PlayerInventory inventory) {
        ItemStack held = inventory.getItemInMainHand();
        return held.isEmpty() ? inventory.getHeldItemSlot() : inventory.firstEmpty();
    }

    /** @return false if there is no room, the player knows then */
    private boolean put(Player player, Trip trip) {
        // One can be left from the last time in this world
        GearSweep.sweep(player, WayCompass::isCompass);
        PlayerInventory inventory = player.getInventory();
        int slot = freeSlot(inventory);
        if (slot < 0) {
            if (!trip.isRoomMissing) this.messages.send(player, "compass.waits");
            trip.isRoomMissing = true;
            return false;
        }
        inventory.setItem(slot, create(trip.run, trip.destination));
        trip.isCarried = true;
        trip.isRoomMissing = false;
        return true;
    }

    private void putAway(Player player, Trip trip) {
        if (compasses(player, trip.run) > 0) GearSweep.sweep(player, WayCompass::isCompass);
        trip.isCarried = false;
        trip.waited = 0;
    }

    private ItemStack create(String run, Destination destination) {
        ItemStack compass = Gear.create(
                Material.COMPASS,
                run,
                this.messages.text("compass.name", destination.name()),
                this.messages.lines("compass.lore"),
                null);
        Needle.point(compass, destination.place());
        return compass;
    }

    private void tick(Player player, Trip trip) {
        Destination destination = trip.destination;
        boolean isHere = isHere(player, destination);
        if (isHere && !destination.isWanted().getAsBoolean()) {
            end(player);
            this.messages.send(player, "compass.over");
        } else if (isHere && distance(player, destination) <= destination.arrival()) {
            end(player);
            this.messages.send(player, "compass.arrived", destination.name());
        } else if (!isHere || this.aboard.contains(player.getUniqueId())) {
            putAway(player, trip);
        } else if (!trip.isCarried) {
            trip.waited += PERIOD_TICKS;
            if (trip.waited >= SETTLE_TICKS) put(player, trip);
        } else if (compasses(player, trip.run) != 1) {
            end(player);
        } else if (isHeld(player, trip.run) && !player.isInsideVehicle()) {
            // The driver sees the speed there
            player.sendActionBar(
                    this.messages.text("compass.distance", destination.name(), distance(player, destination)));
        }
    }

    /** Without the height, in whole blocks. */
    private static int distance(Player player, Destination destination) {
        return distance(player, destination.place());
    }

    private static int distance(Player player, Location to) {
        Location place = player.getLocation();
        return (int) Math.round(Math.hypot(place.getX() - to.getX(), place.getZ() - to.getZ()));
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
        return Gear.run(item).filter(WayCompass::isCompass).isPresent();
    }

    private static boolean isCompass(String run) {
        return run.startsWith(RUN);
    }

    /** There is no destination any more, and no compass. The task sees it. */
    private void end(Player player) {
        this.trips.remove(player.getUniqueId());
        GearSweep.sweep(player, WayCompass::isCompass);
    }
    // endregion

    // region Never kept
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        end(event.getPlayer());
        this.aboard.remove(event.getPlayer().getUniqueId());
    }

    /** After a crash, or in an inventory that belongs to other worlds. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        cleanLater(event.getPlayer());
        showHomeLater(event.getPlayer());
    }

    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        cleanLater(event.getPlayer());
        showHomeLater(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        showHomeLater(event.getPlayer());
    }

    /** For an ordinary compass. The game tells the client the spawn of each world it comes to, this goes after that. */
    private void showHomeLater(Player player) {
        this.scheduler.runOnLater(player, () -> home(player).ifPresent(player::setCompassTarget), null, SETTLE_TICKS);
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
                    GearSweep.sweep(player, run -> isCompass(run) && (trip == null || !run.equals(trip.run)));
                },
                null,
                SETTLE_TICKS);
    }

    /** Before the death skull of CyberEnte takes the drops. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        end(event.getPlayer());
        GearSweep.sweep(event.getDrops(), WayCompass::isCompass);
    }

    /** It vanishes, see {@link de.datenente.cyberente.space.missions.gear.GearListener}. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!isCompass(event.getItemDrop().getItemStack())) return;
        event.getItemDrop().remove();
        Player player = event.getPlayer();
        Trip trip = this.trips.get(player.getUniqueId());
        end(player);
        if (trip != null) {
            this.messages.send(player, "compass.dropped", trip.destination.command());
        }
    }

    /** It can only be moved around in the own inventory. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        boolean isMoved = touched(event).anyMatch(WayCompass::isCompass);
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
