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
package de.datenente.cyberente.space.vehicles.bedrock;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The car as an own entity for Bedrock players, next to the armor stand that everybody else on Bedrock sees.
 *
 * <p>On the server it is an empty text display: players who get it as it is see nothing. It appears with the first
 * player who may see it. Used on the car's region, only {@link #isSeenBy} is for all threads.
 */
public final class BedrockCarEntity {

    private final Plugin plugin;
    private final Supplier<BedrockEntities> entities;
    private final Consumer<UUID> onSeen;

    /** Who really sees the car, Geyser has said so. */
    private final Set<UUID> seenBy = ConcurrentHashMap.newKeySet();

    private volatile BedrockCar look;
    private @Nullable TextDisplay carrier;

    /** @param onSeen gets each player who sees it now and needs the armor stand no longer; on any thread */
    public BedrockCarEntity(Plugin plugin, Supplier<BedrockEntities> entities, String color, Consumer<UUID> onSeen) {
        this.plugin = plugin;
        this.entities = entities;
        this.look = BedrockCar.of(color);
        this.onSeen = onSeen;
    }

    public boolean isSeenBy(UUID player) {
        return this.seenBy.contains(player) && this.entities.get().isAvailable();
    }

    public void showTo(Player viewer, Entity seat, float yaw) {
        if (!this.entities.get().isAvailable()) {
            hideFrom(viewer);
            return;
        }
        TextDisplay shown = this.carrier;
        if (shown == null || !shown.isValid()) {
            shown = spawn(seat, yaw);
            this.carrier = shown;
        }
        // Somebody who left and came back starts again with the armor stand
        if (!viewer.canSee(shown)) this.seenBy.remove(viewer.getUniqueId());
        viewer.showEntity(this.plugin, shown);
    }

    public void hideFrom(Player viewer) {
        this.seenBy.remove(viewer.getUniqueId());
        if (this.carrier != null) viewer.hideEntity(this.plugin, this.carrier);
    }

    private TextDisplay spawn(Entity seat, float yaw) {
        TextDisplay display = seat.getWorld().spawn(seat.getLocation(), TextDisplay.class, text -> {
            text.setBillboard(Display.Billboard.FIXED);
            // Geyser draws the background even without a text
            text.setBackgroundColor(Color.fromARGB(0));
            text.setPersistent(false);
            text.setVisibleByDefault(false);
            text.setRotation(yaw, 0f);
        });
        this.entities.get().replace(display.getUniqueId(), () -> this.look, this::seen);
        seat.addPassenger(display);
        return display;
    }

    private void seen(UUID player) {
        this.seenBy.add(player);
        this.onSeen.accept(player);
    }

    public void paint(String color) {
        show(this.look.withColor(color));
    }

    public void signal(int signal) {
        show(this.look.withSignal(signal));
    }

    public void move(float yaw, double speed, boolean biting) {
        if (this.carrier != null) this.carrier.setRotation(yaw, 0f);
        show(this.look.moving(speed, biting));
    }

    private void show(BedrockCar newLook) {
        if (newLook.equals(this.look)) return;
        this.look = newLook;
        refresh();
    }

    /** Also right after somebody got to see it: the look may have changed on the way. */
    public void refresh() {
        if (this.carrier != null && !this.seenBy.isEmpty()) {
            this.entities.get().update(this.carrier.getUniqueId(), this.look, this.seenBy);
        }
    }

    /** The entity on the server, if anybody has seen it; it is about to be removed. */
    public @Nullable Entity close() {
        if (this.carrier != null) this.entities.get().forget(this.carrier.getUniqueId());
        return this.carrier;
    }
}
