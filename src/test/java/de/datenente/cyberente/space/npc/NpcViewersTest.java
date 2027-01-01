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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.Arrays;
import java.util.List;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class NpcViewersTest {

    private static final Player PLAYER = mock();

    private static boolean seesSkin(boolean bedrock, boolean pack) {
        return new NpcViewers(player -> bedrock, player -> pack, player -> false).seesSkin(PLAYER);
    }

    /** Core counts Bedrock players as players with the pack, but Geyser does not show skins of the Java pack. */
    @Test
    void onlyJavaPlayersWithThePackSeeTheSkin() {
        assertTrue(seesSkin(false, true));
        assertFalse(seesSkin(false, false));
        assertFalse(seesSkin(true, true));
        assertFalse(seesSkin(true, false));
    }

    /** The files are in the resource pack: other names there would show a missing texture. */
    @Test
    void theSkinsAreCalledAsInThePack() {
        assertEquals(
                List.of(
                        "cyberente:entity/npc/luna",
                        "cyberente:entity/npc/ares",
                        "cyberente:entity/npc/gaia",
                        "cyberente:entity/npc/silva",
                        "cyberente:entity/npc/orion",
                        "cyberente:entity/npc/nova",
                        "cyberente:entity/npc/vega",
                        "cyberente:entity/npc/iris",
                        "cyberente:entity/npc/felix",
                        "cyberente:entity/npc/tilda",
                        "cyberente:entity/npc/turbo",
                        "cyberente:entity/npc/prisoner"),
                Arrays.stream(NpcSkin.values())
                        .map(skin -> skin.texture().asString())
                        .toList());
    }

    @Test
    void everyFigureKnowsItsPerson() {
        assertEquals("nova", StationNpcs.idOf("nova"));
        assertEquals("nova", StationNpcs.idOf("nova@station"));
        assertEquals("nova", StationNpcs.idOf("nova@pack"));
    }
}
