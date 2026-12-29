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
package de.datenente.cyberente.space.planets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.configuration.mappings.WorldsObject;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.restart.CriticalWork;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.utils.worlds.CustomWorldCreator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/** Worlds are only made when they are switched on, and never where something is already. */
class PlanetWorldsTest {

    @TempDir
    Path folder;

    private final WorldsConfig config = mock();
    private final TaskScheduler scheduler = mock();
    private final ServerPlatform platform = mock();
    private final World moon = mock();
    private final Set<Planet> enabled = EnumSet.noneOf(Planet.class);
    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<CustomWorldCreator> creator;
    private PlanetWorlds worlds;

    @BeforeEach
    void setUp() {
        this.bukkit = mockStatic(Bukkit.class);
        this.creator = mockStatic(CustomWorldCreator.class);
        Server server = mock();
        when(server.getLevelDirectory()).thenReturn(this.folder.resolve("world"));
        this.bukkit.when(Bukkit::getServer).thenReturn(server);
        this.bukkit.when(Bukkit::getWorldContainer).thenReturn(this.folder.toFile());
        when(this.moon.getName()).thenReturn("moon");
        when(this.moon.getGenerator()).thenReturn(mock(MoonGenerator.class));
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.moon));
        this.creator
                .when(() -> CustomWorldCreator.createWorld(anyString(), any(), any()))
                .thenReturn(mock(World.class));
        when(this.platform.supportsWorldManagement()).thenReturn(true);
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> run(call.getArgument(0)));
        when(this.scheduler.runGlobalLater(any(), anyLong())).thenAnswer(call -> run(call.getArgument(0)));
        List<PlanetStation> stations = PlanetPlan.all(this.scheduler).stream()
                .map(plan -> new PlanetStation(Logger.getAnonymousLogger(), this.scheduler, plan, () -> true))
                .toList();
        this.worlds = new PlanetWorlds(
                Logger.getAnonymousLogger(),
                this.scheduler,
                this.platform,
                this.config,
                new CriticalWork(),
                stations,
                this.enabled::contains);
    }

    private static TaskHandle run(Runnable task) {
        task.run();
        return mock(TaskHandle.class);
    }

    @AfterEach
    void tearDown() {
        this.bukkit.close();
        this.creator.close();
    }

    private void isMade(String name, Environment environment, boolean made) {
        this.creator.verify(
                () -> CustomWorldCreator.createWorld(eq(name), eq(environment), any()), made ? times(1) : never());
    }

    @Test
    void switchedOffNothingIsMade() {
        this.worlds.start();
        this.creator.verifyNoInteractions();
        verify(this.config, never()).setWorld(any(), any(), any());
    }

    @Test
    void onlyWhatIsOnIsMadeAndRemembered() {
        this.enabled.addAll(Set.of(Planet.EARTH, Planet.END));
        this.worlds.refresh();
        isMade("earth", Environment.NORMAL, true);
        isMade("nether", Environment.NETHER, false);
        isMade("end", Environment.THE_END, true);
        verify(this.config).setWorld("earth", Environment.NORMAL, "EARTH");
        verify(this.config, never()).addWorldGroup(any(), any());
    }

    @Test
    void theyShareTheInventoryOfTheMoon() {
        when(this.config.getWorldGroupKey("moon")).thenReturn("weltraum");
        this.enabled.add(Planet.END);
        this.worlds.refresh();
        verify(this.config).addWorldGroup("weltraum", "end");
    }

    @Test
    void whatIsThereIsNeverTouched() throws IOException {
        this.enabled.addAll(Set.of(Planet.EARTH, Planet.NETHER, Planet.END));
        Files.createDirectories(this.folder.resolve("world/dimensions/minecraft/earth"));
        this.bukkit.when(() -> Bukkit.getWorld("nether")).thenReturn(mock(World.class));
        when(this.config.getWorld("end")).thenReturn(new WorldsObject.Worlds("NONE", Environment.NORMAL));
        this.worlds.refresh();
        this.creator.verifyNoInteractions();
        verify(this.config, never()).setWorld(any(), any(), any());
    }

    @Test
    void theOwnWorldIsNotMadeAgain() {
        World earth = mock();
        when(earth.getGenerator()).thenReturn(new PlanetGenerator("EARTH"));
        this.bukkit.when(Bukkit::getWorlds).thenReturn(List.of(this.moon, earth));
        this.enabled.add(Planet.EARTH);
        this.worlds.refresh();
        this.creator.verifyNoInteractions();
    }

    @Test
    void foliaCannotDoIt() {
        when(this.platform.supportsWorldManagement()).thenReturn(false);
        this.enabled.add(Planet.EARTH);
        this.worlds.refresh();
        this.creator.verifyNoInteractions();
    }
}
