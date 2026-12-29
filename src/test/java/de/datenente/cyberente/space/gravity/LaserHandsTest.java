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
package de.datenente.cyberente.space.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.Track.Step;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Who changes the laser or loses the switch has the other strength at once. */
class LaserHandsTest {

    private static final GravityPower BETTER = new GravityPower(15, 1.5, 2.5, 3);

    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final GravityLaser laser = mock();
    private final LaserHands hands =
            new LaserHands(this.laser, new Track<>(List.of(new Step<>(BETTER, new Price(1, 0, 0))), this.enabled::get));

    @Test
    void theLaserInTheHandCounts() {
        ItemStack better = mock();
        EntityEquipment equipment = mock();
        LivingEntity holder = mock();
        when(holder.getEquipment()).thenReturn(equipment);
        when(this.laser.level(any())).thenAnswer(call -> call.getArgument(0) == better ? 1 : 0);

        when(equipment.getItemInMainHand()).thenReturn(better);
        assertEquals(BETTER, this.hands.power(holder));
        when(equipment.getItemInMainHand()).thenReturn(mock());
        assertEquals(GravityPower.USUAL, this.hands.power(holder));

        when(equipment.getItemInMainHand()).thenReturn(better);
        this.enabled.set(false);
        assertEquals(GravityPower.USUAL, this.hands.power(holder));
    }

    @Test
    void whoHasNoHandsIsAsUsual() {
        assertEquals(GravityPower.USUAL, this.hands.power(mock(LivingEntity.class)));
    }
}
