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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Result;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** At every moment there is each gun once, and each paid level either in a gun or as a kit. */
class SuitWorkshopTest {

    private final BenchFixture bench = new BenchFixture();
    private final SuitWorkshop workshop = this.bench.workshop;

    @AfterEach
    void close() {
        this.bench.close();
    }

    private Part gun(int slot, int level) {
        this.bench.slots[slot] = this.bench.guns.create(level);
        return this.workshop.part(this.bench.player, slot).orElseThrow();
    }

    private Result improve(Part part, int level) {
        return this.workshop.improve(this.bench.player, part, BenchFixture.POWER, level);
    }

    // region Upgrades
    @Test
    void aKitIsUsedUpOnce() {
        Part gun = gun(3, 0);
        this.bench.slots[5] = this.bench.kit(1);
        assertEquals(Result.DONE, improve(gun, 1));
        assertEquals(1, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(1, this.bench.paid());
        assertEquals(Result.GONE, improve(gun, 1), "a second click");
        assertEquals(1, this.bench.paid());
        assertEquals(1, this.bench.guns());
    }

    @Test
    void eachValueHasItsOwnLevel() {
        Part gun = gun(3, 2);
        assertEquals(Result.DONE, this.workshop.build(this.bench.player, gun, BenchFixture.REACH, 1));
        assertEquals(2, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(1, this.bench.guns.range(this.bench.slots[3]));
        this.bench.slots[5] = this.bench.kit(2);
        assertFalse(this.workshop.hasKit(this.bench.player, BenchFixture.REACH, 2), "that is for the damage");
    }

    /** It was paid for the whole device. */
    @Test
    void aKitFromBeforeMakesEverythingBetter() {
        Part gun = gun(3, 1);
        this.bench.slots[5] = this.bench.oldKit(1);
        assertTrue(this.workshop.hasKit(this.bench.player, BenchFixture.REACH, 1));
        assertFalse(this.workshop.hasKit(this.bench.player, BenchFixture.POWER, 2));
        assertEquals(Result.DONE, this.workshop.improve(this.bench.player, gun, BenchFixture.REACH, 1));
        this.bench.slots[6] = this.bench.oldKit(2);
        assertEquals(Result.DONE, improve(gun, 2));
        assertEquals(2, this.bench.guns.level(this.bench.slots[3]));
        assertEquals(2, this.bench.guns.range(this.bench.slots[3]));
        assertEquals(2, this.bench.paid(), "both are used up");
    }

    @Test
    void ifThePartIsGoneTheKitStays() {
        Part gun = gun(3, 0);
        this.bench.slots[3] = null;
        this.bench.slots[5] = this.bench.kit(1);
        assertEquals(Result.GONE, improve(gun, 1));
        assertTrue(this.workshop.hasKit(this.bench.player, BenchFixture.POWER, 1));
    }

    @Test
    void aKitOnlyFitsTheNextLevel() {
        Part gun = gun(3, 1);
        this.bench.slots[5] = this.bench.kit(1);
        this.bench.slots[6] = this.bench.kit(3);
        assertEquals(Result.ALREADY_THERE, improve(gun, 1));
        assertEquals(Result.GONE, improve(gun, 3));
        assertEquals(3, this.bench.paid());
    }

    @Test
    void aMistakeInTheMiddleLosesNothing() {
        Part gun = gun(3, 0);
        this.bench.slots[5] = this.bench.kit(1);
        this.bench.guns.isBroken = true;
        assertThrows(IllegalStateException.class, () -> improve(gun, 1));
        assertEquals(1, this.bench.paid());
        assertEquals(1, this.bench.guns());
    }
    // endregion

    // region Tray
    @Test
    void whatLiesOnTheBenchChangesPlaces() {
        gun(3, 1);
        this.bench.setCursor(this.bench.guns.create(2));
        assertEquals(Result.DONE, this.workshop.putDown(this.bench.player, SuitWorkshop.CURSOR));
        assertEquals(Result.DONE, this.workshop.putDown(this.bench.player, 3));
        assertEquals(2, this.bench.guns());
        assertEquals(3, this.bench.paid());
        Part onTray = this.workshop.part(this.bench.player, SuitWorkshop.TRAY).orElseThrow();
        this.bench.slots[5] = this.bench.kit(2);
        assertEquals(Result.DONE, improve(onTray, 2));
        assertEquals(4, this.bench.paid());
    }

    @Test
    void itStaysThereWithoutRoom() {
        gun(3, 1);
        this.workshop.putDown(this.bench.player, 3);
        this.bench.fill();
        assertEquals(Result.INVENTORY_FULL, this.workshop.pickUp(this.bench.player));
        assertEquals(1, this.bench.guns());
        this.bench.slots[7] = null;
        assertEquals(Result.DONE, this.workshop.pickUp(this.bench.player));
        assertEquals(1, this.bench.guns());
        assertEquals(Result.GONE, this.workshop.pickUp(this.bench.player));
    }

    @Test
    void onlyWhatTheBenchKnowsGetsThere() {
        ItemStack bread = BenchFixture.item();
        this.bench.slots[2] = bread;
        assertEquals(Result.GONE, this.workshop.putDown(this.bench.player, 2));
        assertEquals(bread, this.bench.slots[2]);
        assertFalse(this.workshop.part(this.bench.player, SuitWorkshop.TRAY).isPresent());
    }
    // endregion

    @Test
    void wornPartsComeFirst() {
        gun(0, 0);
        gun(BenchFixture.STORAGE, 0);
        gun(BenchFixture.STORAGE + 3, 0);
        assertEquals(
                List.of(BenchFixture.STORAGE + 3, BenchFixture.STORAGE, 0),
                this.workshop.parts(this.bench.player).stream().map(Part::place).toList());
    }
}
