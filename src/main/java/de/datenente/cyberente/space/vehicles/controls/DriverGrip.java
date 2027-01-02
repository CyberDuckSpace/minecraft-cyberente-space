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
package de.datenente.cyberente.space.vehicles.controls;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * Java players tell nobody about a right click into the air with an empty hand. So there is something around the driver
 * that only they can click. On the region of the vehicle.
 */
public final class DriverGrip {

    private static final float WIDTH = 2f;
    private static final float HEIGHT = 2.4f;

    private final Pig seat;
    private @Nullable Interaction box;
    private @Nullable UUID owner;

    public DriverGrip(Pig seat) {
        this.seat = seat;
    }

    /** @param driver null if nobody needs it */
    public void hold(@Nullable Player driver, Plugin plugin) {
        if (Objects.equals(driver == null ? null : driver.getUniqueId(), this.owner)) return;
        if (this.box != null) this.box.remove();
        this.box = null;
        this.owner = null;
        if (driver == null) return;
        this.box = this.seat.getWorld().spawn(this.seat.getLocation(), Interaction.class, interaction -> {
            interaction.setInteractionWidth(WIDTH);
            interaction.setInteractionHeight(HEIGHT);
            // The arm must not swing: that would be a left click
            interaction.setResponsive(false);
            interaction.setPersistent(false);
            interaction.setVisibleByDefault(false);
        });
        this.owner = driver.getUniqueId();
        this.seat.addPassenger(this.box);
        driver.showEntity(plugin, this.box);
    }

    public boolean is(Entity entity) {
        return entity.equals(this.box);
    }

    /** Nothing or the one entity. */
    public List<Entity> entities() {
        return this.box == null ? List.of() : List.of(this.box);
    }
}
