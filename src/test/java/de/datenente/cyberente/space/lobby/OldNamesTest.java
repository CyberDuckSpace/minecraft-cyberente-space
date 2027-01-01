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
package de.datenente.cyberente.space.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** What was called lobby is found as the Space Station. */
class OldNamesTest {

    private boolean hasStation = true;
    private final OldNames names = new OldNames(() -> this.hasStation);

    @ParameterizedTest
    @CsvSource({
        "/warp lobby, /warp space_station",
        "/cyberente:WARP Lobby, /cyberente:WARP space_station",
        "warp lobby, warp space_station",
        "/space features enable lobby, /space features enable space_station",
        "space features disable lobby_home, space features disable space_station_home",
        "space features enable lobbyHome, space features enable space_station_home",
        "/vehicle fly lobby, /vehicle fly space_station",
        "worlds generate hub NORMAL LOBBY, worlds generate hub NORMAL space_station",
        "/w generate lobby normal lobby, /w generate lobby normal space_station"
    })
    void theOldNameStillWorks(String typed, String today) {
        assertEquals(today, this.names.today(typed));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/warp lobby2",
                "/warp moon_station",
                "/warp set lobby",
                "/msg Ente warp lobby",
                "/say lobby",
                "/worlds tp lobby",
                "/worlds delete lobby",
                "/space features enable shop"
            })
    void everythingElseStaysAsTyped(String typed) {
        assertEquals(typed, this.names.today(typed));
    }

    @Test
    void withoutAStationAWarpOfThisNameIsSomebodysOwn() {
        this.hasStation = false;
        assertEquals("/warp lobby", this.names.today("/warp lobby"));
    }
}
