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
package de.datenente.cyberente.space.town.cable;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.worlds.TickingPlace;
import java.util.List;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The gondola of one town. It is there while its station is loaded; if it is gone, because the chunk was unloaded or somebody removed
 * it, it comes again at a station. There is never a second one.
 */
final class Gondola {

    /** So often it looks who is there and whether all of it still is. */
    private static final int LOOK_TICKS = 20;

    private static final int CREAK_TICKS = 30;

    private final CableCars cars;
    private final TownPlace town;

    /** Where it is, or comes again. */
    private volatile CableStation station = CableStation.WEST;

    private volatile @Nullable GondolaBody body;

    /** Of the present body, on its thread. */
    private CableTrip trip = new CableTrip(this.station, GondolaModel.SEATS.size());

    private int ticks;

    Gondola(CableCars cars, TownPlace town) {
        this.cars = cars;
        this.town = town;
    }

    private TaskScheduler scheduler() {
        return this.cars.services().scheduler();
    }

    private Messages messages() {
        return this.cars.services().messages();
    }

    // region Presence
    TownPlace town() {
        return this.town;
    }

    private @Nullable GondolaBody present() {
        GondolaBody now = this.body;
        return now == null || now.isGone() ? null : now;
    }

    /** On the global region, again and again. */
    void keep() {
        if (present() != null) return;
        Location dock = place(this.station.dock());
        if (dock == null || !dock.isChunkLoaded()) return;
        scheduler().runAt(dock, () -> appear(dock));
    }

    /** The middle of its floor; null while the world is not loaded. */
    private @Nullable Location place(double x) {
        World world = Bukkit.getWorld(this.town.world());
        if (world == null) return null;
        return new Location(
                world,
                this.town.middle().x() + x,
                this.town.middle().y() + CableStation.PLATFORM + 1,
                this.town.middle().z() + CableStation.MIDDLE + 0.5);
    }

    /** On the region of the station. */
    private void appear(Location dock) {
        if (present() != null || !this.cars.isOpen(this) || !TickingPlace.isOpen(dock)) return;
        GondolaBody before = this.body;
        // Who still sits in the old one would belong to nobody and stay in the air
        if (before != null && before.hasSeats()) return;
        GondolaBody made = this.cars.build(dock);
        this.trip = new CableTrip(this.station, GondolaModel.SEATS.size());
        this.ticks = 0;
        this.body = made;
        made.live(task -> tick(made, task));
    }

    /** From any thread. Who sits in it gets out. */
    void remove() {
        GondolaBody now = present();
        if (now != null) now.remove();
    }

    /** The server stops. Paper only. */
    void removeNow() {
        GondolaBody now = present();
        if (now == null) return;
        now.riders().forEach(this.cars.exits()::leaveNow);
        now.removeNow();
    }

    /** The world has taken one of its entities away. */
    void lose(Entity part) {
        GondolaBody now = this.body;
        if (now != null && part.equals(now.carrier())) now.vanish();
    }
    // endregion

    // region Ride
    private void tick(GondolaBody now, TaskHandle task) {
        if (now.isGone()) {
            task.cancel();
            return;
        }
        this.ticks++;
        if (this.ticks % LOOK_TICKS == 0 && !look(now)) {
            task.cancel();
            now.vanish();
            return;
        }
        List<Player> riders = now.riders();
        switch (this.trip.tick(riders.size())) {
            case LEAVES -> leave(now, riders);
            case ARRIVES -> ring(now.place(), 1.4f);
            case ENDS -> riders.forEach(Player::leaveVehicle);
            case NONE -> wait(riders);
        }
        // If it is gone in the middle of the way, it comes again where it wanted to go
        this.station = this.trip.goal();
        Location place = place(this.trip.place());
        if (place == null) return;
        now.moveTo(place);
        if (this.trip.isWaiting()) now.open(place);
        else now.close();
        if (this.trip.isMoving() && this.ticks % CREAK_TICKS == 0) {
            place.getWorld().playSound(place, Sound.BLOCK_CHAIN_STEP, SoundCategory.NEUTRAL, 0.6f, 0.6f);
        }
    }

