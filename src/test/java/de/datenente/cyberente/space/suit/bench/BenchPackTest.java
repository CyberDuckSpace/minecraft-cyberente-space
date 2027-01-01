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
package de.datenente.cyberente.space.suit.bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.UpdaterConfig;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.updater.EntryInfo;
import de.datenente.cyberente.updater.UpdaterModule;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Benches only look different when all players can see it. */
class BenchPackTest {

    private final UpdaterModule updater = mock();
    private final UpdaterConfig config = mock();
    private final Runnable known = mock();
    private final BenchPack pack = new BenchPack();

    private void ask(boolean isOn, Optional<String> installed) {
        when(this.updater.getConfig()).thenReturn(this.config);
        when(this.config.isEnabled()).thenReturn(isOn);
        Optional<EntryInfo> info = installed.map(text -> {
            EntryInfo entry = mock();
            when(entry.installed()).thenReturn(text);
            return entry;
        });
        doAnswer(call -> {
                    Consumer<Optional<EntryInfo>> show = call.getArgument(2);
                    show.accept(info);
                    return null;
                })
                .when(this.updater)
                .info(any(), eq("resourcepack"), any());
        this.pack.ask(this.updater, mock(), this.known);
        verify(this.known).run();
    }

    @ParameterizedTest
    @ValueSource(strings = {"6.3.0", "6.4.1", "7.0.0", "Java 6.3.0, Bedrock 6.3.0", "Java 6.3.1"})
    void aNewPackHasAllLooks(String installed) {
        assertTrue(BenchPack.isAtLeast(BenchPack.STATIONS, installed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-", "", "6.2.0", "Java 6.3.0, Bedrock 6.2.0", "Java 6.3.0, Bedrock -", "Java -"})
    void anOldOneHasNot(String installed) {
        assertFalse(BenchPack.isAtLeast(BenchPack.STATIONS, installed));
    }

    @Test
    void nothingIsSaidBeforeItIsKnown() {
        assertEquals(Optional.empty(), this.pack.look(Planet.END));
    }

    @Test
    void withANewPackEachStationHasItsOwnLook() {
        ask(true, Optional.of("6.3.0"));
        assertEquals(Optional.of(BenchLook.END), this.pack.look(Planet.END));
        assertEquals(Optional.of(BenchLook.NORMAL), this.pack.look(Planet.MOON));
    }

    @Test
    void theBenchOfQuakenburgNeedsAYoungerPack() {
        assertEquals(Optional.empty(), this.pack.townLook());
        assertFalse(this.pack.hasInventions());
        ask(true, Optional.of("Java 6.3.1, Bedrock 6.3.1"));
        assertEquals(Optional.of(BenchLook.NORMAL), this.pack.townLook());
        assertFalse(this.pack.hasInventions());
    }

    @Test
    void withItTheBenchOfQuakenburgHasItsOwnLook() {
        ask(true, Optional.of("Java 6.4.0, Bedrock 6.4.0"));
        assertEquals(Optional.of(BenchLook.TOWN), this.pack.townLook());
        assertTrue(this.pack.hasInventions());
    }

    @Test
    void theLuckyBlockNeedsAnEvenYoungerOne() {
        assertFalse(this.pack.hasLuckyBlocks());
        ask(true, Optional.of("Java 6.7.0, Bedrock 6.6.0"));
        assertFalse(this.pack.hasLuckyBlocks());
    }

    @Test
    void withItLuckyBlocksHaveTheirOwnLook() {
        ask(true, Optional.of("Java 6.7.0, Bedrock 6.7.0"));
        assertTrue(this.pack.hasLuckyBlocks());
    }

    @Test
    void whoGetsNoPackSeesTheNormalOne() {
        ask(false, Optional.of("6.3.0"));
        assertEquals(Optional.of(BenchLook.NORMAL), this.pack.look(Planet.END));
    }

    @Test
    void anUnknownPackIsAnOldOne() {
        ask(true, Optional.empty());
        assertEquals(Optional.of(BenchLook.NORMAL), this.pack.look(Planet.NETHER));
    }
}
