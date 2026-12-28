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
package de.datenente.cyberente.space.vehicles;

import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.bukkit.entity.Player;

/**
 * An action of one ship. On Java the slot of the hotbar chooses it and a right click uses it. A tap on its {@link ShipSlot}
 * on Bedrock, the menu and {@code /vehicle} use it at once.
 *
 * @param label the key of what it does next, for the menu; {0} is the count
 * @param count the number in its name
 * @param click a right click; a held button does this again and again
 * @param once used without a button that can be held
 * @param putAway the pilot takes another tool or gets out
 */
record ShipTool(
        ShipAction action,
        Supplier<String> label,
        IntSupplier count,
        Consumer<Player> click,
        Consumer<Player> once,
        Runnable putAway) {

    static ShipTool of(ShipAction action, IntSupplier count, Consumer<Player> click) {
        return new ShipTool(action, action::nameKey, count, click, click, () -> {});
    }
}
