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
package de.datenente.cyberente.space.town.inventions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.potion.PotionEffect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class InventionTest {

    @ParameterizedTest
    @EnumSource
    void eachNeedsOneOrTwoThingsFromElsewhereAndSomethingOfTheTown(Invention invention) {
        long goods = invention.ingredients().stream()
                .filter(part -> part.good() != null)
                .count();
        assertTrue(goods >= 3, invention + " needs only " + goods);
        for (Invention.Ingredient part : invention.ingredients()) {
            assertTrue((part.good() == null) != (part.material() == null), "one of both: " + part);
            assertTrue(part.amount() > 0 && part.amount() <= 64, part.toString());
        }
    }

    // region Umbrella
    private static PotionEffect effect(int ticks, int amplifier, boolean isAmbient, boolean hasIcon) {
        PotionEffect effect = mock();
        when(effect.getDuration()).thenReturn(ticks);
        when(effect.getAmplifier()).thenReturn(amplifier);
        when(effect.isAmbient()).thenReturn(isAmbient);
        when(effect.hasIcon()).thenReturn(hasIcon);
        return effect;
    }

    /** Potions, the moon and the fall out of a ship have the same effect: closing the umbrella must not end it. */
    @Test
    void onlyItsOwnEffectEnds() {
        assertTrue(Umbrellas.isOurs(effect(Umbrellas.EFFECT_TICKS, 0, false, false)));
        assertFalse(Umbrellas.isOurs(effect(1200, 0, false, true)), "a potion");
        assertFalse(Umbrellas.isOurs(effect(10, 0, false, true)), "the end of a potion");
        assertFalse(Umbrellas.isOurs(effect(200, 2, true, true)), "the moon");
        assertFalse(Umbrellas.isOurs(effect(10, 0, true, false)), "the fall out of a ship");
    }

    @Test
    void theEffectLastsUntilTheNextOne() {
        assertTrue(Umbrellas.EFFECT_TICKS >= 2 * Umbrellas.PERIOD_TICKS);
    }
    // endregion

    @Test
    void bootsOnlyWearOnTheWay() {
        World earth = mock();
        Location start = new Location(earth, 0, 60, 0);
        assertFalse(PondBoots.isFar(start, new Location(earth, 2, 60, 1)));
        assertTrue(PondBoots.isFar(start, new Location(earth, 6, 60, 0)));
        assertFalse(PondBoots.isFar(start, new Location(mock(), 60, 60, 0)), "a teleport");
    }

    @Test
    void namesNeverChange() {
        assertEquals("feather_umbrella", Invention.FEATHER_UMBRELLA.id());
        assertEquals("pond_boots", Invention.POND_BOOTS.id());
        assertEquals("wind_up_duckling", Invention.WIND_UP_DUCKLING.id());
        assertEquals("quackophone", Invention.QUACKOPHONE.id());
    }
}
