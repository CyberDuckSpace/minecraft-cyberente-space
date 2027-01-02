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
package de.datenente.cyberente.space.texts;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * What floats at a place, and whose it is. Saved on the entity that stands there.
 *
 * @param text as it was typed
 */
record TextData(UUID owner, String ownerName, String text, TextColor color) {

    static final int MAX_LENGTH = 120;
    static final int MAX_LINES = 4;

    /** Between two lines, as one cannot type a new one into the window. */
    static final char NEXT_LINE = '|';

    private static final NamespacedKey OWNER = SpaceKeys.of("floating_text_owner");
    private static final NamespacedKey OWNER_NAME = SpaceKeys.of("floating_text_owner_name");
    private static final NamespacedKey TEXT = SpaceKeys.of("floating_text");
    private static final NamespacedKey COLOR = SpaceKeys.of("floating_text_color");

    /** Empty for every other entity. */
    static Optional<TextData> read(Entity entity) {
        PersistentDataContainer data = entity.getPersistentDataContainer();
        String owner = data.get(OWNER, PersistentDataType.STRING);
        String text = data.get(TEXT, PersistentDataType.STRING);
        if (owner == null || text == null) return Optional.empty();
        return Optional.of(new TextData(
                UUID.fromString(owner),
                data.getOrDefault(OWNER_NAME, PersistentDataType.STRING, ""),
                text,
                TextColor.of(data.getOrDefault(COLOR, PersistentDataType.STRING, ""))));
    }

    void write(Entity entity) {
        PersistentDataContainer data = entity.getPersistentDataContainer();
        data.set(OWNER, PersistentDataType.STRING, this.owner.toString());
        data.set(OWNER_NAME, PersistentDataType.STRING, this.ownerName);
        data.set(TEXT, PersistentDataType.STRING, this.text);
        data.set(COLOR, PersistentDataType.STRING, this.color.id());
    }

    /** @param typed by a player: only its letters count, no formats */
    TextData with(String typed, TextColor color) {
        String text = typed.codePoints()
                .filter(letter -> !Character.isISOControl(letter) && letter != '\u00A7')
                .limit(MAX_LENGTH)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .strip();
        return new TextData(this.owner, this.ownerName, text, color);
    }

    boolean isEmpty() {
        return lines().isBlank();
    }

    Component shown() {
        return Component.text(lines(), this.color.color());
    }

    private String lines() {
        return Arrays.stream(this.text.split("\\" + NEXT_LINE))
                .map(String::strip)
                .limit(MAX_LINES)
                .collect(Collectors.joining("\n"));
    }
}
