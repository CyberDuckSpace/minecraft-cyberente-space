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
package de.datenente.cyberente.space.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.npc.PackPictures.Picture;
import de.datenente.cyberente.updater.Version;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class PackPicturesTest {

    private static final Component TEXT = Component.text("Lager");
    private static final Picture PICTURE = new Picture("symbol/tools", Version.of(7, 2, 0), Material.CHEST);

    private final Player withPack = mock();
    private final Player without = mock();
    private final Player onBedrock = mock();
    private final AtomicReference<Version> pack = new AtomicReference<>(Version.of(7, 2, 0));

    private final PackPictures pictures = new PackPictures(
            new NpcViewers(player -> player == this.onBedrock, player -> player == this.withPack, player -> false),
            since -> this.pack.get().compareTo(since) >= 0,
            (player, since) -> true);

    /** Everybody else would see a missing picture, and Bedrock the name of it. */
    @Test
    void onlyWithThePackTextsHaveAPicture() {
        assertNotEquals(TEXT, this.pictures.text(this.withPack, PICTURE, TEXT));
        assertEquals(TEXT, this.pictures.text(this.without, PICTURE, TEXT));
        assertEquals(TEXT, this.pictures.text(this.onBedrock, PICTURE, TEXT));
        this.pack.set(Version.of(7, 1, 0));
        assertEquals(TEXT, this.pictures.text(this.withPack, PICTURE, TEXT));
    }

    @Test
    void withoutThePackTheButtonHasAnItemOfTheGame() {
        assertEquals(Material.CHEST, this.pictures.icon(this.without, PICTURE).type());
    }
}
