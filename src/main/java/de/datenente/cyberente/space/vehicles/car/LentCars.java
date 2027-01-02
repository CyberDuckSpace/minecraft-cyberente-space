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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.VehicleListener;
import de.datenente.cyberente.space.vehicles.VehicleRoot;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.owners.Loan;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Cars of the server that players only borrow: they drive like others, but nobody can dye, pack up, take apart or sell them,
 * not even an admin ({@link Owners}). They are never saved, so none is left after a crash.
 */
public final class LentCars implements Listener {

    /**
     * What is lent, so that it is the same for everybody.
     *
     * @param model in {@code vehicle-models.json}
     * @param maxKmh its top speed
     */
    public record Kind(String model, int maxKmh) {}

    private final TaskScheduler scheduler;
    private final CarFleet fleet;
    private final CarTag tag;

    /** By the root of the car. */
    private final Map<UUID, LentCar> cars = new ConcurrentHashMap<>();

    public LentCars(TaskScheduler scheduler, CarFleet fleet, CarTag tag) {
        this.scheduler = scheduler;
        this.fleet = fleet;
        this.tag = tag;
    }

    /**
     * Puts a car there. On the region of the place, its chunk is loaded.
     *
     * @param color one of {@link CarColors#NAMES}
     * @param onClick when somebody clicks it, on their thread
     * @return empty if there are no cars at the moment
     */
    public Optional<LentCar> lend(Location place, Kind kind, String color, Consumer<Player> onClick) {
        this.cars.values().removeIf(LentCar::isGone);
        CarData data = new CarData(this.tag.models().orDefault(kind.model()), color, CarData.USUAL_HORN, kind.maxKmh());
        Marker root = place.getWorld().spawn(place, Marker.class, marker -> {
            marker.setPersistent(false);
            VehicleRoot.turn(marker, place);
            this.tag.write(marker.getPersistentDataContainer(), data);
            Loan.mark(marker.getPersistentDataContainer());
        });
        Car car = this.fleet.load(root);
        if (car == null) {
            root.remove();
            return Optional.empty();
        }
        LentCar lent = new LentCar(this.scheduler, this.fleet, car, onClick);
        this.cars.put(root.getUniqueId(), lent);
        return Optional.of(lent);
    }

    /** Before {@link VehicleListener}, which would say that it is not theirs. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        Car car = this.fleet.of(clicked);
        if (car == null || !Loan.isLent(car)) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        LentCar lent = this.cars.get(car.root().getUniqueId());
        if (lent != null && lent.is(car)) lent.click(event.getPlayer());
    }
}
