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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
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
    final CarServices services = new CarServices(
            mock(Plugin.class),
            mock(ServerPlatform.class),
            mock(TaskScheduler.class),
            this.viewers,
            TestMessages.bundled(),
            new CarSettings(0.6, 0.15, 0.08, Map.of(), Map.of("rover", 100 / Car.BLOCKS_PER_TICK_TO_KMH), Map.of(), 8),
            new VehicleServices(
                    this.viewers,
                    TestMessages.bundled(),
                    new VehicleWords(),
                    new HornSpeaker(viewer -> this.pack),
                    ControlChoice.USUAL,
                    mock(VehicleBar.class),
                    driver -> {},
                    driver -> {}),
            new CarTag(this.models),
            new ParkingSpace(root -> Optional.empty()),
            this.spaceWorlds);
    final CarItem item = new CarItem(TestMessages.bundled(), this.services.tag());
    final CarGarage garage = new CarGarage(this.services, this.models, this.item, this::isAllowed);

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

    @Test
    void switchedOffNobodyGetsACar() {
        this.cars = false;
        this.boats = false;
        this.garage.fetch(this.player);
        verify(this.player).sendMessage(any(Component.class));
        verify(this.inventory, never()).addItem(any());
    }

    @Test
    void aFullInventoryGetsNoCar() {
        when(this.inventory.firstEmpty()).thenReturn(-1);
        this.garage.fetch(this.player);
        verify(this.player).sendMessage(any(Component.class));
        verify(this.inventory, never()).addItem(any());
    }

    /** Each kind has its own switch. */
    @Test
    void onlyKindsThatAreOnCanBeChosen() {
        stored("car_model", "van");
        this.cars = false;
        assertTrue(this.garage.isEnabled());
        assertTrue(this.garage.models().stream().allMatch(CarModel::isBoat));
        assertTrue(this.garage.chosenBy(this.player).model().isBoat(), "not the van");
        this.cars = true;
        assertEquals("van", this.garage.chosenBy(this.player).model().id());
        this.boats = false;
        assertTrue(this.garage.models().stream().noneMatch(CarModel::isBoat));
    }

    /** The choices made while the car was part of CyberEnte. */
    @Test
    void choicesFromCyberEnteStayValid() {
        stored("car_color", "light_blue");
        stored("car_model", "van");
        stored("car_horn", "boat");

        assertEquals(
                new CarData(this.models.orDefault("van"), "light_blue", HornKind.BOAT),
                this.garage.chosenBy(this.player));
    }

    @Test
    void newChoicesGoToTheSameKeys() {
        this.garage.setColor(this.player, "pink");
        this.garage.setHorn(this.player, HornKind.BELL);
        this.garage.setModel(this.player, this.models.orDefault("sedan"));

        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_color")), any(), eq("pink"));
        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_horn")), any(), eq("bell"));
        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_model")), any(), eq("sedan"));
    }

    @Test
    void withoutOrWithUnknownChoicesTheDefaultsCount() {
        CarData standard = new CarData(this.models.orDefault("classic"), "red", HornKind.CLASSIC);
        assertEquals(standard, this.garage.chosenBy(this.player));

        stored("car_color", "beige");
        stored("car_model", "tank");
        stored("car_horn", "flute");
        assertEquals(standard, this.garage.chosenBy(this.player));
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
    void onlyTheRoverIsFasterInSpace() {
        CarModel rover = this.models.orDefault("rover");
        CarModel van = this.models.orDefault("van");

        World moon = world("moon", new MoonGenerator());
        when(this.player.getWorld()).thenReturn(moon);
        assertEquals(100, this.garage.maxSpeedKmh(this.player, rover));
        assertEquals(43, this.garage.maxSpeedKmh(this.player, van));

        World overworld = world("world", null);
        when(this.player.getWorld()).thenReturn(overworld);
        assertEquals(43, this.garage.maxSpeedKmh(this.player, rover));
    }

    @Test
    void everybodySeesTheBestLookTheirClientCanShow() {
        assertEquals(CarView.BLOCKS, this.viewers.viewOf(this.player));
        this.pack = true;
        assertEquals(CarView.PACK, this.viewers.viewOf(this.player));
        when(this.player.getListeningPluginChannels()).thenReturn(Set.of("minecraft:brand", "cyberente:cars"));
        assertEquals(CarView.MOD, this.viewers.viewOf(this.player));
    }
}
