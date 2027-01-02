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
package de.datenente.cyberente.space.menus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuAnswers;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class WindowsTest {

    private static final String BACK = "back";

    private final Messages messages = mock();
    private final Menus menus = mock();
    private final Player player = mock();
    private final Windows windows = new Windows(mock(), this.messages, this.menus);

    /** What the questions led to. */
    private final List<Object> steps = new ArrayList<>();

    @BeforeEach
    void plays() {
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.text("text"));
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    private void playsOnBedrock() {
        when(this.player.getClientBrandName()).thenReturn("Geyser");
    }

    private Menu asked() {
        this.windows.ask(
                this.player,
                Component.empty(),
                List.of(),
                Component.empty(),
                10,
                this.steps::add,
                clicker -> this.steps.add(BACK));
        return shown();
    }

    private Menu askedForMoney() {
        this.windows.askForMoney(
                this.player,
                Component.empty(),
                List.of(),
                Component.empty(),
                this.steps::add,
                clicker -> this.steps.add(BACK));
        return shown();
    }

    private Menu shown() {
        ArgumentCaptor<Menu> shown = ArgumentCaptor.captor();
        verify(this.menus).show(eq(this.player), shown.capture());
        return shown.getValue();
    }

    private void press(MenuEntry button, String typed) {
        MenuAnswers answers = new MenuAnswers() {
            @Override
            public Optional<String> text(String key) {
                return Optional.of(typed);
            }

            @Override
            public OptionalDouble number(String key) {
                return OptionalDouble.empty();
            }
        };
        Objects.requireNonNull(button.onClick()).accept(this.player, answers);
    }

    // region Questions
    @Test
    void javaHasAButtonBack() {
        Menu menu = asked();
        assertEquals(1, menu.inputs().size());
        assertEquals(1, menu.buttons().size());
        assertNotNull(menu.back());
        menu.back().accept(this.player);
        press(menu.buttons().getFirst(), " diamond ");
        assertEquals(List.of(BACK, "diamond"), this.steps);
    }

    /** With a second button Geyser would make a list of both. Closing the form sends the empty field. */
    @Test
    void onBedrockTheOnlyButtonGoesBackIfNothingIsTyped() {
        playsOnBedrock();
        Menu menu = asked();
        assertTrue(menu.buttons().isEmpty());
        assertNull(menu.back());
        assertEquals(1, menu.texts().size());
        press(menu.exit(), " ");
        press(menu.exit(), "diamond");
        assertEquals(List.of(BACK, "diamond"), this.steps);
    }

    @Test
    void goesBackIfItIsNoMoney() {
        Menu menu = askedForMoney();
        press(menu.buttons().getFirst(), "viel");
        press(menu.buttons().getFirst(), "1.500");
        assertEquals(List.of(BACK, 1_500L), this.steps);
    }
    // endregion

    @Test
    void readsWholeNumbers() {
        assertEquals(OptionalLong.of(1), Windows.amount("1"));
        assertEquals(OptionalLong.of(100_000), Windows.amount("100000"));
        // As prices are shown
        assertEquals(OptionalLong.of(1_500), Windows.amount("1.500"));
    }

    /** 1.5 must not become 15. */
    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "1,5", "1.5", "1.50", "abc", "", "9999999999999999999", "1..500", ".500", "5k"})
    void refusesEverythingElse(String typed) {
        assertEquals(OptionalLong.empty(), Windows.amount(typed));
    }
}
