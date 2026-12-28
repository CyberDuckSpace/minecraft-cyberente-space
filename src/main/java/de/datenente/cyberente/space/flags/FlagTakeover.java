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
package de.datenente.cyberente.space.flags;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * CyberEnte had the flags up to 3.11.6. Takes over from its folder whether they are on, the limits and the own designs.
 * Only once, {@code flag-settings.json} is the sign: what the admin changes here later stays. The originals stay as well.
 * The texts come from CyberEnte itself ({@code MovedTexts}), the placed flags are in the same table as before.
 */
final class FlagTakeover {

    static final String CYBERENTE_FOLDER = "CyberEnte";

    private static final String CONFIG = "config.json";

    /** In the config of CyberEnte: the section with the limits, and the name of the switch. */
    private static final String FLAGS = "flags";

    private final Logger logger;
    private final Path source;
    private final Path target;

    /** @param dataDirectory the folder of this plugin */
    FlagTakeover(Logger logger, Path dataDirectory) {
        this.logger = logger;
        this.source = dataDirectory.resolveSibling(CYBERENTE_FOLDER);
        this.target = dataDirectory;
    }

    /** Call before {@link FlagSettings} and {@link FlagDesigns} are loaded. */
    void run(Features features) {
        Path settings = this.target.resolve(FlagSettings.FILE_NAME);
        if (Files.exists(settings)) return;
        JsonObject old =
                JsonFiles.file(this.source.resolve(CONFIG), this.logger).orElseGet(JsonObject::new);
        copyDesigns();
        boolean on = wasOn(old);
        features.set(Feature.FLAGS, on);
        // Last: after a crash before this all is done again
        JsonFiles.write(settings, old.get(FLAGS) instanceof JsonObject limits ? limits : new JsonObject(), this.logger);
        this.logger.info("Took the flags over from " + this.source + ", they are " + (on ? "on" : "off"));
    }

    /** Before the switches (3.11.1) flags were always on. A new installation knows neither the switch nor the limits. */
    private static boolean wasOn(JsonObject old) {
        JsonElement written = old.get("features") instanceof JsonObject features ? features.get(FLAGS) : null;
        if (written instanceof JsonPrimitive on && on.isBoolean()) return on.getAsBoolean();
        return old.has(FLAGS);
    }

    private void copyDesigns() {
        Path from = this.source.resolve(FlagDesigns.FILE_NAME);
        Path to = this.target.resolve(FlagDesigns.FILE_NAME);
        if (!Files.isRegularFile(from) || Files.exists(to)) return;
        try {
            Files.createDirectories(this.target);
            Files.copy(from, to);
        } catch (IOException ex) {
            this.logger.log(Level.WARNING, "Could not copy " + from + " to " + to + ", please do it by hand", ex);
        }
    }
}
