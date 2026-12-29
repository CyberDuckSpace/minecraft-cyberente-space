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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.party.Parties;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.party.PartyRole;
import de.datenente.cyberente.party.PartySetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One party that changes, for the tests. */
final class TestParties {

    static final UUID PARTY = new UUID(9, 9);
    static final UUID ANNA = new UUID(1, 1);
    static final UUID BEN = new UUID(1, 2);
    static final UUID CARLA = new UUID(1, 3);

    final Parties parties = mock();
    private @Nullable Party party;

    TestParties() {
        when(this.parties.isReady()).thenReturn(true);
        when(this.parties.of(any()))
                .thenAnswer(call -> Optional.ofNullable(this.party)
                        .filter(found -> found.contains(call.getArgument(0, UUID.class))));
        when(this.parties.find(any()))
                .thenAnswer(call -> Optional.ofNullable(this.party)
                        .filter(found -> found.id().equals(call.getArgument(0, UUID.class))));
    }

    /** From now on these are in it, the first one leads; nobody means there is no party. */
    Party set(UUID... players) {
        List<PartyMember> members = new ArrayList<>();
        for (UUID player : players) {
            members.add(new PartyMember(
                    player, "P" + player, members.isEmpty() ? PartyRole.LEADER : PartyRole.MEMBER, true));
        }
        Party now = new Party(PARTY, members, Set.of(PartySetting.MISSIONS));
        this.party = members.isEmpty() ? null : now;
        return now;
    }

    static PartyRun run(
            PartyMode mode, int delivered, Map<UUID, PartyRun.Worker> workers, boolean active, int version) {
        return new PartyRun(
                PARTY, "run", "crystals", 1, mode, delivered, null, workers, active, null, 0, null, version);
    }

    /** Anna has shared her first stage. */
    static PartyRun shared(PartyMode mode, boolean isAnnaThere, int version) {
        PartyRun.Origin origin = new PartyRun.Origin(ANNA + "/crystals/0", isAnnaThere ? ANNA : null);
        int together = mode == PartyMode.TOGETHER ? 1 : 0;
        Map<UUID, PartyRun.Worker> workers =
                mode == PartyMode.ALONE ? Map.of(ANNA, new PartyRun.Worker(1, false)) : Map.of();
        return new PartyRun(
                PARTY, "run", "crystals", 1, mode, together, null, workers, true, null, 5000, origin, version);
    }
}
