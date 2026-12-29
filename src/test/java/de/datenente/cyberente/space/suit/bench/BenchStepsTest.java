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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Paying takes a while: what is bought is built in when it comes, or stays in the inventory. */
class BenchStepsTest {

    private final BenchFixture bench = new BenchFixture();
    private final BenchCounter counter = mock();
    private final Messages messages = mock();
    private final BenchSteps.Done done = mock();
    private final BenchSteps steps = new BenchSteps(
            this.messages, this.bench.workshop, this.counter, mock(), mock(UpgradeKits.class), player -> {});
    private final ArgumentCaptor<ShopTill.Destination> destination = ArgumentCaptor.captor();
    private Part gun;

    @BeforeEach
    void prepare() {
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        when(this.bench.player.getLocation()).thenReturn(new Location(null, 0, 0, 0));
        this.bench.slots[3] = this.bench.guns.create(0);
        this.gun = this.bench.workshop.part(this.bench.player, 3).orElseThrow();
    }

    @AfterEach
    void close() {
        this.bench.close();
    }

    private void click(int level) {
        this.steps.improve(this.bench.player, this.gun, BenchFixture.POWER, level, this.done);
    }

    private ShopTill.Answer paying() {
        ArgumentCaptor<ShopTill.Answer> answer = ArgumentCaptor.captor();
        verify(this.counter).buy(eq(this.bench.player), any(), any(), this.destination.capture(), answer.capture());
        return answer.getValue();
    }

    /** Paying and building in is one step: no kit, no free slot. */
    @Test
    void itGetsIntoTheItemWithAFullInventory() {
        this.bench.fill();
        click(1);
        ShopTill.Answer answer = paying();
        assertEquals(0, this.bench.paid(), "nothing before it is paid");
        assertTrue(this.destination.getValue().takes(this.bench.player));
        answer.accept(this.bench.player, Component.empty(), true);
        assertEquals(1, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(1, this.bench.paid());
        assertFalse(this.destination.getValue().takes(this.bench.player), "twice");
        assertEquals(1, this.bench.paid());
        verify(this.messages).text(eq("suit.bench.installed"), any(Object[].class));
    }

    @Test
    void itGetsIntoNothingElse() {
        click(1);
        paying();
        assertFalse(this.destination.getValue().takes(mock(Player.class)), "back with a new body");
        this.bench.slots[3] = null;
        assertFalse(this.destination.getValue().takes(this.bench.player));
        assertEquals(0, this.bench.paid());
    }

    @Test
    void whatCameIntoTheInventoryIsBuiltIn() {
        click(1);
        ShopTill.Answer answer = paying();
        assertEquals(0, this.bench.paid(), "nothing before it is paid");
        this.bench.slots[0] = this.bench.kit(1);
        answer.accept(this.bench.player, Component.empty(), true);
        assertEquals(1, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(1, this.bench.paid());
    }

    @Test
    void ifThePartIsGoneByThenTheKitWaits() {
        click(1);
        this.bench.slots[3] = null;
        this.bench.slots[0] = this.bench.kit(1);
        paying().accept(this.bench.player, Component.empty(), true);
        assertTrue(this.bench.workshop.hasKit(this.bench.player, BenchFixture.POWER, 1));
        // Later, with another gun, without paying again
        this.bench.slots[3] = this.bench.guns.create(0);
        click(1);
        verify(this.counter, times(1)).buy(any(), any(), any(), any(), any());
        assertEquals(1, this.bench.paid());
        assertEquals(1, this.bench.guns.level(this.bench.slots[3]));
    }

    @Test
    void whoHasLeftAndComeBackKeepsTheKit() {
        click(1);
        this.bench.slots[0] = this.bench.kit(1);
        paying().accept(mock(Player.class), Component.empty(), true);
        assertTrue(this.bench.workshop.hasKit(this.bench.player, BenchFixture.POWER, 1));
        verify(this.done, never()).accept(any(), eq(false));
    }

    /** An admin uses the switch while the money is on its way. */
    @Test
    void switchedOffInBetweenTheKitWaits() {
        click(1);
        this.bench.guns.isOn = false;
        this.bench.slots[0] = this.bench.kit(1);
        paying().accept(this.bench.player, Component.empty(), true);
        assertEquals(1, this.bench.paid());
        assertEquals(0, this.bench.guns.level(this.bench.slots[3]));
        this.bench.guns.isOn = true;
        click(1);
        assertEquals(1, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(1, this.bench.paid());
    }

    @Test
    void nobodyPaysForWhatIsSwitchedOff() {
        this.bench.guns.isUsable = false;
        click(1);
        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
    }

    @Test
    void whatDoesNotFitIsNotPaid() {
        click(2);
        this.bench.slots[3] = this.bench.guns.create(1);
        click(1);
        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
    }
}
