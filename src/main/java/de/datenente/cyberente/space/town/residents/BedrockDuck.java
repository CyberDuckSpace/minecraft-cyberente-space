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

import de.datenente.cyberente.space.npc.MarkerEntities;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import io.papermc.paper.math.Rotations;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

/**
 * A duck for Bedrock players with the resource pack: an invisible armor stand that wears all of it, one for the marker and the name.
 * They stand where the duck is instead of riding on it, as Geyser seats riders at another height. The pack moves the duck by itself and
 * only has to know what it does: the left leg, which nobody sees, tells it. Clicks go to the carrier of the {@link DuckBody}.
 */
final class BedrockDuck implements SpareFigure.Figure {

    /** Above the hats, below the marker. Bedrock shows no names of invisible entities. */
    private static final double NAME_HEIGHT = 2;

    /** Closer and smaller turns are not worth a packet. */
    private static final double EXACT = 0.01;

    private static final float MIN_TURN = 3;

    /** Degrees between two activities; the resource pack has the same number. */
    private static final int STEP = 10;

    private final ArmorStand stand;
    private final List<Entity> parts = new ArrayList<>();
    private Location place;
    private Activity shown = Activity.STAND;

    private BedrockDuck(Ducks ducks, DuckBody.Person person, Location place) {
        this.place = place;
        this.stand = spawnStand(ducks, person, place);
        this.parts.add(this.stand);
        person.marker()
                .ifPresent(marker ->
                        this.parts.add(MarkerEntities.stand(place, marker, MarkerEntities.OVER_DUCKS, ducks::mark)));
        person.name().ifPresent(name -> this.parts.add(spawnName(ducks, name, above(place))));
    }

    static BedrockDuck spawn(Ducks ducks, DuckBody.Person person, Location carrier, float yaw) {
        return new BedrockDuck(ducks, person, turned(carrier, yaw));
    }

    private static ArmorStand spawnStand(Ducks ducks, DuckBody.Person person, Location place) {
        return BedrockStand.spawn(place.getWorld(), place, person.look().bedrockModel(), stand -> {
            ducks.mark(stand);
            stand.setVisibleByDefault(false);
            stand.setLeftLegRotations(leg(Activity.STAND));
        });
    }

    private static TextDisplay spawnName(Ducks ducks, Component name, Location place) {
        return place.getWorld().spawn(place, TextDisplay.class, display -> {
            ducks.mark(display);
            display.setVisibleByDefault(false);
            display.setBillboard(Display.Billboard.CENTER);
            display.setTeleportDuration(DuckWalk.STEP_TICKS);
            display.text(name);
        });
    }

    private static Location turned(Location place, float yaw) {
        Location turned = place.clone();
        turned.setRotation(yaw, 0);
        return turned;
    }

    private static Location above(Location place) {
        return place.clone().add(0, NAME_HEIGHT, 0);
    }

    /** In the middle of the step, so it does not matter how Geyser rounds. Standing is 0, as if nobody had told anything. */
    static Rotations leg(Activity activity) {
        int number = activity.ordinal();
        return Rotations.ofDegrees(0, 0, number == 0 ? 0 : number * STEP + STEP / 2.0);
    }

    @Override
    public List<Entity> parts() {
        return this.parts;
    }

    @Override
    public void follow(Location carrier, boolean swims, float yaw) {
        boolean isTurned = Math.abs(Location.normalizeYaw(yaw - this.place.getYaw())) >= MIN_TURN;
        if (!isTurned && carrier.distanceSquared(this.place) < EXACT * EXACT) return;
        this.place = turned(carrier, yaw);
        for (Entity part : this.parts) {
            part.teleportAsync(part instanceof TextDisplay ? above(this.place) : this.place);
        }
    }

    @Override
    public void show(Activity activity) {
        if (activity == this.shown) return;
        this.shown = activity;
        this.stand.setLeftLegRotations(leg(activity));
    }
}
