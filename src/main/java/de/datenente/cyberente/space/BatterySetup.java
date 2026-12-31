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
package de.datenente.cyberente.space;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.Batteries;
import de.datenente.cyberente.space.battery.BatteryConfig;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.ChargeText;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.battery.gear.BatteryRound;
import de.datenente.cyberente.space.battery.gear.DeviceGuard;
import de.datenente.cyberente.space.battery.gear.Devices;
import de.datenente.cyberente.space.features.Feature;
import java.util.function.BooleanSupplier;

/** Battery and wear of weapons, mining tools and jetpack. */
final class BatterySetup {

    private final Batteries batteries;

    BatterySetup(SpaceContext context) {
        Messages messages = context.messages();
        BooleanSupplier enabled = context.features().when(Feature.BATTERY);
        BatteryConfig config = BatteryConfig.load(context.folder(), context.logger());
        ChargeText text = new ChargeText(messages, config.warnBelow());
        ChargeLook look = new ChargeLook(text);
        Devices devices = new Devices(messages);
        this.batteries = new Batteries(config, messages, text, look, enabled);
        context.listen(this.batteries);
        context.listen(new DeviceGuard(devices, messages, enabled));
        BatteryRound round = new BatteryRound(context.scheduler(), devices, look, enabled, player -> {});
        context.listen(round);
        context.features().onChange(Feature.BATTERY, on -> round.lookAtAll());
        round.start();
    }

    /** For the devices. */
    DevicePower power() {
        return this.batteries;
    }
}
