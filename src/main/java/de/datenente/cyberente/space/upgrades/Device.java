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
package de.datenente.cyberente.space.upgrades;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

/**
 * Something whose values the suit bench makes better one by one. This is all it takes for a new one:
 *
 * <ol>
 *   <li>A record with its strength, like {@link GunPower}: the {@code DEVICE} with its values, and {@code of(Strength)}.
 *   <li>Its levels and prices in the bundled {@code upgrades.json}. Files of admins that do not have it use those.
 *   <li>A line in {@code GearUpgrades}. The {@link Track} from there tells how strong an item is:
 *       {@code track.at(tool.levels(item))}.
 *   <li>If it is a {@code HandTool}: the {@code DEVICE} in its constructor. The tool keeps the levels and shows them.
 * </ol>
 *
 * A new sort of value also needs a {@link ValueKind} with its two texts.
 *
 * @param id in {@code upgrades.json} and in kits, so it never changes
 * @param nameKey of the message with its name
 * @param values at most {@link Upgradable#MAX_UPGRADES}, in the order of the buttons
 */
public record Device(String id, String nameKey, List<DeviceValue> values) {

    public Device {
        values = List.copyOf(values);
        if (values.size() > Upgradable.MAX_UPGRADES) throw new IllegalArgumentException("Too many values: " + id);
    }

    public Device(String id, String nameKey, DeviceValue... values) {
        this(id, nameKey, List.of(values));
    }

    /** The levels in one line; empty if there are none. */
    public Component text(Messages messages, Levels levels) {
        List<Component> parts = this.values.stream()
                .filter(value -> levels.of(value) > 0)
                .<Component>map(value -> messages.text(
                        "upgrade.lore.value", messages.text(value.kind().nameKey()), levels.of(value)))
                .toList();
        return Component.join(JoinConfiguration.separator(messages.text("upgrade.lore.separator")), parts);
    }
}
