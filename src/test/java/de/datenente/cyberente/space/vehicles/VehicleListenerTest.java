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
import de.datenente.cyberente.platform.ResourcePackPlayers;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

class VehicleListenerTest {

    static final Logger LOGGER = Logger.getLogger(VehicleListenerTest.class.getName());

    boolean enabled = true;
    final WorldsConfig worlds = mock(WorldsConfig.class);
    final PersistentDataContainer data = mock(PersistentDataContainer.class);
    final Player player = mock(Player.class);
    final VehicleListener listener = new VehicleListener(
            mock(Plugin.class),
            mock(ServerPlatform.class),
            mock(TaskScheduler.class),
            new BedrockPlayers(LOGGER),
            TestMessages.bundled(),
            new CarSettings(0.6, 0.15, 0.08, Map.of(), Map.of("rover", 100 / Car.BLOCKS_PER_TICK_TO_KMH), Map.of()),
            CarModels.bundled(LOGGER),
            this.worlds,
            new ResourcePackPlayers(new BedrockPlayers(LOGGER)),
            () -> this.enabled);

    @Test
    void switchedOffCarsCannotBeUsed() {
        this.enabled = false;
        this.listener.spawnCar(this.player);
        verify(this.player).sendMessage(any(Component.class));
        verify(this.player, never()).isInsideVehicle();
    }

    VehicleListenerTest() {
        when(this.player.getPersistentDataContainer()).thenReturn(this.data);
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

    /** The choices made while the car was part of CyberEnte. */
    @Test
    void choicesFromCyberEnteStayValid() {
        stored("car_color", "light_blue");
        stored("car_model", "van");
        stored("car_horn", "boat");

        assertEquals("light_blue", this.listener.colorOf(this.player));
        assertEquals("van", this.listener.modelOf(this.player).id());
        assertEquals(HornKind.BOAT, this.listener.hornOf(this.player));
    }

    @Test
    void newChoicesGoToTheSameKeys() {
        this.listener.setColor(this.player, "pink");
        this.listener.setHorn(this.player, HornKind.BELL);
        assertFalse(this.listener.setModel(this.player, this.listener.models().orDefault("sedan")));

        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_color")), any(), eq("pink"));
        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_horn")), any(), eq("bell"));
        verify(this.data).set(eq(new NamespacedKey("cyberente", "car_model")), any(), eq("sedan"));
    }

    @Test
    void withoutOrWithUnknownChoicesTheDefaultsCount() {
        assertEquals("red", this.listener.colorOf(this.player));
        assertEquals("classic", this.listener.modelOf(this.player).id());
        assertEquals(HornKind.CLASSIC, this.listener.hornOf(this.player));

        stored("car_color", "beige");
        assertEquals("red", this.listener.colorOf(this.player));
    }

    @Test
    void moonMarsAndTheWorldsOfWorldsJsonAreSpaceWorlds() {
        when(this.worlds.isSpaceWorld("station")).thenReturn(true);

        assertTrue(this.listener.isSpaceWorld(world("bukkit_moon", new MoonGenerator())));
        assertTrue(this.listener.isSpaceWorld(world("bukkit_mars", new MarsGenerator())));
        assertTrue(this.listener.isSpaceWorld(world("station", null)));
        assertFalse(this.listener.isSpaceWorld(world("world", null)));
    }

    @Test
    void onlyTheRoverIsFasterInSpace() {
        CarModel rover = this.listener.models().orDefault("rover");
        CarModel van = this.listener.models().orDefault("van");

        World moon = world("moon", new MoonGenerator());
        when(this.player.getWorld()).thenReturn(moon);
        assertEquals(100, this.listener.maxSpeedKmh(this.player, rover));
        assertEquals(43, this.listener.maxSpeedKmh(this.player, van));

        World overworld = world("world", null);
        when(this.player.getWorld()).thenReturn(overworld);
        assertEquals(43, this.listener.maxSpeedKmh(this.player, rover));
    }
}
