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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.updater.Version;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class OldCoreWarningTest {

    private static final String CORE = "CyberEnte-Core";

    private final Logger logger = mock();
    private final Plugin plugin = plugin("CyberEnte-Space", "9.1.0", CORE + "=7.1.0\nMissing=1.0.0\n");

    private void warn(Plugin core) {
        when(this.plugin.getLogger()).thenReturn(this.logger);
        when(this.plugin.getServer().getPluginManager().getPlugin(CORE)).thenReturn(core);
        when(this.plugin.getServer().getPluginManager().getPlugin("Missing")).thenReturn(null);
        OldCoreWarning.warn(this.plugin, core);
    }

    @Test
    void anOldCoreIsNamedWithTheVersionItNeeds() {
        warn(plugin(CORE, "7.0.0", null));
        verify(this.logger)
                .warning("CyberEnte-Core 7.0.0 is too old: CyberEnte-Space 9.1.0 needs CyberEnte-Core 7.1.0 or newer."
                        + " Starting anyway, errors can follow until it is updated.");
        verifyNoMoreInteractions(this.logger);
    }

    @Test
    void aCoreThatFitsIsNoProblem() {
        warn(plugin(CORE, "7.1.0", null));
        verifyNoInteractions(this.logger);
    }

    @Test
    void aCoreThatKnowsTheFilesWarnsItself() {
        warn(plugin(CORE, "7.0.0", ""));
        verifyNoInteractions(this.logger);
    }

    @Test
    void theBuildFillsInTheVersions() throws IOException {
        Properties needs = new Properties();
        try (InputStream file = OldCoreWarning.class.getResourceAsStream("/" + OldCoreWarning.FILE)) {
            needs.load(file);
        }
        assertEquals(Set.of("CyberEnte-Core", "CyberEnte"), needs.stringPropertyNames());
        needs.values()
                .forEach(version -> assertTrue(Version.parse((String) version).isPresent(), version.toString()));
    }

    private static Plugin plugin(String name, String version, @Nullable String needs) {
        Plugin plugin = mock(RETURNS_DEEP_STUBS);
        when(plugin.getName()).thenReturn(name);
        when(plugin.getPluginMeta().getVersion()).thenReturn(version);
        when(plugin.getResource(OldCoreWarning.FILE))
                .thenReturn(needs == null ? null : new ByteArrayInputStream(needs.getBytes(StandardCharsets.UTF_8)));
        return plugin;
    }
}
