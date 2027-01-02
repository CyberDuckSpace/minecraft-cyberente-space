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

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.space.vehicles.owners.OwnerTag;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Reads and writes {@link CarData} in the PersistentDataContainer of an item, a placed car or a player (their choice for
 * the next car). Only this class knows the keys.
 */
public final class CarTag {

    private static final NamespacedKey MODEL = SpaceKeys.of("car_model");
    private static final NamespacedKey COLOR = SpaceKeys.of("car_color");
    private static final NamespacedKey HORN = SpaceKeys.of("car_horn");

    /** Only cars with an own top speed have it. */
    private static final NamespacedKey MAX_KMH = SpaceKeys.of("car_max_kmh");

    /** Who placed the car. */
    private static final NamespacedKey OWNER = SpaceKeys.of("car_owner");

    private final CarModels models;

    public CarTag(CarModels models) {
        this.models = models;
    }

    public CarModels models() {
        return this.models;
    }

    /** Whether an item or entity is a car. */
    public boolean isCar(PersistentDataContainerView container) {
        return container.has(MODEL);
    }

    /** What is missing or unknown (a model or colour that no longer exists) gets the default. */
    public CarData read(PersistentDataContainerView container) {
        String model = text(container, MODEL);
        String color = text(container, COLOR);
        Integer maxKmh = container.get(MAX_KMH, PersistentDataType.INTEGER);
        return new CarData(
                this.models.orDefault(model == null ? CarModel.DEFAULT_ID : model),
                color != null && CarColors.BLOCKS.containsKey(color) ? color : CarColors.DEFAULT,
                horn(container).orElse(HornKind.CLASSIC),
                maxKmh == null ? CarData.USUAL_SPEED : maxKmh);
    }

    /** The horn somebody chose, if they ever did. */
    public Optional<HornKind> horn(PersistentDataContainerView container) {
        return Optional.ofNullable(text(container, HORN)).flatMap(HornKind::parse);
    }

    private static @Nullable String text(PersistentDataContainerView container, NamespacedKey key) {
        return container.get(key, PersistentDataType.STRING);
    }

    public void write(PersistentDataContainer container, CarData car) {
        writeModel(container, car.model());
        writeColor(container, car.color());
        writeHorn(container, car.horn());
        if (car.hasOwnSpeed()) container.set(MAX_KMH, PersistentDataType.INTEGER, car.maxKmh());
    }

    void writeModel(PersistentDataContainer container, CarModel model) {
        container.set(MODEL, PersistentDataType.STRING, model.id());
    }

    void writeColor(PersistentDataContainer container, String color) {
        container.set(COLOR, PersistentDataType.STRING, color);
    }

    void writeHorn(PersistentDataContainer container, HornKind horn) {
        container.set(HORN, PersistentDataType.STRING, horn.id());
    }

    @Nullable UUID owner(PersistentDataContainerView container) {
        return OwnerTag.read(container, OWNER);
    }

    void writeOwner(PersistentDataContainer container, UUID owner) {
        OwnerTag.write(container, OWNER, owner);
    }
}
