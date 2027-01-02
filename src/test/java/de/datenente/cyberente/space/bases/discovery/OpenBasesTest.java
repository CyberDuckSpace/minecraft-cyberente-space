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
package de.datenente.cyberente.space.bases.discovery;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.waiting.PlayerData;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpenBasesTest {

    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private final World world = mock();
    private long now = 1000;
    private OpenBases bases = new OpenBases(() -> this.now);

    @BeforeEach
    void world() {
        when(this.world.getUID()).thenReturn(new UUID(1, 2));
        PersistentDataContainer container = PlayerData.container(this.data);
        when(this.world.getPersistentDataContainer()).thenReturn(container);
    }

    private OfficialBase base(String id) {
        return new OfficialBase(
                id, Component.text(id), OfficialBase.Kind.SIDE, new Location(this.world, 0, 0, 0), true);
    }

    private void look(boolean isOn, String... usable) {
        for (int i = 0; i < OpenBases.SETTLED; i++) this.bases.look(this.world, isOn, Set.of(usable));
    }

    private boolean isOpen(String id, long firstPlayed) {
        return this.bases.isOpen(base(id), firstPlayed);
    }

    @Test
    void whoWasThereBeforeKeepsWhatHeCouldUse() {
        look(false, "aurora");
        look(true, "aurora");
        // Found by somebody later
        look(true, "aurora", "selene");
        assertTrue(isOpen("aurora", 999));
        assertFalse(isOpen("aurora", 1000), "came afterwards");
        assertFalse(isOpen("aurora", 0), "is here for the first time");
        assertFalse(isOpen("selene", 999));
    }

    @Test
    void itStaysAfterARestart() {
        look(false, "aurora");
        look(true, "aurora");
        this.bases = new OpenBases(() -> this.now);
        this.now = 5000;
        assertFalse(isOpen("aurora", 999), "the world is not loaded");
        this.bases.look(this.world, true, Set.of("selene"));
        assertTrue(isOpen("aurora", 999));
        assertFalse(isOpen("aurora", 2000));
        assertFalse(isOpen("selene", 999));
    }

    /** Also in a world that comes back while it is switched on. */
    @Test
    void aWorldNeedsAMomentUntilEverythingInItIsKnown() {
        this.bases.look(this.world, true, Set.of());
        this.bases.look(this.world, true, Set.of("quakenburg"));
        assertTrue(isOpen("quakenburg", 0), "hidden too early");
        look(true, "quakenburg");
        assertTrue(isOpen("quakenburg", 999));
        assertFalse(isOpen("quakenburg", 1001));
    }

    @Test
    void switchedOffAndOnAgainItCountsAnew() {
        look(true, "aurora");
        this.now = 3000;
        look(false, "aurora", "selene");
        this.now = 4000;
        look(true, "aurora", "selene");
        assertTrue(isOpen("aurora", 3500), "he could use it");
        assertTrue(isOpen("selene", 3500));
        assertFalse(isOpen("selene", 4500));
    }
}
