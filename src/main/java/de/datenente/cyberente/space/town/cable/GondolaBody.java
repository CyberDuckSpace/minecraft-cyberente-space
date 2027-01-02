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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.vehicles.SeatPig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The entities of the gondola, like those of a vehicle: a pig in the middle carries the displays, four others are the seats and
 * follow it. Bedrock shows no block displays, there everybody sits in a mine cart of their own. Everything here runs on the region
 * of the gondola.
 */
final class GondolaBody {

    /** Closer is good enough. */
    private static final double EXACT = 0.005;

    /**
     * Further away it does not fly there, it is put there. A little more than a tick of the way: the game does not move animals
     * that are more than 32 blocks from everybody, but one can see the gondola from there.
     */
    private static final double MAX_GAP = 0.3;

    /** Of the box around the cabin that takes the clicks: over the fence and the gates, so one gets in with a click on them. */
    private static final float CLICK_WIDTH = 4.3f;

    private final TownFixtures fixtures;
    private final TaskScheduler scheduler;
    private final Plugin plugin;
    private final Pig carrier;
    private final List<Pig> seats = new ArrayList<>();
    private final List<Minecart> carts = new ArrayList<>();
    private final List<BlockDisplay> displays = new ArrayList<>();

    /** Null while it moves. */
    private volatile @Nullable Interaction box;

    private boolean isStill;
    private volatile boolean gone;

    /** @param place the middle of its floor */
    GondolaBody(TownFixtures fixtures, TaskScheduler scheduler, Plugin plugin, Location place) {
        this.fixtures = fixtures;
        this.scheduler = scheduler;
        this.plugin = plugin;
        this.carrier = pig(place);
        for (GondolaModel.Part part : GondolaModel.PARTS) this.displays.add(display(place, part));
        this.displays.forEach(this.carrier::addPassenger);
        for (GondolaModel.Seat seat : GondolaModel.SEATS) {
            Pig pig = pig(at(place, seat));
            Minecart cart = cart(pig.getLocation());
            // Before any player: who is first could take the control
            pig.addPassenger(cart);
            this.seats.add(pig);
            this.carts.add(cart);
        }
    }

    // region Spawning
    private Pig pig(Location place) {
        Pig pig = SeatPig.spawn(place.getWorld(), place, 0);
        this.fixtures.mark(pig);
        pig.setGravity(false);
        pig.setNoPhysics(true);
        return pig;
    }

    private Minecart cart(Location place) {
        return place.getWorld().spawn(place, Minecart.class, cart -> {
            this.fixtures.mark(cart);
            cart.setVisibleByDefault(false);
            cart.setInvulnerable(true);
            cart.setSilent(true);
            cart.setGravity(false);
        });
    }

    private BlockDisplay display(Location place, GondolaModel.Part part) {
        Vector3f corner = new Vector3f(part.from()).sub(0, (float) SeatPig.PASSENGER_HEIGHT, 0);
        return place.getWorld().spawn(place, BlockDisplay.class, display -> {
            this.fixtures.mark(display);
            display.setBlock(part.block().createBlockData());
            display.setTransformation(new Transformation(corner, new Quaternionf(), part.size(), new Quaternionf()));
        });
    }

    private static Location at(Location middle, GondolaModel.Seat seat) {
        Location place = middle.clone().add(seat.x(), 0, seat.z());
        place.setYaw(seat.yaw());
        return place;
    }
    // endregion

    // region Life
    /** Runs every tick until the gondola is gone, also when its chunk is unloaded. */
    void live(Consumer<TaskHandle> life) {
        if (this.scheduler.runOnTimer(this.carrier, life, this::vanish, 1, 1) == null) vanish();
    }

    /** From any thread. */
    boolean isGone() {
        return this.gone;
    }

    /** Whether its seats are still there; they go a moment after it {@link #isGone}. From any thread. */
    boolean hasSeats() {
        return this.seats.stream().anyMatch(Entity::isValid);
    }

    /** Whose thread it is on. */
    Entity carrier() {
        return this.carrier;
    }

