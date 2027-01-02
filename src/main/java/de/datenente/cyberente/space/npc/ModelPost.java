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
package de.datenente.cyberente.space.npc;

import de.datenente.cyberente.scheduler.TaskHandle;
import java.util.function.Consumer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;

/** A model of the pack at a figure, only for those who have it. Runs on the timer of the figure, which does not move. */
final class ModelPost implements Consumer<TaskHandle> {

    private final NpcMarkers markers;
    private final Entity figure;
    private final PackPictures.Picture model;
    private final Transformation place;
    private final SeenPart part;

    ModelPost(NpcMarkers markers, Entity figure, PackPictures.Picture model, Transformation place) {
        this.markers = markers;
        this.figure = figure;
        this.model = model;
        this.place = place;
        this.part = new SeenPart(markers, figure);
    }

    @Override
    public void accept(TaskHandle task) {
        if (this.figure.isValid()) {
            this.part.keep(player -> this.markers.seesModel(player, this.model.since()), this::spawn);
        }
    }

    private Entity spawn(Consumer<Entity> mark) {
        return this.figure.getWorld().spawn(this.figure.getLocation(), ItemDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setItemStack(PackPictures.item(this.model));
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setTransformation(this.place);
            mark.accept(display);
        });
    }

    void clear() {
        this.part.clear();
    }
}
