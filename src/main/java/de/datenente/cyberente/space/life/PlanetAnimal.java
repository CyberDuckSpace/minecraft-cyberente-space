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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

/** A peaceful animal that lives on one planet only. What makes it special is saved with it. */
public sealed interface PlanetAnimal permits MarsAnimal, VerdaniaAnimal {

    /** In the file, on the animal and in {@code /summon}. */
    String id();

    String nameKey();

    Planet home();

    Body<?> body();

    /** @param dress runs before the animal is in the world */
    record Body<T extends Animals>(Class<T> type, Consumer<T> dress) {

        void dress(Animals animal) {
            this.dress.accept(this.type.cast(animal));
        }
    }

    /** Under it an animal knows its {@link #id}. */
    static NamespacedKey key(Planet planet) {
        return SpaceKeys.of(planet.id() + "_animal");
    }

    /** What it says about itself, empty for all others. */
    static Optional<String> idOf(Entity entity, Planet planet) {
        return Optional.ofNullable(entity.getPersistentDataContainer().get(key(planet), PersistentDataType.STRING));
    }

    /** On the region of the place, in any world. */
    default Animals spawn(Location place, Messages messages) {
        return place.getWorld().spawn(place, body().type(), animal -> make(animal, messages));
    }

    default void make(Animals animal, Messages messages) {
        animal.getPersistentDataContainer().set(key(home()), PersistentDataType.STRING, id());
        animal.customName(messages.text(nameKey()));
        body().dress(animal);
    }
}
