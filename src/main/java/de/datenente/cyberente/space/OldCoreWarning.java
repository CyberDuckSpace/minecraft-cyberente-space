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

import de.datenente.cyberente.updater.Version;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;

/**
 * CyberEnte-Core says in the log which plugins are too old for each other, with the versions each of them has in
 * {@link #FILE}. A core from before that cannot, so here this plugin does it. It only warns and starts anyway.
 */
final class OldCoreWarning {

    /** In the jar, filled in by the build: names of plugins with the oldest version that works. The core knows this name. */
    static final String FILE = "cyberente-versions.properties";

    private OldCoreWarning() {}

    /** Uses only what the core has had for long. */
    static void warn(Plugin plugin, Plugin core) {
        Logger logger = plugin.getLogger();
        try (InputStream known = core.getResource(FILE);
                InputStream own = plugin.getResource(FILE)) {
            if (known != null || own == null) return;
            Properties needs = new Properties();
            needs.load(own);
            for (String name : needs.stringPropertyNames()) {
                Plugin other = plugin.getServer().getPluginManager().getPlugin(name);
                if (other == null) continue;
                String version = other.getPluginMeta().getVersion();
                String oldest = needs.getProperty(name);
                if (isOlder(version, oldest)) {
                    logger.warning(name + " " + version + " is too old: " + plugin.getName() + " "
                            + plugin.getPluginMeta().getVersion() + " needs " + name + " " + oldest
                            + " or newer. Starting anyway, errors can follow until it is updated.");
                }
            }
        } catch (IOException | IllegalArgumentException ex) {
            logger.log(Level.WARNING, "Could not read " + FILE, ex);
        }
    }

    /** Versions that cannot be read are not compared. */
    private static boolean isOlder(String version, String oldest) {
        Optional<Version> needed = Version.parse(oldest);
        return needed.isPresent()
                && Version.parse(version).filter(needed.get()::isNewerThan).isPresent();
    }
}
