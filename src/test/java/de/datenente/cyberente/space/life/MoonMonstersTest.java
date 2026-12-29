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
package de.datenente.cyberente.space.life;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.Collections;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class MoonMonstersTest {

    private static final int DAY = 0;
    private static final int NIGHT = 1000;
    private static final int MAX_NEAR = 3;

    private final World world = mock();
    private boolean isOn = true;
    private int near;

    @BeforeEach
    void moon() {
        when(this.world.getGenerator()).thenReturn(mock(MoonGenerator.class));
    }

    private boolean appears(Class<? extends LivingEntity> kind, int x, SpawnReason reason) {
        Location place = mock();
        when(place.getWorld()).thenReturn(this.world);
        when(place.getBlockX()).thenReturn(x);
        when(place.getNearbyEntitiesByType(any(), anyDouble()))
                .thenReturn(Collections.nCopies(this.near, mock(Enemy.class)));
        LivingEntity entity = mock(kind);
        when(entity.getLocation()).thenReturn(place);
        CreatureSpawnEvent event = new CreatureSpawnEvent(entity, reason);
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(() -> Bukkit.isOwnedByCurrentRegion(any(Location.class), anyInt()))
                    .thenReturn(true);
            new MoonMonsters(MAX_NEAR, () -> this.isOn).onSpawn(event);
        }
        return !event.isCancelled();
    }

    @Test
    void theyComeOnlyOnTheNightSide() {
        assertFalse(appears(Creeper.class, DAY, SpawnReason.NATURAL));
        assertTrue(appears(Creeper.class, NIGHT, SpawnReason.NATURAL));
        assertTrue(appears(Cow.class, DAY, SpawnReason.NATURAL), "no monster");
    }

    @Test
    void thereAreFewAtATime() {
        this.near = MAX_NEAR - 1;
        assertTrue(appears(Creeper.class, NIGHT, SpawnReason.NATURAL));
        this.near = MAX_NEAR;
        assertFalse(appears(Creeper.class, NIGHT, SpawnReason.NATURAL));
    }

    @Test
    void whatSomebodyCallsIsNotTouched() {
        this.near = MAX_NEAR;
        for (SpawnReason reason : new SpawnReason[] {SpawnReason.CUSTOM, SpawnReason.COMMAND, SpawnReason.SPAWNER}) {
            assertTrue(appears(Creeper.class, DAY, reason), reason.name());
        }
    }

    @Test
    void switchedOffOrElsewhereItIsAsInMinecraft() {
        this.isOn = false;
        assertTrue(appears(Creeper.class, DAY, SpawnReason.NATURAL));
        this.isOn = true;
        when(this.world.getGenerator()).thenReturn(null);
        assertTrue(appears(Creeper.class, DAY, SpawnReason.NATURAL));
    }
}
