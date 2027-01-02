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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.space.vehicles.VehicleTools;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.bukkit.entity.Player;

/**
 * An action of one vehicle: what it does, but not how the driver asks for it, see {@link VehicleTools}. A key or a right
 * click on Java can be held; a tap on its slot on Bedrock, the menu and {@code /vehicle} use it at once.
 *
 * @param isOn whether the vehicle has it at the moment
 * @param label the key of what it does next, for the bar and the menu; {0} is the count
 * @param count the number in its name
 * @param click its key or a right click; a held one does this again and again
 * @param once used without a button that can be held
 * @param putAway the driver takes another tool or gets out
 */
public record VehicleTool(
        VehicleAction action,
        BooleanSupplier isOn,
        Supplier<String> label,
        IntSupplier count,
        Consumer<Player> click,
        Consumer<Player> once,
        Runnable putAway) {

    public static VehicleTool of(VehicleAction action, Consumer<Player> click) {
        return of(action, () -> 0, click);
    }

    public static VehicleTool of(VehicleAction action, IntSupplier count, Consumer<Player> click) {
        return new VehicleTool(action, () -> true, action::nameKey, count, click, click, () -> {});
    }

    /** The same one, but the bar and the menu say what it does. */
    public VehicleTool labelled(String key) {
        return labelled(() -> key);
    }

    public VehicleTool labelled(Supplier<String> key) {
        return new VehicleTool(this.action, this.isOn, key, this.count, this.click, this.once, this.putAway);
    }

    /** The same one, but only at times. */
    public VehicleTool when(BooleanSupplier isOn) {
        return new VehicleTool(this.action, isOn, this.label, this.count, this.click, this.once, this.putAway);
    }
}
