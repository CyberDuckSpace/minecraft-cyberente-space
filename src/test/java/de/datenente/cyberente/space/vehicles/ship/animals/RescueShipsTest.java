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
package de.datenente.cyberente.space.vehicles.ship.animals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.rescue.CampRescue;
import de.datenente.cyberente.space.missions.rescue.PrisonerRescue;
import java.util.UUID;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

/** Who may get into the boxes of a rescue ship. */
class RescueShipsTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final RescueShips ships = new RescueShips();

    /** With the marks an entity keeps in the box and outside. */
    private static Villager villager(boolean isPrisoner, boolean isFree) {
        PersistentDataContainer data = mock();
        if (isPrisoner) {
            when(data.get(SpaceKeys.of("rescue_prisoner"), PersistentDataType.STRING))
                    .thenReturn(PLAYER + ";free_prisoners;stage");
        }
        when(data.has(SpaceKeys.of("rescue_free"))).thenReturn(isFree);
        Villager villager = mock();
        when(villager.getUniqueId()).thenReturn(new UUID(3, 4));
        when(villager.getPersistentDataContainer()).thenReturn(data);
        return villager;
    }

    @Test
    void freedPrisonersMayComeAlong() {
        assertFalse(this.ships.isGuest(villager(true, true)), "nobody is welcome yet");
        PrisonerRescue prisoners =
                new PrisonerRescue(new CampRescue.Services(mock(), mock(), mock(), mock(), mock(), mock(), mock()));
        this.ships.welcome(prisoners);
        assertTrue(this.ships.isGuest(villager(true, true)));
        assertFalse(this.ships.isGuest(villager(true, false)), "still guarded");
        assertFalse(this.ships.isGuest(villager(false, false)), "only a villager");
    }
}
