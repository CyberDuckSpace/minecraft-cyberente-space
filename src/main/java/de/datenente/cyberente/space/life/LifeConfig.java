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
package de.datenente.cyberente.space.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.meteor.MeteorPower;
import de.datenente.cyberente.space.moon.meteor.MeteorShowers;
import de.datenente.cyberente.space.moon.meteor.MeteorWeather;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Material;

/** {@code life.json}: how dangerous moon and Mars are and what their creatures leave. */
public record LifeConfig(
        Map<Planet, Monsters> monsters,
        int lootPerHour,
        Map<MonsterKind, Strength> kinds,
        Animals animals,
        Map<MarsAnimal, List<Loot>> animalLoot,
        Animals verdania,
        Map<VerdaniaAnimal, List<Loot>> verdaniaLoot,
        Moon moon,
        MeteorWeather weather,
        MeteorShowers.Plan showers) {

    static final String FILE_NAME = "life.json";

    private static final int MAX_COUNT = 200;
    private static final int MAX_DISTANCE = 1000;
    private static final int MAX_MINUTES = 24 * 60;
    private static final int MAX_HEALTH = 500;
    private static final int MAX_DAMAGE = 40;
    private static final int MAX_SQUAD = 10;
    private static final int MAX_STACK = 64;

    /** The checked chunks around an impact are loaded that far. */
    private static final int MAX_RADIUS = 12;

    /**
     * What monsters are like on one planet.
     *
     * @param chance in percent each minute for each player, by day near the station
     * @param zoneDistance they never appear closer to a protected zone, nor for players who are closer (blocks)
     * @param farDistance from the middle of the station; further away it is worse
     * @param maxNearPlayer no new ones with this many around
     * @param minSquad raiders with their leader
     * @param maxSquad only at night or far away
     * @param strength of their health and damage in percent
     */
    public record Monsters(
            int chance,
            int zoneDistance,
            int farDistance,
            int maxNearPlayer,
            int maxPerWorld,
            int minSquad,
            int maxSquad,
            int strength) {}

    /** @param damage of one hit (half hearts) */
    public record Strength(double health, double damage, List<Loot> loot) {

        /** The same for a planet where they are weaker. */
        Strength percent(int percent) {
            double share = (double) percent / Loot.CERTAIN;
            return new Strength(this.health * share, this.damage * share, this.loot);
        }
    }

    /**
     * @param chance in percent each minute for each player
     * @param minHerd so many appear together
     */
    public record Animals(int chance, int maxNearPlayer, int minHerd, int maxHerd) {}

    /** @param strength of the weak monsters in percent of the usual ones */
    public record Moon(int maxMonstersNear, int strength) {}

    /** Writes the file if there is none. */
    public static LifeConfig load(Path dataDirectory, Logger logger) {
        JsonObject bundled = JsonFiles.resource(LifeConfig.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            JsonFiles.write(file, bundled, logger);
            return read(bundled, bundled, logger);
        }
        return read(JsonFiles.file(file, logger).orElse(bundled), bundled, logger);
    }

    /** What is missing or wrong is as in the jar. */
    static LifeConfig read(JsonObject json, JsonObject bundled, Logger logger) {
        Section root = new Section("", json, bundled, logger);
        Section monsters = root.section("monsters");
        Map<Planet, Monsters> planets = new EnumMap<>(Planet.class);
        for (Planet planet : Planet.AIRLESS) {
            planets.put(planet, monsters(monsters.section(planet.id())));
        }
        Section kinds = root.section("kinds");
        Map<MonsterKind, Strength> strengths = new EnumMap<>(MonsterKind.class);
        for (MonsterKind kind : MonsterKind.values()) {
            Section one = kinds.section(kind.id());
            strengths.put(
                    kind,
                    new Strength(one.number("health", 1, MAX_HEALTH), one.number("damage", 0, MAX_DAMAGE), one.loot()));
        }
        Section animals = root.section("animals");
        Section verdania = root.section("verdania");
        Section moon = root.section("moon");
        Section meteoroids = root.section("meteoroids");
        return new LifeConfig(
                Map.copyOf(planets),
                monsters.number("lootPerHour", 0, MAX_COUNT),
                Map.copyOf(strengths),
                animals(animals, 2, 3),
                loot(animals, MarsAnimal.values()),
                animals(verdania, 1, 2),
                loot(verdania, VerdaniaAnimal.values()),
                new Moon(moon.number("maxMonstersNear", 0, MAX_COUNT), moon.number("strengthPercent", 10, 100)),
                new MeteorWeather(
                        meteoroids.number("everyMinutes", 1, MAX_MINUTES),
                        MeteorPower.heavy(
                                meteoroids.number("damage", 0, MAX_DAMAGE),
                                meteoroids.number("radius", 2, MAX_RADIUS))),
                new MeteorShowers.Plan(
                        meteoroids.number("showerEveryMinutes", 1, MAX_MINUTES),
                        meteoroids.number("showerRocks", 1, MAX_COUNT)));
    }

    private static Animals animals(Section planet, int minHerd, int maxHerd) {
        return new Animals(
                planet.number("chancePerMinute", 0, Loot.CERTAIN),
                planet.number("maxNearPlayer", 0, MAX_COUNT),
                minHerd,
                maxHerd);
    }

    private static <A extends PlanetAnimal> Map<A, List<Loot>> loot(Section planet, A[] animals) {
        return Arrays.stream(animals)
                .collect(Collectors.toUnmodifiableMap(
                        Function.identity(),
                        animal -> planet.section(animal.id()).loot()));
    }

    private static Monsters monsters(Section planet) {
        int minSquad = planet.number("minSquad", 1, MAX_SQUAD);
        return new Monsters(
                planet.number("chancePerMinute", 0, Loot.CERTAIN),
                planet.number("zoneDistance", 16, MAX_DISTANCE),
                planet.number("farDistance", 0, 10 * MAX_DISTANCE),
                planet.number("maxNearPlayer", 0, MAX_COUNT),
                planet.number("maxPerWorld", 0, MAX_COUNT),
                minSquad,
                Math.max(minSquad, planet.number("maxSquad", 1, MAX_SQUAD)),
                planet.number("strengthPercent", 10, 300));
    }

    /**
     * One part of the file.
     *
     * @param path where it is, for messages
     */
    private record Section(String path, JsonObject json, JsonObject bundled, Logger logger) {

        Section section(String name) {
            JsonObject own = this.json.get(name) instanceof JsonObject section ? section : new JsonObject();
            return new Section(this.path + name + ".", own, this.bundled.getAsJsonObject(name), this.logger);
        }

        int number(String key, int min, int max) {
            int usual = this.bundled.get(key).getAsInt();
            JsonElement written = this.json.get(key);
            if (written == null) return usual;
            Optional<Integer> number = whole(written).filter(value -> value >= min && value <= max);
            if (number.isEmpty()) warn(key, "it has to be between " + min + " and " + max + ", " + usual + " is used");
            return number.orElse(usual);
        }

        /** An empty list is fine: then nothing is left. */
        List<Loot> loot() {
            JsonElement written = this.json.get("loot");
            if (written != null && !(written instanceof JsonArray)) warn("loot", "it has to be a list");
            JsonArray entries = written instanceof JsonArray own ? own : this.bundled.getAsJsonArray("loot");
            List<Loot> loot = new ArrayList<>();
            for (JsonElement entry : entries) {
                read(entry).ifPresentOrElse(loot::add, () -> warn("loot", "an entry is skipped"));
            }
            return List.copyOf(loot);
        }

        private static Optional<Loot> read(JsonElement entry) {
            if (!(entry instanceof JsonObject loot) || !(loot.get("item") instanceof JsonElement name)) {
                return Optional.empty();
            }
            Material item = name.isJsonPrimitive() ? Material.matchMaterial(name.getAsString()) : null;
            int min = whole(loot.get("min")).orElse(1);
            int max = whole(loot.get("max")).orElse(min);
            int chance = whole(loot.get("chance")).orElse(Loot.CERTAIN);
            boolean isRight =
                    item != null && min >= 1 && max >= min && max <= MAX_STACK && chance >= 0 && chance <= Loot.CERTAIN;
            return isRight ? Optional.of(new Loot(item, min, max, chance)) : Optional.empty();
        }

        private static Optional<Integer> whole(JsonElement written) {
            if (written == null) return Optional.empty();
            try {
                return Optional.of(written.getAsBigDecimal().intValueExact());
            } catch (NumberFormatException
                    | ArithmeticException
                    | IllegalStateException
                    | UnsupportedOperationException problem) {
                // No whole number, the caller tells where
                return Optional.empty();
            }
        }

        private void warn(String key, String problem) {
            this.logger.warning("Mistake in \"" + this.path + key + "\" in " + FILE_NAME + ": " + problem);
        }
    }
}
