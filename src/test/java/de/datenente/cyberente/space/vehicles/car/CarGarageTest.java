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
package de.datenente.cyberente.space.vehicles.car;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.vehicles.SpaceWorlds;
import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.space.vehicles.model.CarModelsTest;
import de.datenente.cyberente.space.vehicles.model.CarView;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class CarGarageTest {

    static final Logger LOGGER = Logger.getLogger(CarGarageTest.class.getName());

    boolean cars = true;
    boolean boats = true;
    boolean pack;
    final CarModels models = CarModels.bundled(LOGGER);
    final WorldsConfig worlds = mock(WorldsConfig.class);
    final SpaceWorlds spaceWorlds = new SpaceWorlds(this.worlds);
    final PersistentDataContainer data = mock(PersistentDataContainer.class);
    final PlayerInventory inventory = mock(PlayerInventory.class);
    final Player player = mock(Player.class);
    final CarViewers viewers = new CarViewers(new BedrockPlayers(LOGGER), viewer -> this.pack);
    final CarTag tag = new CarTag(this.models);
    final CarGarage garage = new CarGarage(this.models, new CarItem(TestMessages.bundled(), this.tag), this::isAllowed);

    boolean isAllowed(CarModel model) {
        return model.isBoat() ? this.boats : this.cars;
    }

    CarGarageTest() {
        when(this.player.getPersistentDataContainer()).thenReturn(this.data);
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getUniqueId()).thenReturn(new UUID(0x4000, 1));
        when(this.player.getListeningPluginChannels()).thenReturn(Set.of());
    }

    static World world(String name, ChunkGenerator generator) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        when(world.getGenerator()).thenReturn(generator);
        return world;
    }

    void stored(String key, String value) {
        when(this.data.get(new NamespacedKey("cyberente", key), PersistentDataType.STRING))
                .thenReturn(value);
    }

    /** Each kind has its own switch. */
    @Test
    void onlyKindsThatAreOnAreThere() {
        this.cars = false;
        assertTrue(this.garage.isEnabled());
        assertTrue(this.garage.models().stream().allMatch(CarModel::isBoat));
        this.boats = false;
        assertFalse(this.garage.isEnabled());
        this.cars = true;
        assertTrue(this.garage.models().stream().noneMatch(CarModel::isBoat));
    }

    /** What was saved while the car was part of CyberEnte. */
    @Test
    void savedCarsStayValid() {
        stored("car_color", "light_blue");
        stored("car_model", "van");
        stored("car_horn", "boat");
        assertEquals(new CarData(this.models.orDefault("van"), "light_blue", HornKind.BOAT), this.tag.read(this.data));
        assertTrue(this.tag.read(this.data).hasOwnHorn());
    }

    @Test
    void withoutOrWithUnknownValuesTheDefaultsCount() {
        CarData standard = new CarData(this.models.orDefault("classic"), "red", HornKind.CLASSIC);
        assertEquals(standard, this.tag.read(this.data));

        stored("car_color", "beige");
        stored("car_model", "tank");
        stored("car_horn", "flute");
        assertEquals(standard, this.tag.read(this.data));
        assertFalse(standard.hasOwnHorn());
    }

    @Test
    void theOwnerIsReadableAndBrokenOnesAreNobody() {
        assertNull(this.tag.owner(this.data));
        stored("car_owner", new UUID(0x4000, 1).toString());
        assertEquals(new UUID(0x4000, 1), this.tag.owner(this.data));
        stored("car_owner", "me");
        assertNull(this.tag.owner(this.data));
    }

    @Test
    void moonMarsAndTheWorldsOfWorldsJsonAreSpaceWorlds() {
        when(this.worlds.isSpaceWorld("station")).thenReturn(true);

        assertTrue(this.spaceWorlds.test(world("bukkit_moon", new MoonGenerator())));
        assertTrue(this.spaceWorlds.test(world("bukkit_mars", new MarsGenerator())));
        assertTrue(this.spaceWorlds.test(world("station", null)));
        assertFalse(this.spaceWorlds.test(world("world", null)));
    }

    @Test
    void everybodySeesTheBestLookTheirClientCanShow() {
        assertEquals(CarView.BLOCKS, this.viewers.viewOf(this.player));
        this.pack = true;
        assertEquals(CarView.PACK, this.viewers.viewOf(this.player));
        when(this.player.getListeningPluginChannels()).thenReturn(Set.of("minecraft:brand", "cyberente:cars"));
        assertEquals(CarView.MOD, this.viewers.viewOf(this.player));
    }

    /** Blocks are better than a model that is missing. */
    @Test
    void withAnOlderPackANewModelIsOfBlocks() {
        this.pack = true;
        CarModel duck = CarModelsTest.MODELS.get("duckboat").orElseThrow();
        CarModel car = CarModelsTest.MODELS.orDefault("sports");
        assertEquals(CarView.BLOCKS, this.viewers.viewOf(this.player, duck));
        assertEquals(CarView.PACK, this.viewers.viewOf(this.player, car));
        CarViewers newer = new CarViewers(new BedrockPlayers(LOGGER), viewer -> this.pack, since -> true);
        assertEquals(CarView.PACK, newer.viewOf(this.player, duck));
    }
}
