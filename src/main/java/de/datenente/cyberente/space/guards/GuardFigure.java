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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/** What a guard looks like: an iron golem, which everybody knows, without the pack and on Bedrock. */
final class GuardFigure {

    static final double WIDTH = 1.4;
    static final double HEIGHT = 2.7;

    /** Above its feet. */
    static final double EYES = 2.3;

    /** Never saved, but a figure can come back with a chunk that was only out of reach. */
    private static final NamespacedKey KEY = SpaceKeys.of("station_guard");

    private final Messages messages;

    GuardFigure(Messages messages) {
        this.messages = messages;
    }

    static boolean isMarked(Entity entity) {
        return entity instanceof IronGolem
                && entity.getPersistentDataContainer().has(KEY);
    }

    /** The room it takes with its feet here. */
    static BoundingBox body(Location feet) {
        return BoundingBox.of(feet.clone().add(0, HEIGHT / 2, 0), WIDTH / 2, HEIGHT / 2, WIDTH / 2);
    }

    /**
     * It only does what {@link Guard} tells it, also inside of the ground. On the region of the place.
     *
     * @param before called before it is in the world
     */
    IronGolem spawn(Location place, Consumer<IronGolem> before) {
        return place.getWorld().spawn(place, IronGolem.class, false, figure -> {
            figure.setPersistent(false);
            figure.setInvulnerable(true);
            figure.setAI(false);
            figure.setGravity(false);
            figure.setCollidable(false);
            figure.setSilent(true);
            figure.setCanPickupItems(false);
            figure.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
            figure.customName(this.messages.text("guards.name"));
            figure.setCustomNameVisible(true);
            before.accept(figure);
        });
    }
}
