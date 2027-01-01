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
package de.datenente.cyberente.space.lucky;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LuckyBorderTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/pay Ente 5",
                "/PAY",
                "/cyberente-core:pay Ente 5",
                "/coins pay Ente 5",
                "/coins  withdraw",
                "/money pay x 1",
                "/bank",
                "/bank deposit 5"
            })
    void commandsThatMoveCoinsAreClosed(String line) {
        assertTrue(LuckyBorder.isPayment(line));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/coins", "/coins top", "/payday", "/lucky leave", "/", "/msg Ente pay"})
    void theOthersWork(String line) {
        assertFalse(LuckyBorder.isPayment(line));
    }

    @ParameterizedTest
    @CsvSource({
        "cyberente, ufo, true",
        "cyberente-space, plane_cargo, true",
        "cyberente, half_bread, false",
        "cyberente, cola_potion, false",
        "minecraft, half_bread, false"
    })
    void vehiclesAreNotCraftedButBreadIs(String namespace, String key, boolean isDevice) {
        ShapedRecipe recipe = mock(ShapedRecipe.class);
        when(recipe.getKey()).thenReturn(new NamespacedKey(namespace, key));
        assertEquals(isDevice, LuckyBorder.isOwnDevice(recipe));
    }

    @Test
    void noRecipeIsNone() {
        assertFalse(LuckyBorder.isOwnDevice((Recipe) null));
    }
}