    /** Somebody may have removed a part of it with a command. */
    boolean isComplete() {
        return parts().allMatch(Entity::isValid);
    }

    private Stream<Entity> parts() {
        return Stream.of(this.displays, this.carts, this.seats, List.of(this.carrier), box())
                .flatMap(List::stream);
    }

    private List<Entity> box() {
        Interaction present = this.box;
        return present == null ? List.of() : List.of(present);
    }

    /** From any thread. */
    void remove() {
        this.scheduler.runOn(this.carrier, this::vanish, this::vanish);
    }

    /** All of it, whatever is still there. Who sits in it gets out. */
    void vanish() {
        if (this.gone) return;
        this.gone = true;
        parts().forEach(part -> this.scheduler.runOn(part, part::remove, null));
    }

    /** While the server stops: nothing runs later any more. */
    void removeNow() {
        this.gone = true;
        parts().forEach(Entity::remove);
    }
    // endregion

    // region Movement
    Location place() {
        return this.carrier.getLocation();
    }

    /** Is there after this tick. */
    void moveTo(Location place) {
        boolean isThere = move(this.carrier, place);
        for (int i = 0; i < this.seats.size(); i++) {
            isThere &= move(this.seats.get(i), at(place, GondolaModel.SEATS.get(i)));
        }
        this.isStill = isThere;
    }

    /** As the seats of a car: the velocity is the way. */
    private boolean move(Pig pig, Location place) {
        Vector way = place.toVector().subtract(pig.getLocation().toVector());
        double distance = way.length();
        if (distance > MAX_GAP) {
            pig.teleportAsync(place);
            return false;
        }
        boolean isThere = distance < EXACT;
        if (!isThere || !this.isStill) pig.setVelocity(isThere ? new Vector() : way);
        return isThere;
    }
    // endregion

    // region Clicks
    /** It hangs still: one can click it everywhere. */
    void open(Location place) {
        if (this.box != null) return;
        this.box = place.getWorld().spawn(place, Interaction.class, box -> {
            this.fixtures.mark(box);
            box.setInteractionWidth(CLICK_WIDTH);
            box.setInteractionHeight(GondolaModel.HEIGHT);
            // The arm of the player swings
            box.setResponsive(true);
        });
    }

    void close() {
        box().forEach(Entity::remove);
        this.box = null;
    }

    /** With the mine carts: on Bedrock one may hit them instead of the box. From any thread. */
    boolean has(Entity entity) {
        return this.seats.contains(entity)
                || this.carts.contains(entity)
                || entity.equals(this.carrier)
                || entity.equals(this.box);
    }
    // endregion

    // region Riders
    /** The number of a free seat, -1 if there is none. */
    int freeSeat() {
        for (int i = 0; i < this.seats.size(); i++) {
            if (rider(this.seats.get(i)) == null) return i;
        }
        return -1;
    }

    Pig seat(int number) {
        return this.seats.get(number);
    }

    /** Beside the one who sits there. */
    Location companionPlace(int number) {
        return at(place(), GondolaModel.companion(GondolaModel.SEATS.get(number)));
    }

    /** -1 if it is no seat. */
    int numberOf(Entity seat) {
        return this.seats.indexOf(seat);
    }

    List<Player> riders() {
        List<Player> riders = new ArrayList<>();
        for (Pig seat : this.seats) {
            Player rider = rider(seat);
            if (rider != null) riders.add(rider);
        }
        return riders;
    }

    private static @Nullable Player rider(Pig seat) {
        for (Entity passenger : seat.getPassengers()) {
            if (passenger instanceof Player player) return player;
        }
        return null;
    }
    // endregion

    /** The mine carts, for a player on Bedrock who is near. */
    void showCarts(Player player) {
        for (Minecart cart : this.carts) {
            if (!player.canSee(cart)) player.showEntity(this.plugin, cart);
        }
    }

    /** Everybody who can see it. */
    List<Player> watchers() {
        return List.copyOf(this.carrier.getTrackedBy());
    }
}
