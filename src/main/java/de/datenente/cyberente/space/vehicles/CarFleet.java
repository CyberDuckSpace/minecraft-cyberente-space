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
package de.datenente.cyberente.space.vehicles;

import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** All cars in the world, see {@link Fleet}. */
public final class CarFleet extends Fleet<Car> {

    private static final Texts TEXTS = new Texts(
            "vehicle.off",
            "vehicle.in-use",
            "vehicle.no-free-seat",
            "vehicle.boarded",
            "vehicle.place.blocked",
            "vehicle.place.too-many");

    private final CarServices services;
    private final CarItem item;
    private final Predicate<CarModel> allowed;

    /**
     * @param enabled whether there are any cars or boats at the moment
     * @param allowed whether there are such ones
     */
    public CarFleet(CarServices services, CarItem item, BooleanSupplier enabled, Predicate<CarModel> allowed) {
        super(
                services.platform(),
                services.scheduler(),
                services.messages(),
                services.parking(),
                enabled,
                TEXTS,
                services.vehicle().controlMenu());
        this.allowed = allowed;
        this.services = services;
        this.item = item;
    }

    @Override
    boolean isRoot(Marker marker) {
        return this.services.tag().isCar(marker.getPersistentDataContainer());
    }

    @Override
    @Nullable Car build(Marker root) {
        return Car.build(root, this.services, this);
    }

    @Override
    Optional<Placement> readItem(@Nullable ItemStack used, Player player) {
        return this.item
                .read(used)
                .map(car -> new Placement(
                        root -> {
                            this.services.tag().write(root, car);
                            this.services.tag().writeOwner(root, player.getUniqueId());
                        },
                        car.model().shape()));
    }

    @Override
    boolean floats(@Nullable ItemStack used) {
        return this.item.read(used).filter(car -> car.model().isBoat()).isPresent();
    }

    @Override
    boolean isAllowed(PersistentDataContainerView root) {
        return this.allowed.test(this.services.tag().read(root).model());
    }

    @Override
    ItemStack createItem(Car car) {
        return this.item.create(car.data());
    }

    @Override
    int maxPerChunk() {
        return this.services.settings().maxCarsPerChunk();
    }

    @Override
    void started(Player driver, Car car) {
        car.start(driver);
        this.messages.send(driver, controlsKey(driver, car));
    }

    private String controlsKey(Player driver, Car car) {
        boolean bedrock = this.services.viewers().isBedrock(driver);
        if (car.data().model().hasMouth()) {
            return bedrock ? "vehicle.controls.bar-battle-bedrock" : "vehicle.controls.bar-battle-java";
        }
        return bedrock ? "vehicle.controls.bar-bedrock" : "vehicle.controls.bar-java";
    }

    /** Drivers of cars get the menu for all their cars: model, colour and horn. */
    @Override
    boolean openMenu(Player driver) {
        return false;
    }

    @Override
    String fullKey(Car car) {
        return car.data().model().passengers().isEmpty() ? "vehicle.driver-only" : super.fullKey(car);
    }
}
