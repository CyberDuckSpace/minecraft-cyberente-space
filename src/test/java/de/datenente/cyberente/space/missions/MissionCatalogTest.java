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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.TestMessages;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

/** What other plugins register. */
class MissionCatalogTest {

    private final MissionRules rules = new MissionRules(List.of());
    private final MissionCatalog catalog =
            new MissionCatalog(Logger.getAnonymousLogger(), key -> Optional.of(mock(MissionItem.class)), this.rules);

    private static JsonObject entry(String id, String leader) {
        return JsonParser.parseString("""
                        {"id": "%s", "name": "Ping", "leader": "%s", "type": "salvage",
                         "task": {"type": "ping"}, "stages": [{"amount": 2, "coins": 5}]}
                        """.formatted(id, leader)).getAsJsonObject();
    }

    @Test
    void aMissionOfAnotherPluginIsLikeOneOfTheFile() {
        assertThrows(IllegalArgumentException.class, () -> this.catalog.register(entry("ping", "luna")), "no kind");
        MissionKind kind = new MissionKind("ping", TaskSettings.Factory.always(TestMissions.task()));
        this.catalog.register(kind);
        assertThrows(IllegalArgumentException.class, () -> this.catalog.register(kind), "twice");
        Mission mission = this.catalog.register(entry("ping", "luna"));
        assertSame(mission, this.rules.byId("ping").orElseThrow());
        assertEquals(MissionType.SALVAGE, mission.type());
        assertThrows(IllegalArgumentException.class, () -> this.catalog.register(entry("ping", "luna")), "twice");
        assertThrows(IllegalArgumentException.class, () -> new MissionKind("No type", kind.tasks()));
    }

    @Test
    void somebodyNewHasMissions() {
        this.catalog.register(new MissionKind("ping", TaskSettings.Factory.always(TestMissions.task())));
        Leader vega = Leader.of("vega", Component.text("Vega"), Leader.Home.LOBBY, 3);
        this.catalog.register(vega);
        assertEquals(Set.of(vega), this.catalog.register(entry("vegas", "vega")).leaders());
        assertEquals(Component.text("Vega"), vega.name(TestMessages.bundled()));
        assertEquals(List.of(Leader.ORION, vega), Leader.in(Leader.Home.LOBBY));
        Leader inside = Leader.of("deneb", Component.text("Deneb"), Leader.Home.LOBBY, 0);
        assertThrows(IllegalArgumentException.class, () -> this.catalog.register(inside), "stands in Orion");
        Leader again = Leader.of("luna", Component.text("Luna"), Leader.Home.LOBBY, 5);
        assertThrows(IllegalArgumentException.class, () -> this.catalog.register(again));
    }
}
