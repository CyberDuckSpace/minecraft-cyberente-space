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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lucky.LuckyOutcomes;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.town.goods.TownGood;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import de.datenente.cyberente.space.vehicles.CarColors;
import de.datenente.cyberente.space.vehicles.CarModels;
import de.datenente.cyberente.space.vehicles.ShipDestinations;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

class MessagesTest {

    /** String literals that look like message keys. */
    static final Pattern KEY_LITERAL = Pattern.compile("\"([a-z][a-z0-9-]*(?:\\.[a-z0-9-]+)+)\"");

    static boolean isKeyLiteral(String literal) {
        // Permissions and file names look the same
        return !literal.startsWith("cyberente.")
                && !literal.endsWith(".json")
                && !literal.endsWith(".properties")
                && !literal.endsWith(".txt")
                && !literal.endsWith(".mcmeta");
    }

    static Set<String> usedKeys() throws IOException {
        Set<String> keys = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : (Iterable<Path>) files::iterator) {
                if (!file.toString().endsWith(".java")) continue;
                Matcher matcher = KEY_LITERAL.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    if (isKeyLiteral(matcher.group(1))) keys.add(matcher.group(1));
                }
            }
        }
        // Keys that are put together in code
        for (SuitPiece piece : SuitPiece.values()) keys.add("suit.item." + piece.id());
        for (Feature space : List.of(
                Feature.SPACE_STATION, Feature.MOON, Feature.MARS, Feature.EARTH, Feature.END, Feature.VERDANIA)) {
            keys.add(ShipDestinations.nameKey(space));
        }
        for (Planet planet : Planet.values()) {
            keys.add(planet.stationKey());
            keys.add(OfficialBase.aboutKey(OfficialBase.Kind.MAIN, planet));
        }
        // Side bases are only built there
        for (Planet planet : Planet.AIRLESS) keys.add(OfficialBase.aboutKey(OfficialBase.Kind.SIDE, planet));
        keys.add("base.about.quakenburg");
        for (Townsfolk who : Townsfolk.values()) keys.addAll(List.of(who.nameKey(), who.linesKey()));
        CarColors.NAMES.forEach(color -> keys.add("menu.color." + color));
        CarModels.bundled(Logger.getLogger(MessagesTest.class.getName()))
                .ids()
                .forEach(id -> keys.add(VehicleCommand.MODEL_NAME_PREFIX + id));
        LuckyOutcomes.all().forEach(outcome -> keys.add(outcome.textKey()));
        for (TownGood good : TownGood.values()) {
            keys.add(good.nameKey());
            keys.add(good.loreKey());
        }
        for (Invention invention : Invention.values()) {
            keys.add(invention.nameKey());
            keys.add(invention.loreKey());
        }
        return keys;
    }

    /** The keys in the jar of the core. */
    static Set<String> coreKeys() throws IOException {
        URL jar = CyberEnteCore.class.getProtectionDomain().getCodeSource().getLocation();
        try (InputStream texts =
                URI.create("jar:" + jar + "!/storage/messages.json").toURL().openStream()) {
            return JsonParser.parseReader(new InputStreamReader(texts, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .keySet();
        }
    }

    @Test
    void everyUsedKeyExistsAndEveryKeyIsUsed() throws IOException {
        Set<String> own = usedKeys();
        own.removeAll(coreKeys());
        assertEquals(own, new TreeSet<>(TestMessages.bundled().keys()));
    }

    @Test
    void textsAreValidMiniMessage() {
        Messages messages = TestMessages.bundled();
        MiniMessage strict = MiniMessage.builder().strict(true).build();
        for (String key : messages.keys()) {
            // Command usages are plain text, shown as placeholder values
            if (key.startsWith("command.") && key.endsWith(".usage")) continue;
            for (String line : messages.rawLines(key)) {
                String text = line.replaceAll("\\{\\d}", "x").replaceAll("%[a-z]+%", "x");
                assertDoesNotThrow(() -> strict.deserialize(text), key);
            }
        }
    }
}
