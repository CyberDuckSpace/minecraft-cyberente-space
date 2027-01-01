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

import java.util.List;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

/**
 * A duck for those without the pack: a chicken of the game with its name, or a chick without one. It walks behind the carrier of the
 * {@link DuckBody} on its own feet, as one that rides would sit far too high. On the region of the duck.
 */
final class PlainDuck implements SpareFigure.Figure {

    /** Part of the way to the carrier in one step: soft, and never far behind. */
    private static final double PULL = 0.35;

    /** Then something is in the way. */
    private static final double LOST = 2;

    /** Closer is good enough. */
    private static final double CLOSE = 0.05;

    /** Steps of the streets, and out of the water. */
    private static final double STEP_HEIGHT = 1.1;

    private static final double CLIMB = 0.3;

    private final Chicken chicken;
    private final DuckSize size;

    private PlainDuck(Chicken chicken, DuckSize size) {
        this.chicken = chicken;
        this.size = size;
    }

    static PlainDuck spawn(Ducks ducks, DuckBody.Person person, Location place, float yaw) {
        Location start = place.clone();
        start.setYaw(yaw);
        Chicken spawned = start.getWorld().spawn(start, Chicken.class, chicken -> {
            DuckBody.prepare(ducks, chicken, person.size().plain());
            if (person.size() == DuckSize.CHICK) {
                chicken.setBaby();
                chicken.setAgeLock(true);
            }
            AttributeInstance step = chicken.getAttribute(Attribute.STEP_HEIGHT);
            if (step != null) step.setBaseValue(STEP_HEIGHT);
            chicken.setVisibleByDefault(false);
            DuckBody.name(chicken, person);
        });
        return new PlainDuck(spawned, person.size());
    }

    @Override
    public List<Entity> parts() {
        return List.of(this.chicken);
    }

    @Override
    public void follow(Location carrier, boolean swims, float yaw) {
        Location here = this.chicken.getLocation();
        Vector way = carrier.toVector().subtract(here.toVector());
        if (swims) way.setY(way.getY() - this.size.draught());
        if (here.getYaw() != yaw) {
            this.chicken.setRotation(yaw, 0);
            this.chicken.setBodyYaw(yaw);
        }
        double distance = way.length();
        if (distance > LOST) {
            this.chicken.teleportAsync(carrier);
            return;
        }
        if (this.chicken.hasGravity() == swims) this.chicken.setGravity(!swims);
        if (distance < CLOSE) return;
        Vector speed = way.clone().multiply(PULL);
        // On land it falls and climbs steps by itself
        if (!swims) {
            speed.setY(way.getY() > CLIMB ? CLIMB : this.chicken.getVelocity().getY());
        }
        this.chicken.setVelocity(speed);
    }
}
