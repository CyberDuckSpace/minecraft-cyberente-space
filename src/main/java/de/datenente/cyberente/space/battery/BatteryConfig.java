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
package de.datenente.cyberente.space.battery;

import com.google.gson.JsonObject;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * {@code battery.json}: how long batteries and devices last, how they are charged and what a repair costs. Read on start.
 *
 * @param devices all of them
 * @param warnBelow percent that are left when the player is told
 * @param padSeconds until a charging pad has filled an empty battery
 * @param cellPercent of a battery that an energy cell charges
 * @param laserShots of a defense laser with a full battery
 */
public record BatteryConfig(
        Map<DeviceKind, Usage> devices, int warnBelow, int padSeconds, int cellPercent, int laserShots) {

    static final String FILE_NAME = "battery.json";

    private static final int MOST_USES = 1_000_000;
    private static final int MOST_SECONDS = 3600;

    /**
     * What one use costs, see {@link DeviceKind} for what a use is.
     *
     * @param perCharge uses with a full battery
     * @param untilWorn uses until it has to be repaired, for what the game gives a durability until it loses one point; 0 if
     *     this does not wear it
     * @param repair what it costs to repair one that is completely worn, in coins or else in material
     */
    public record Usage(int perCharge, int untilWorn, Price repair) {

        /** In percent of the battery. */
        double drain(double uses) {
            return Charge.FULL * uses / this.perCharge;
        }

        /** In percent, or in points of durability. */
        double wear(DeviceKind kind, double uses) {
            if (this.untilWorn == 0) return 0;
            return (kind.hasDurability() ? 1 : Charge.FULL) * uses / this.untilWorn;
        }
    }

    public BatteryConfig {
        devices = Collections.unmodifiableMap(new EnumMap<>(devices));
    }

    Usage usage(DeviceKind kind) {
        return this.devices.get(kind);
    }

    /** For one that is completely worn: in coins, or else in material. */
    public Price repair(DeviceKind kind) {
        return usage(kind).repair();
    }

    /** Writes the file if there is none yet. */
    public static BatteryConfig load(Path dataDirectory, Logger logger) {
        return read(file(logger).load(dataDirectory));
    }

    /** Without a file, for tests. */
    static BatteryConfig read(JsonObject json, Logger logger) {
        return read(file(logger).read(json));
    }

    private static TemplateFile file(Logger logger) {
        return new TemplateFile(BatteryConfig.class, FILE_NAME, logger);
    }

    private static BatteryConfig read(JsonPart json) {
        Map<DeviceKind, Usage> devices = new EnumMap<>(DeviceKind.class);
        JsonPart all = json.part("devices");
        for (DeviceKind kind : DeviceKind.values()) {
            JsonPart device = all.part(kind.id());
            devices.put(
                    kind,
                    new Usage(
                            device.number("usesPerCharge", 1, MOST_USES),
                            device.number(kind.hasDurability() ? "usesPerDurability" : "usesUntilWorn", 0, MOST_USES),
                            Price.read(device.part("repair"))));
        }
        return new BatteryConfig(
                devices,
                json.number("warnBelowPercent", 0, Charge.FULL),
                json.number("padSecondsForFullCharge", 1, MOST_SECONDS),
                json.number("cellPercent", 1, Charge.FULL),
                json.number("defenseLaserShots", 1, MOST_USES));
    }
}
