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
package de.datenente.cyberente.space.upgrades;

import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * {@code upgrades.json}: what the levels of weapons and tractor beams bring and cost. Read on start. Values and price of a
 * level stand together, so an entry with a mistake can be left out. The limits are what a server and a fair fight can take.
 */
public record UpgradeConfig(
        List<Step<GunPower>> laserGun, List<Step<GravityPower>> gravityLaser, List<Step<BeamBoost>> tractorBeam) {

    public static final String FILE_NAME = "upgrades.json";

    /** The most a file can have. */
    private static final int MAX_LEVEL = 5;

    /** A target that was just hit takes nothing for this long (ticks). */
    private static final int MIN_PAUSE = 10;

    /** Folia: the laser looks no further than one chunk around the player. */
    private static final double MAX_GRAVITY_REACH = 15.5;

    private static final double PERCENT = 100;
    private static final double TICKS_PER_SECOND = 20;

    /** Writes the file if there is none yet. */
    public static UpgradeConfig load(Path dataDirectory, Logger logger) {
        JsonPart file = new TemplateFile(UpgradeConfig.class, FILE_NAME, logger).load(dataDirectory);
        return new UpgradeConfig(
                steps(file.part("laser_gun"), UpgradeConfig::gun),
                steps(file.part("gravity_laser"), UpgradeConfig::gravity),
                steps(file.part("tractor_beam"), UpgradeConfig::beam));
    }

    private static <T> List<Step<T>> steps(JsonPart device, Function<JsonPart, T> read) {
        List<Step<T>> steps = device.list("levels", level -> new Step<>(read.apply(level), Price.read(level)));
        return steps.subList(0, Math.min(steps.size(), MAX_LEVEL));
    }

    private static GunPower gun(JsonPart level) {
        return new GunPower(
                level.decimal("damage", 6, 20),
                level.decimal("range", 32, 64),
                level.number("pauseTicks", MIN_PAUSE, 15));
    }

    private static GravityPower gravity(JsonPart level) {
        return new GravityPower(
                level.decimal("reach", 12, MAX_GRAVITY_REACH),
                level.number("speedPercent", 100, 200) / PERCENT,
                level.decimal("monsterWidth", 1.5, 3),
                level.decimal("lasers", 1, 3));
    }

    private static BeamBoost beam(JsonPart level) {
        return new BeamBoost(
                level.decimal("reach", 32, 64),
                level.decimal("blocksPerSecond", 5, 20) / TICKS_PER_SECOND,
                level.number("moreTargets", 0, 24));
    }
}
