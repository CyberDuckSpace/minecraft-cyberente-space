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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import java.util.List;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.Nullable;

/** What some players see instead of the displays of a {@link DuckBody}; only there while one of them is near. On the region of the duck. */
final class SpareFigure {

    /** Nobody sees it by default. */
    interface Figure {

        List<Entity> parts();

        /** @param yaw where it looks */
        void follow(Location carrier, boolean swims, float yaw);

        default void show(Activity activity) {}
    }

    /** Looks without anybody who needs it, before it goes (10 s). */
    private static final int PATIENCE = 20;

    private final Ducks ducks;
    private final DuckBody body;
    private final Supplier<Figure> maker;

    private @Nullable Figure figure;
    private int unneeded;

    SpareFigure(Ducks ducks, DuckBody body, Supplier<Figure> maker) {
        this.ducks = ducks;
        this.body = body;
        this.maker = maker;
    }

    List<Entity> parts() {
        return this.figure == null ? List.of() : this.figure.parts();
    }

    void follow(Location carrier, boolean swims, float yaw) {
        if (this.figure != null) this.figure.follow(carrier, swims, yaw);
    }

    void show(Activity activity) {
        if (this.figure != null) this.figure.show(activity);
    }

    /** @param isNeeded whether somebody is there who sees it */
    void update(boolean isNeeded) {
        // Somebody may have removed a part of it with a command
        if (!parts().stream().allMatch(Entity::isValid)) drop();
        this.unneeded = isNeeded ? 0 : this.unneeded + 1;
        if (this.figure == null && isNeeded) {
            this.figure = this.maker.get();
            parts().forEach(part -> this.ducks.add(part, this.body));
        } else if (this.unneeded >= PATIENCE) {
            drop();
        }
    }

    void drop() {
        List<Entity> parts = parts();
        this.figure = null;
        parts.forEach(this.ducks::forget);
        parts.forEach(this.ducks::remove);
    }
}
