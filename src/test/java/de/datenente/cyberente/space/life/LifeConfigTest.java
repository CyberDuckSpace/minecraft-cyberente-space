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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.meteor.MeteorPower;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LifeConfigTest {

    private static final Logger LOGGER = Logger.getLogger(LifeConfigTest.class.getName());

    @TempDir
    Path folder;

    private static LifeConfig read(String json) {
        JsonObject bundled = JsonFiles.resource(LifeConfig.class, LifeConfig.FILE_NAME, LOGGER)
                .orElseThrow();
        return LifeConfig.read(JsonParser.parseString(json).getAsJsonObject(), bundled, LOGGER);
    }

    @Test
    void theFileIsWrittenAndRead() {
        LifeConfig written = LifeConfig.load(this.folder, LOGGER);
        assertTrue(Files.exists(this.folder.resolve(LifeConfig.FILE_NAME)));
        assertEquals(written, LifeConfig.load(this.folder, LOGGER));
        for (MonsterKind kind : MonsterKind.values()) {
            assertFalse(written.kinds().get(kind).loot().isEmpty(), kind.id());
        }
        assertTrue(written.weather().power().damage() > MeteorPower.LIGHT.damage());
    }

    @Test
    void theMoonIsTheQuieterPlace() {
        LifeConfig config = read("{}");
        LifeConfig.Monsters mars = config.monsters().get(Planet.MARS);
        LifeConfig.Monsters moon = config.monsters().get(Planet.MOON);
        assertTrue(moon.chance() * 5 < mars.chance(), "rare");
        assertTrue(moon.maxSquad() <= mars.minSquad(), "small");
        assertTrue(moon.strength() < mars.strength(), "weak");
        // The herds of the rescue mission stand up to 110 blocks from the middle of the station
        assertTrue(moon.zoneDistance() >= 110, "far away");
        LifeConfig.Strength raider = config.kinds().get(MonsterKind.RAIDER);
        assertEquals(raider.health() * 0.6, raider.percent(60).health(), 1e-9);
    }

    /** Nobody hunts what is rare: the animals of Verdania leave nothing special. */
    @Test
    void theAnimalsOfVerdaniaAreRare() {
        LifeConfig config = read("{\"verdania\": {\"maxNearPlayer\": 3}}");
        assertEquals(3, config.verdania().maxNearPlayer());
        assertTrue(config.verdania().chance() <= config.animals().chance());
        assertTrue(config.verdania().maxHerd() < config.animals().maxHerd());
        for (VerdaniaAnimal animal : VerdaniaAnimal.values()) {
            assertEquals(List.of(), config.verdaniaLoot().get(animal), animal.id());
        }
    }

    @Test
    void mistakesAreAsInTheJar() {
        LifeConfig usual = read("{}");
        LifeConfig broken = read("""
                {"monsters": {"mars": {"maxNearPlayer": -1, "minSquad": 9, "maxSquad": "x"}, "moon": 3},
                 "kinds": {"raider": {"health": 1.5, "damage": 2, "loot": "none"}}}
                """);
        LifeConfig.Monsters mars = broken.monsters().get(Planet.MARS);
        assertEquals(usual.monsters().get(Planet.MARS).maxNearPlayer(), mars.maxNearPlayer());
        assertEquals(9, mars.maxSquad(), "never smaller than the smallest");
        assertEquals(usual.monsters().get(Planet.MOON), broken.monsters().get(Planet.MOON));
        LifeConfig.Strength raider = broken.kinds().get(MonsterKind.RAIDER);
        assertEquals(usual.kinds().get(MonsterKind.RAIDER).health(), raider.health());
        assertEquals(2, raider.damage());
        assertEquals(usual.kinds().get(MonsterKind.RAIDER).loot(), raider.loot());
    }

    /** Files from before the usual monsters were on the night side say how weak they are. */
    @Test
    void anOldFileKeepsItsLimitOnTheMoon() {
        assertEquals(
                7,
                read("{\"moon\": {\"maxMonstersNear\": 7, \"strengthPercent\": 50}}")
                        .moonMonstersNear());
        assertEquals(3, read("{\"moon\": {\"strengthPercent\": 50}}").moonMonstersNear());
    }

    @Test
    void wrongLootIsSkipped() {
        LifeConfig config = read("""
                {"kinds": {"boulder": {"loot": [{"item": "quartz"}, {"item": "nothing"}, {"item": "string", "min": 3, "max": 1}, 5]},
                           "raider": {"loot": []}}}
                """);
        assertEquals(
                List.of(new Loot(Material.QUARTZ, 1, 1, 100)),
                config.kinds().get(MonsterKind.BOULDER).loot());
        assertEquals(List.of(), config.kinds().get(MonsterKind.RAIDER).loot());
    }
}
