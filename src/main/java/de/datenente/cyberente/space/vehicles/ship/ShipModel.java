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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import java.util.List;
import org.bukkit.Material;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The shape of a {@link Ship} as {@link ShipModels} reads it. Java players with the resource pack see an item model
 * instead ({@link ShipData#itemModel}), everyone else on Java the boxes below as block displays; Bedrock players see the
 * item with its own animation.
 *
 * <p>All coordinates are in blocks relative to the ground below the pilot: +Z is the front, +X the left side, Y goes up.
 *
 * @param height from the feet of the seat to the top: this much must be free
 * @param ground half the width of the level ground it needs to land
 * @param clicks where players can click it while it stands
 * @param passengers the places around the pilot (x, z)
 * @param exits places to get out (x, z), outside of the ship
 * @param engines where fire comes out
 * @param hull the parts that stand still
 * @param ring the underside, it turns around the vertical axis through the center; only the UFO has one
 */
public record ShipModel(
        double height,
        int ground,
        List<Click> clicks,
        List<Vector2f> passengers,
        float[][] exits,
        List<Vector3f> engines,
        List<Part> hull,
        List<Part> ring) {

    /** Ticks over which clients move the displays to a new position; the underside gets a new one this often. */
    static final int INTERPOLATION_TICKS = 4;

    /** The UFO without a colour. */
    private static final Material PLAIN = Material.LIGHT_GRAY_CONCRETE;

    /**
     * One box.
     *
     * @param block null for the parts in the colour of the ship
     * @param glowing drawn at full brightness (lights)
     */
    record Part(@Nullable Material block, boolean glowing, Vector3f center, Vector3f size) {

        boolean isPainted() {
            return this.block == null;
        }

        Material material(@Nullable String color) {
            if (this.block != null) return this.block;
            return color == null ? PLAIN : CarColors.BLOCKS.get(color);
        }
    }

    /** A square column players can click. */
    record Click(float x, float z, float width, float height) {}

    /** The room it takes where it stands. */
    public VehicleShape shape() {
        return VehicleShape.square(this.ground, this.height);
    }

    /** Whether the places to click move when the ship turns on the spot. */
    boolean turnsClicks() {
        return this.clicks.stream().anyMatch(click -> click.x() != 0 || click.z() != 0);
    }

    /**
     * The position of the hull: turned like the ship and leaning forward.
     *
     * @param turn degrees the ship has turned since the displays were spawned, see {@link CarModel#transformation}
     * @param tilt degrees the front goes down
     */
    static Quaternionf hull(float turn, float tilt) {
        return new Quaternionf().rotationY((float) Math.toRadians(-turn)).rotateX((float) Math.toRadians(tilt));
    }

    /** The position of the underside: like the hull, turned further around its own axis. */
    static Quaternionf ring(float turn, float tilt, float spin) {
        return hull(turn, tilt).rotateY((float) Math.toRadians(spin));
    }

    /** A block display spans (0,0,0)..(1,1,1): where its corner goes for this box. */
    static Vector3f corner(Part part, double heightOffset, Quaternionf rotation) {
        Vector3f size = part.size();
        Vector3f corner = new Vector3f(part.center()).sub(size.x / 2f, size.y / 2f, size.z / 2f);
        corner.sub(0f, (float) heightOffset, 0f);
        return rotation.transform(corner);
    }
}