    /** @return whether all of it is still there */
    private boolean look(GondolaBody now) {
        now.watchers().stream().filter(this.cars.services().bedrock()).forEach(now::showCarts);
        return now.isComplete();
    }

    private void wait(List<Player> riders) {
        if (!this.trip.isWaiting() || riders.isEmpty() || this.ticks % 10 != 0) return;
        int seconds = this.trip.secondsLeft(riders.size());
        riders.forEach(rider -> rider.sendActionBar(messages().text("town.cable.departure", seconds)));
    }

    private void leave(GondolaBody now, List<Player> riders) {
        if (isWayFree()) {
            ring(now.place(), 1.1f);
            riders.forEach(rider -> rider.sendActionBar(messages().text("town.cable.ride")));
            return;
        }
        this.trip.stay();
        riders.forEach(rider -> {
            rider.leaveVehicle();
            messages().send(rider, "town.cable.blocked");
        });
    }

    /** Nobody is pulled through a block that somebody has put there. */
    private boolean isWayFree() {
        World world = Bukkit.getWorld(this.town.world());
        if (world == null) return false;
        return CableLine.cabinWay().allMatch(pos -> {
            int x = this.town.middle().x() + pos.x();
            int z = this.town.middle().z() + pos.z();
            return world.isChunkLoaded(x >> 4, z >> 4)
                    && Bukkit.isOwnedByCurrentRegion(world, x >> 4, z >> 4)
                    && world.getBlockAt(x, this.town.middle().y() + pos.y(), z).isPassable();
        });
    }

    private static void ring(Location place, float pitch) {
        place.getWorld().playSound(place, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.NEUTRAL, 1f, pitch);
    }
    // endregion

    // region Players
    /** Somebody clicks the gondola. On their thread, it is next to them. */
    void enter(Player player) {
        GondolaBody now = present();
        boolean isAble = !player.isInsideVehicle() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;
        if (now == null || !isAble || !this.trip.isWaiting()) return;
        int seat = now.freeSeat();
        if (seat < 0) {
            messages().send(player, "town.cable.full");
            return;
        }
        if (this.cars.seat(player, now.seat(seat))) {
            this.cars.exits().remember(player, this.town, this.trip.station(), seat);
        }
    }

    /** For what follows somebody who sits on this seat; empty if it is none. On the thread of the gondola. */
    Optional<Location> companionPlace(Entity seat) {
        GondolaBody now = present();
        int number = now == null ? -1 : now.numberOf(seat);
        return number < 0 ? Optional.empty() : Optional.of(now.companionPlace(number));
    }

    /** Somebody is no longer in it, whatever the reason. */
    void left(Player player, Entity seat) {
        GondolaBody now = this.body;
        if (now == null) return;
        double x = now.place().getX() - this.town.middle().x();
        this.cars.exits().leave(player, this.town, CableStation.nearest(x), Math.max(0, now.numberOf(seat)));
    }

    /** Somebody wants to have it at their station. On their thread. */
    void call(Player player, CableStation from) {
        GondolaBody now = present();
        if (now == null) {
            // It is not on its way anywhere, so it may just as well come here
            this.station = from;
            messages().send(player, "town.cable.comes");
            return;
        }
        scheduler().runOn(now.carrier(), () -> answer(player, from), null);
    }

    private void answer(Player player, CableStation from) {
        if (this.trip.call(from)) {
            messages().send(player, "town.cable.here");
        } else if (this.trip.isWaiting() && !isWayFree()) {
            this.trip.stay();
            messages().send(player, "town.cable.blocked");
        } else {
            messages().send(player, "town.cable.comes");
        }
    }

    /** Whether this entity is part of it. From any thread. */
    boolean has(Entity entity) {
        GondolaBody now = this.body;
        return now != null && now.has(entity);
    }
    // endregion
}
