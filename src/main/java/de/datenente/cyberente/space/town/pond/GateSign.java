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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Floats above the gate that comes next, and only one driver sees it. From the thread of the driver; the gate may be in another region. */
final class GateSign {

    private static final float SCALE = 3f;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Player driver;

    /** One sign at one gate; it may not be there yet when it has to go. */
    private final class Sign {
        private final Component name;
        private final AtomicReference<@Nullable TextDisplay> display = new AtomicReference<>();
        private volatile boolean isOver;

        private Sign(Component name) {
            this.name = name;
        }

        /** On the region of the gate. */
        private void spawn(Location place) {
            if (this.isOver || !place.isChunkLoaded()) return;
            TextDisplay made = place.getWorld().spawn(place, TextDisplay.class, GateSign.this::dress);
            made.text(Component.text("\u25bc ").append(this.name).color(NamedTextColor.YELLOW));
            this.display.set(made);
            GateSign.this.scheduler.runOn(
                    GateSign.this.driver,
                    () -> GateSign.this.driver.showEntity(GateSign.this.plugin, made),
                    made::remove);
            if (this.isOver) made.remove();
        }

        private void remove() {
            this.isOver = true;
            TextDisplay made = this.display.get();
            if (made != null) GateSign.this.scheduler.runOn(made, made::remove, null);
        }
    }

    private @Nullable Sign shown;

    GateSign(Plugin plugin, TaskScheduler scheduler, Player driver) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.driver = driver;
    }

    /** @param name of the gate; with the same one nothing changes */
    void show(Location place, Component name) {
        if (this.shown != null && this.shown.name.equals(name)) return;
        remove();
        Sign sign = new Sign(name);
        this.shown = sign;
        this.scheduler.runAt(place, () -> sign.spawn(place));
    }

    private void dress(TextDisplay made) {
        made.setPersistent(false);
        made.setVisibleByDefault(false);
        made.setBillboard(Display.Billboard.CENTER);
        made.setBrightness(new Display.Brightness(15, 15));
        made.setSeeThrough(true);
        made.setTransformation(
                new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(SCALE), new Quaternionf()));
    }

    void remove() {
        if (this.shown != null) this.shown.remove();
        this.shown = null;
    }
}
