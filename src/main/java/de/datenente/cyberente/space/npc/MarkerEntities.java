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

import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The entities that show an {@link NpcMarker}. Nobody sees them by default. On the region of the place. */
public final class MarkerEntities {

    /** Its middle over the feet of a duck. The pack draws it this high above the stand of Bedrock players. */
    public static final double OVER_DUCKS = 2.7;

    /**
     * Over somebody as tall as a player: just above the name, which ends at 2.6 with the line for the description, and below a roof
     * three blocks over the floor as on the earth.
     */
    static final double OVER_PEOPLE = 2.8;

    private static final float SIZE = 0.6f;
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);

    private MarkerEntities() {}

    /**
     * For Java: it always looks at the player.
     *
     * @param height of its middle above the place
     * @param before anybody gets to know of it
     */
    public static ItemDisplay display(
            Location place, NpcMarker marker, double height, Consumer<? super ItemDisplay> before) {
        return place.getWorld().spawn(place, ItemDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setItemStack(marker.item());
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setBrightness(BRIGHT);
            display.setTransformation(new Transformation(
                    new Vector3f(0, (float) height, 0), new Quaternionf(), new Vector3f(SIZE), new Quaternionf()));
            before.accept(display);
        });
    }

    /**
     * For Bedrock, which has no displays: it turns all the time, as the pack does not know where the player is.
     *
     * @param before anybody gets to know of it
     */
    public static ArmorStand stand(Location place, NpcMarker marker, double height, Consumer<? super Entity> before) {
        Location feet = place.clone().add(0, height - OVER_DUCKS, 0);
        return BedrockStand.spawn(place.getWorld(), feet, marker.item(), stand -> {
            stand.setVisibleByDefault(false);
            before.accept(stand);
        });
    }
}
