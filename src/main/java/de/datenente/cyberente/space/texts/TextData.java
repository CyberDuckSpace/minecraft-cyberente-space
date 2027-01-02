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
import de.datenente.cyberente.space.labels.WallText;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * What floats at a place, and whose it is. Saved on the entity that stands there.
 *
 * @param text as it was typed
 * @param wall to where it looks from the wall behind it; without one it floats and turns to everybody
 */
record TextData(
        UUID owner,
        String ownerName,
        String text,
        TextColor color,
        TextSize size,
        @Nullable BlockFace wall) {

    static final int MAX_LENGTH = 120;
    static final int MAX_LINES = 4;

    /** Between two lines, as one cannot type a new one into the window. */
    static final char NEXT_LINE = '|';

    private static final NamespacedKey OWNER = SpaceKeys.of("floating_text_owner");
    private static final NamespacedKey OWNER_NAME = SpaceKeys.of("floating_text_owner_name");
    private static final NamespacedKey TEXT = SpaceKeys.of("floating_text");
    private static final NamespacedKey COLOR = SpaceKeys.of("floating_text_color");

    // Since Space 3.4; an older version does not know them and lets the text float
    private static final NamespacedKey SIZE = SpaceKeys.of("floating_text_size");
    private static final NamespacedKey WALL = SpaceKeys.of("floating_text_wall");

    private static final List<BlockFace> WALLS =
            List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    /** As the game has it without another setting. */
    private static final int LINE_WIDTH = 200;

    private static final float LEAST_CLICK_HEIGHT = 0.6F;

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
                TextColor.of(data.getOrDefault(COLOR, PersistentDataType.STRING, "")),
                TextSize.of(data.getOrDefault(SIZE, PersistentDataType.STRING, "")),
                wall(data.getOrDefault(WALL, PersistentDataType.STRING, ""))));
    }

    void write(Entity entity) {
        PersistentDataContainer data = entity.getPersistentDataContainer();
        data.set(OWNER, PersistentDataType.STRING, this.owner.toString());
        data.set(OWNER_NAME, PersistentDataType.STRING, this.ownerName);
        data.set(TEXT, PersistentDataType.STRING, this.text);
        data.set(COLOR, PersistentDataType.STRING, this.color.id());
        data.set(SIZE, PersistentDataType.STRING, this.size.id());
        if (this.wall != null) data.set(WALL, PersistentDataType.STRING, this.wall.name());
    }

    static @Nullable BlockFace wall(String name) {
        return WALLS.stream()
                .filter(face -> face.name().equals(name))
                .findFirst()
                .orElse(null);
    }

    /** @param typed by a player: only its letters count, no formats */
    TextData with(String typed, TextColor color, TextSize size) {
        String text = typed.codePoints()
                .filter(letter -> !Character.isISOControl(letter) && letter != '\u00A7')
                .limit(MAX_LENGTH)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .strip();
        return new TextData(this.owner, this.ownerName, text, color, size, this.wall);
    }

    boolean isEmpty() {
        return lines().isBlank();
    }

    Component shown() {
        return Component.text(lines(), this.color.color());
    }

    /** Of the place that takes the clicks; at a wall it does not reach through it. */
    float clickWidth() {
        return this.wall == null ? this.size.clickWidth() : Math.min(1, this.size.clickWidth());
    }

    /** As high as the text. */
    float clickHeight() {
        double height = WallText.Size.of(shown(), LINE_WIDTH).height() * this.size.scale();
        return Math.max(LEAST_CLICK_HEIGHT, (float) height);
    }

    private String lines() {
        return Arrays.stream(this.text.split("\\" + NEXT_LINE))
                .map(String::strip)
                .limit(MAX_LINES)
                .collect(Collectors.joining("\n"));
    }
}
