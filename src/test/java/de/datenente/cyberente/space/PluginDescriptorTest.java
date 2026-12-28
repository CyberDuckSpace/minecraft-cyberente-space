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
package de.datenente.cyberente.space;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.features.SpaceCommand;
import de.datenente.cyberente.space.recipes.RecipesCommand;
import de.datenente.cyberente.space.shop.ShopCommand;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.space.worlds.WorldsCommand;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PluginDescriptorTest {

    @Test
    void pointsToThePluginClassAndNeedsCyberEnte() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/paper-plugin.yml")) {
            assertNotNull(in, "paper-plugin.yml missing");
            YamlConfiguration yml =
                    YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));

            assertEquals(CyberEnteSpace.class.getName(), yml.getString("main"));
            assertEquals(SpaceBootstrap.class.getName(), yml.getString("bootstrapper"));
            // Before the server creates the worlds of bukkit.yml
            assertEquals("STARTUP", yml.getString("load"));
            assertTrue(yml.getBoolean("folia-supported"));
            assertEquals("op", yml.getString("permissions." + SpaceCommand.PERMISSION + ".default"));
            assertEquals("op", yml.getString("permissions." + RecipesCommand.ADMIN_PERMISSION + ".default"));
            assertTrue(yml.getBoolean("permissions." + RecipesCommand.PERMISSION + ".default"));
            assertEquals("op", yml.getString("permissions." + WorldsCommand.PERMISSION + ".default"));
            assertEquals("op", yml.getString("permissions." + WorldsCommand.PERMISSION + ".forcedelete.default"));
            assertEquals("op", yml.getString("permissions." + BuildMode.PERMISSION + ".default"));
            assertTrue(yml.getBoolean("permissions." + BasesCommand.PERMISSION + ".default"));
            assertTrue(yml.getBoolean("permissions." + ShopCommand.PERMISSION + ".default"));
            String dependency = "dependencies.server." + CyberEnte.class.getSimpleName();
            assertEquals("BEFORE", yml.getString(dependency + ".load"));
            assertTrue(yml.getBoolean(dependency + ".required"));
            assertTrue(yml.getBoolean(dependency + ".join-classpath"));
            assertTrue(yml.getBoolean("permissions." + VehicleCommand.PERMISSION + ".default"));
            // As they were in CyberEnte
            assertTrue(yml.getBoolean("permissions.cyberente.flag.default"));
            assertEquals("op", yml.getString("permissions.cyberente.flag.give.default"));
        }
    }
}
