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
package de.datenente.cyberente.space.texts;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.labels.WallText;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * The texts players have put up. Each is an {@link Interaction}, which is saved with the world, knows everything and takes the
 * clicks. The text itself is never saved and only there while texts are switched on.
 */
final class FloatingTexts implements Listener {

    /** Every one of them is sent to everybody near it. */
    static final int MAX_PER_CHUNK = 10;

    private static final long CHECK_TICKS = 20;
    private static final float VIEW_RANGE = 0.5F;

    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;

    /** By the entity that is saved. A world can report one twice, then the later one counts. */
    private final Map<UUID, Shown> texts = new ConcurrentHashMap<>();

    FloatingTexts(TaskScheduler scheduler, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.enabled = enabled;
    }

    /** Those that were loaded before. */
    void start() {
        this.scheduler.runGlobal(() -> {
            for (World world : Bukkit.getWorlds()) {
                for (Chunk chunk : world.getLoadedChunks()) {
                    Location corner = new Location(world, chunk.getX() << 4, 0, chunk.getZ() << 4);
                    this.scheduler.runAt(corner, () -> {
                        if (chunk.isLoaded()) Arrays.stream(chunk.getEntities()).forEach(this::look);
                    });
                }
            }
        });
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        look(event.getEntity());
    }

    private void look(Entity entity) {
        if (!(entity instanceof Interaction target) || TextData.read(target).isEmpty()) return;
        Shown shown = new Shown(target);
        this.texts.put(target.getUniqueId(), shown);
        this.scheduler.runOnTimer(target, shown::check, shown::clear, 1, CHECK_TICKS);
    }

    /** On the region of the chunk. */
    static boolean isFull(Chunk chunk) {
        return Arrays.stream(chunk.getEntities())
                        .filter(entity -> TextData.read(entity).isPresent())
                        .count()
                >= MAX_PER_CHUNK;
    }

    /** On the region of the place. */
    static Interaction put(Location place, TextData data) {
        return place.getWorld().spawn(place, Interaction.class, target -> {
            fit(target, data);
            target.setResponsive(true);
            target.setPersistent(true);
            data.write(target);
        });
    }

    private static void fit(Interaction target, TextData data) {
        target.setInteractionWidth(data.clickWidth());
        target.setInteractionHeight(data.clickHeight());
    }

    /** On the region of the target. */
    void change(Interaction target, TextData data) {
        data.write(target);
        Shown shown = this.texts.get(target.getUniqueId());
        if (shown != null) shown.refresh();
    }

    /** One text; everything on its region. */
    private final class Shown {

        private final Interaction target;
        private @Nullable TextDisplay display;
        private @Nullable TextData data;

        Shown(Interaction target) {
            this.target = target;
        }

        void check(TaskHandle task) {
            if (FloatingTexts.this.texts.get(this.target.getUniqueId()) == this) {
                refresh();
                return;
            }
            clear();
            task.cancel();
        }

        void refresh() {
            // At the edge of the loaded chunks a new one would not be valid, so there would be another one every second
            if (!this.target.isValid() || this.target.getChunk().getLoadLevel() != Chunk.LoadLevel.ENTITY_TICKING)
                return;
            TextData now = TextData.read(this.target).orElse(null);
            if (now == null || !FloatingTexts.this.enabled.getAsBoolean()) {
                clear();
                return;
            }
            if (this.display == null || !this.display.isValid())
                this.display = spawn(this.target.getLocation(), now.wall());
            else if (now.equals(this.data)) return;
            this.display.text(now.shown());
            WallText.scale(this.display, now.size().scale(), 0);
            fit(this.target, now);
            this.data = now;
        }

        /** Also from any thread, once the target is gone. */
        void clear() {
            TextDisplay old = this.display;
            this.display = null;
            if (old != null) FloatingTexts.this.scheduler.runOn(old, old::remove, null);
            if (!this.target.isValid()) FloatingTexts.this.texts.remove(this.target.getUniqueId(), this);
        }
    }

    /** @param wall the side of the block behind the place, if it hangs there */
    private static TextDisplay spawn(Location place, @Nullable BlockFace wall) {
        if (wall != null) {
            Vector front = wall.getDirection();
            place.subtract(front.clone().multiply(0.5 - WallText.GAP)).setDirection(front);
        }
        return place.getWorld().spawn(place, TextDisplay.class, text -> {
            text.setPersistent(false);
            if (wall != null) WallText.lay(text);
            else {
                text.setBillboard(Display.Billboard.VERTICAL);
                text.setBrightness(new Display.Brightness(15, 15));
            }
            text.setViewRange(VIEW_RANGE);
        });
    }
}
