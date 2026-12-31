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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.battery.gear.Repairs.Paid;
import de.datenente.cyberente.space.battery.gear.Repairs.Way;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.upgrades.Price;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class BenchRepairsTest {

    private static final Paid NEEDED = new Paid(DeviceKind.LASER_GUN, 40);
    private static final Price COINS = new Price(16, 0, 0);
    private static final Price MATERIAL = new Price(0, 4, 0);

    private final BenchFixture bench = new BenchFixture();
    private final Player player = this.bench.player;
    private final BenchCounter counter = mock();
    private final Messages messages = mock();
    private final BenchSteps.Done done = mock();
    private final Repairs repairs = mock();
    private final ItemStack worn = this.bench.guns.create(2);
    private final ItemStack repaired = this.bench.guns.create(2);
    private final ItemStack kit = BenchFixture.item();
    private final MockedStatic<Repairs> kits = mockStatic(Repairs.class);
    private final BenchRepairs steps =
            new BenchRepairs(this.messages, this.bench.workshop, this.counter, this.repairs, player -> {});
    private final ArgumentCaptor<ShopTill.Destination> destination = ArgumentCaptor.captor();
    private Part gun;

    @BeforeEach
    void prepare() {
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.empty());
        when(this.counter.text(any())).thenReturn(Component.empty());
        when(this.counter.asksFor(any())).thenReturn(true);
        when(this.repairs.device(any())).thenReturn(Optional.empty());
        for (ItemStack each : List.of(this.worn, this.repaired)) {
            when(this.repairs.device(each)).thenReturn(Optional.of(DeviceKind.LASER_GUN));
        }
        when(this.repairs.worn(this.worn)).thenReturn(NEEDED.percent());
        when(this.repairs.price(NEEDED, Way.COINS)).thenReturn(COINS);
        when(this.repairs.price(NEEDED, Way.MATERIAL)).thenReturn(MATERIAL);
        when(this.repairs.repaired(eq(this.worn), any())).thenReturn(this.repaired);
        this.kits.when(() -> Repairs.paid(nullable(ItemStack.class))).thenAnswer(call -> {
            boolean isKit = call.getArgument(0) == this.kit;
            return isKit ? Optional.of(new Paid(DeviceKind.LASER_GUN, 25)) : Optional.empty();
        });
        this.bench.slots[3] = this.worn;
        this.gun = this.bench.workshop.part(this.player, 3).orElseThrow();
    }

    @AfterEach
    void close() {
        this.kits.close();
        this.bench.close();
    }

    private List<Way> ways() {
        return this.steps.offers(this.player, this.bench.slots[3]).stream()
                .map(BenchRepairs.Offer::way)
                .toList();
    }

    private ShopTill.Answer paying(Price price) {
        ArgumentCaptor<ShopTill.Answer> answer = ArgumentCaptor.captor();
        verify(this.counter).buy(eq(this.player), any(), eq(price), this.destination.capture(), answer.capture());
        return answer.getValue();
    }

    @Test
    void itIsPaidInCoinsOrInMaterial() {
        assertEquals(List.of(Way.COINS, Way.MATERIAL), ways());
        this.steps.repair(this.player, this.gun, Way.MATERIAL, this.done);
        ShopTill.Answer answer = paying(MATERIAL);
        assertSame(this.worn, this.bench.slots[3], "nothing before it is paid");

        assertTrue(this.destination.getValue().takes(this.player));
        answer.accept(this.player, Component.empty(), true);

        assertSame(this.repaired, this.bench.slots[3]);
        verify(this.messages).text("battery.repair.done");
        assertEquals(List.of(), ways(), "not worn any more");
    }

    /** Without money the coins would cost nothing. */
    @Test
    void whatTheServerDoesNotTakeIsNoWay() {
        when(this.counter.asksFor(COINS)).thenReturn(false);
        assertEquals(List.of(Way.MATERIAL), ways());

        this.steps.repair(this.player, this.gun, Way.COINS, this.done);

        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
        when(this.counter.asksFor(MATERIAL)).thenReturn(false);
        assertEquals(List.of(Way.COINS), ways(), "one button that is free");
    }

    @Test
    void nobodyPaysForWhatIsNew() {
        this.bench.slots[3] = this.repaired;
        this.steps.repair(this.player, this.gun, Way.COINS, this.done);
        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
        verify(this.messages).text("battery.repair.not-needed");
    }

    @Test
    void ifTheDeviceIsGoneTheRepairStays() {
        this.steps.repair(this.player, this.gun, Way.COINS, this.done);
        ShopTill.Answer answer = paying(COINS);
        this.bench.slots[3] = null;

        assertFalse(this.destination.getValue().takes(this.player), "it has to come as an item");
        answer.accept(this.player, Component.empty(), true);

        assertNull(this.bench.slots[3]);
        verify(this.messages, never()).text("battery.repair.done");
        assertFalse(this.destination.getValue().takes(mock(Player.class)), "back with a new body");
    }

    @Test
    void aPaidOneIsUsedFirstAndOnce() {
        this.bench.slots[0] = this.kit;
        assertEquals(1, ways().size());

        this.steps.repair(this.player, this.gun, Way.COINS, this.done);

        verify(this.counter, never()).buy(any(), any(), any(), any(), any());
        verify(this.repairs).repaired(this.worn, new Paid(DeviceKind.LASER_GUN, 25));
        assertNull(this.bench.slots[0]);
        assertSame(this.repaired, this.bench.slots[3]);
        verify(this.done).accept(any(), anyBoolean());
        verify(this.repairs, never()).kit(any());
        assertEquals(1, this.bench.guns());
    }
}
