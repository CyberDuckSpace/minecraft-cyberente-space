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
package de.datenente.cyberente.space.vehicles.horn;

import de.datenente.cyberente.space.vehicles.model.CarModel;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;

/** Vehicles with the same horns to choose from. A player has one horn for each of these groups, see {@link Horns}. */
public enum HornGroup {
    CAR("car", "horns.group.car", Material.MINECART, HornKind.CLASSIC, HornKind.MELODY, HornKind.BELL, HornKind.SIREN),
    BUS("bus", "horns.group.bus", Material.CHEST_MINECART, HornKind.TRUCK, HornKind.BUS, HornKind.DOOR_CHIME),
    BOAT("boat", "horns.group.boat", Material.OAK_BOAT, HornKind.BOAT, HornKind.FOGHORN, HornKind.SHIP_BELL),
    SHIP("ship", "horns.group.ship", Material.FIREWORK_ROCKET, HornKind.UFO, HornKind.PULSE, HornKind.RED_ALERT),
    PLANE("plane", "horns.group.plane", Material.ELYTRA, HornKind.AIR_HORN, HornKind.CABIN_CHIME, HornKind.PROPELLER);

    /** Those with vehicles in the game. */
    public static final List<HornGroup> IN_USE = List.of(CAR, BUS, BOAT, SHIP, PLANE);

    private static final String BUS_MODEL = "van";

    private final String id;
    private final String nameKey;
    private final Material icon;
    private final List<HornKind> horns;

    /** @param horns the first one is the usual one; each horn belongs to one group */
    HornGroup(String id, String nameKey, Material icon, HornKind... horns) {
        this.id = id;
        this.nameKey = nameKey;
        this.icon = icon;
        this.horns = List.of(horns);
    }

    public static HornGroup of(CarModel model) {
        if (model.isBoat()) return BOAT;
        return model.id().equals(BUS_MODEL) ? BUS : CAR;
    }

    /** The one group with this horn. */
    public static HornGroup of(HornKind horn) {
        return Arrays.stream(values())
                .filter(group -> group.horns.contains(horn))
                .findFirst()
                .orElseThrow();
    }

    /** Saved with the choice of the player, never changes. */
    String id() {
        return this.id;
    }

    public String nameKey() {
        return this.nameKey;
    }

    Material icon() {
        return this.icon;
    }

    List<HornKind> horns() {
        return this.horns;
    }

    /** For everybody who has not chosen one. */
    HornKind usual() {
        return this.horns.getFirst();
    }
}
