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
package de.datenente.cyberente.space.combat.gear;

import com.google.gson.JsonObject;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * {@code combat.json}: how strong the things for fights are; their prices are in {@code shop.json}. Read on start. Items
 * keep the values they were made with.
 *
 * @param blade the energy blade
 * @param shieldDurability how much the energy shield takes; a normal one has 336
 * @param ration the space ration
 * @param medKit the med kit
 * @param car the armoured car
 */
public record CombatConfig(Blade blade, int shieldDurability, Ration ration, MedKit medKit, ArmoredCar car) {

    static final String FILE_NAME = "combat.json";

    private static final int TICKS_PER_SECOND = 20;
    private static final double PERCENT = 100;

    /**
     * @param damage of a full hit; two are one heart
     * @param push how hard it pushes the target away; 0.4 is a normal hit
     */
    public record Blade(double damage, double push) {}

    /**
     * @param food two are one drumstick
     * @param saturation how long it keeps full; a steak has 12.8
     */
    public record Ration(int food, double saturation) {}

    /**
     * @param heal two are one heart
     * @param cooldownSeconds until the next one works
     */
    public record MedKit(double heal, int cooldownSeconds) {
        int cooldownTicks() {
            return this.cooldownSeconds * TICKS_PER_SECOND;
        }
    }

    /**
     * @param protectionPercent how much of the damage does not reach who sits in it
     * @param hits it takes to take it apart; other vehicles take two
     * @param laserDamage of one shot
     */
    public record ArmoredCar(int protectionPercent, int hits, double laserDamage) {
        /** What is left of some damage. */
        public double reduce(double damage) {
            return damage * (1 - this.protectionPercent / PERCENT);
        }
    }

    /** Writes the file if there is none yet. */
    public static CombatConfig load(Path dataDirectory, Logger logger) {
        return read(file(logger).load(dataDirectory));
    }

    /** Without a file, for tests. */
    static CombatConfig read(JsonObject json, Logger logger) {
        return read(file(logger).read(json));
    }

    private static TemplateFile file(Logger logger) {
        return new TemplateFile(CombatConfig.class, FILE_NAME, logger);
    }

    private static CombatConfig read(JsonPart json) {
        JsonPart blade = json.part("energyBlade");
        JsonPart ration = json.part("spaceRation");
        JsonPart medKit = json.part("medKit");
        JsonPart car = json.part("armoredCar");
        return new CombatConfig(
                new Blade(blade.decimal("damage", 1, 100), blade.decimal("push", 0, 5)),
                json.part("energyShield").number("durability", 1, 100_000),
                new Ration(ration.number("food", 1, 20), ration.decimal("saturation", 0, 40)),
                new MedKit(medKit.decimal("heal", 1, 100), medKit.number("cooldownSeconds", 1, 3600)),
                new ArmoredCar(
                        car.number("protectionPercent", 0, 100),
                        car.number("hits", 1, 100),
                        car.decimal("laserDamage", 0, 100)));
    }
}
