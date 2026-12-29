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
package de.datenente.cyberente.space.race.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.restart.CriticalWork;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.utils.worlds.CustomWorldCreator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.generator.ChunkGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/** Making and deleting the world needs a server, see RaceChecks. */
class RaceWorldTest {

    @Test
    void takesTheGroupOfTheFirstMoonThatHasOne() {
        Map<String, String> groups = Map.of("second", "space", "third", "other");
        assertEquals(Optional.of("space"), RaceWorld.groupOf(Stream.of("first", "second", "third"), groups::get));
    }

    @Test
    void hasNoGroupIfNoMoonHasOne() {
        assertEquals(Optional.empty(), RaceWorld.groupOf(Stream.of("first", "second"), moon -> null));
    }

    @Test
    void neverTouchesAFolderWithoutTheMark(@TempDir Path level) throws IOException {
        Path folder = level.resolve("dimensions").resolve("minecraft").resolve(RaceWorld.NAME);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("own.txt"), "mine");
        Server server = mock(Server.class);
        when(server.getLevelDirectory()).thenReturn(level);
        ServerPlatform platform = mock(ServerPlatform.class);
        when(platform.supportsWorldManagement()).thenReturn(true);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        when(scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return mock(TaskHandle.class);
        });
        RaceWorld races = new RaceWorld(
                new RaceWorld.Services(
                        Logger.getAnonymousLogger(),
                        scheduler,
                        platform,
                        mock(WorldsConfig.class),
                        new CriticalWork()),
                mock(ChunkGenerator.class));
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
                MockedStatic<CustomWorldCreator> creator = mockStatic(CustomWorldCreator.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);
            races.open();
            creator.verifyNoInteractions();
        }
        assertTrue(races.world().isEmpty());
        assertFalse(Files.exists(folder.resolve(RaceWorld.MARK)));
        assertEquals("mine", Files.readString(folder.resolve("own.txt")));
    }
}
