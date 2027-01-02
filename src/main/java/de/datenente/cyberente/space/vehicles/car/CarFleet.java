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

import de.datenente.cyberente.space.vehicles.Fleet;
import de.datenente.cyberente.space.vehicles.model.CarModel;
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
                services.vehicle());
        this.allowed = allowed;
        this.services = services;
        this.item = item;
    }

    @Override
    protected boolean isRoot(Marker marker) {
        return this.services.tag().isCar(marker.getPersistentDataContainer());
    }

    @Override
    protected @Nullable Car build(Marker root) {
        return Car.build(root, this.services, this);
    }

    @Override
    protected Optional<Placement> readItem(@Nullable ItemStack used) {
        return this.item
                .read(used)
                .map(car -> new Placement(
                        root -> this.services.tag().write(root, car),
                        car.model().shape()));
    }

    @Override
    protected boolean floats(@Nullable ItemStack used) {
        return this.item.read(used).filter(car -> car.model().isBoat()).isPresent();
    }

    @Override
    protected boolean isAllowed(PersistentDataContainerView root) {
        return this.allowed.test(this.services.tag().read(root).model());
    }

    @Override
    protected ItemStack createItem(Car car) {
        return this.item.create(car.data());
    }

    @Override
    protected int maxPerChunk() {
        return this.services.settings().maxCarsPerChunk();
    }

    @Override
    protected void started(Player driver, Car car) {
        car.start(driver);
        this.messages.send(driver, controlsKey(driver, car));
    }

    private String controlsKey(Player driver, Car car) {
        boolean bedrock = this.services.viewers().isBedrock(driver);
        if (car.data().model().hasMouth()) {
            return bedrock ? "vehicle.controls.bar-battle-bedrock" : "vehicle.controls.bar-battle-java";
        }
        if (car.data().model().isArmored()) {
            return bedrock ? "vehicle.controls.bar-armored-bedrock" : "vehicle.controls.bar-armored-java";
        }
        return bedrock ? "vehicle.controls.bar-bedrock" : "vehicle.controls.bar-java";
    }

    @Override
    protected String fullKey(Car car) {
        return car.data().model().passengers().isEmpty() ? "vehicle.driver-only" : super.fullKey(car);
    }
}
