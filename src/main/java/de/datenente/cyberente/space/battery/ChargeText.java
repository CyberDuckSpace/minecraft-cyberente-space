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
package de.datenente.cyberente.space.battery;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import net.kyori.adventure.text.Component;

/** The two values as text: a bar like that of the jetpack, readable for everybody. */
public final class ChargeText {

    private static final int BARS = 20;

    private final Messages messages;
    private final int warnBelow;

    /** @param warnBelow percent from which on it is shown as low */
    public ChargeText(Messages messages, int warnBelow) {
        this.messages = messages;
        this.warnBelow = warnBelow;
    }

    boolean isLow(int left) {
        return left < this.warnBelow;
    }

    /** For the action bar. */
    Component bar(Charge charge) {
        Component battery = bar(isLow(charge.left()) ? "battery.bar-low" : "battery.bar", charge.left());
        return isLow(Charge.FULL - charge.worn())
                ? battery.append(this.messages.text("battery.bar-worn", charge.worn()))
                : battery;
    }

    /** @param key of a text for the full part, the rest and the number */
    public Component bar(String key, int percent) {
        int full = Math.ceilDiv(percent * BARS, Charge.FULL);
        return this.messages.text(key, "|".repeat(full), "|".repeat(BARS - full), percent);
    }

    Component hint(Charge charge) {
        return this.messages.text(isLow(charge.left()) ? "battery.hint-low" : "battery.hint", charge.left());
    }

    /** For the description of the item. */
    List<Component> lore(Charge charge) {
        String battery = isLow(charge.left()) ? "battery.lore.charge-low" : "battery.lore.charge";
        String wear = isLow(Charge.FULL - charge.worn()) ? "battery.lore.wear-high" : "battery.lore.wear";
        return List.of(bar(battery, charge.left()), this.messages.text(wear, charge.worn()));
    }
}
