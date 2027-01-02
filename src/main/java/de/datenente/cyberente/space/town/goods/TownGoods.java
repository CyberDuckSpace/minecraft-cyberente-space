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
package de.datenente.cyberente.space.town.goods;

import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.PaperItem;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Listener;

/** The goods of the town as items. They cannot be crafted, and nobody buys them back. */
public final class TownGoods {

    private final Map<TownGood, PaperItem> items = new EnumMap<>(TownGood.class);

    /** @param onSale whether players can buy them at the moment */
    public TownGoods(Messages messages, BooleanSupplier onSale) {
        for (TownGood good : TownGood.values()) {
            PaperItem.Look look = new PaperItem.Look(SpaceKeys.of("town/" + good.id()), good.nameKey(), good.loreKey());
            NamespacedKey mark = SpaceKeys.of(good.id());
            this.items.put(
                    good,
                    good == TownGood.POND_BISCUITS
                            ? new PondBiscuits(messages, mark, look, onSale)
                            : new PaperItem(messages, mark, look, onSale));
        }
    }

    /**
     * For the shop and {@code /give}.
     *
     * @param enabled whether there are such items; the others stay as they are
     */
    public void addTo(ExtraItems extras, BooleanSupplier enabled) {
        this.items.forEach((good, item) -> extras.addPlain(good.id(), enabled, () -> item.create(1)));
    }

    public MissionItem get(TownGood good) {
        return this.items.get(good);
    }

    public List<Listener> listeners() {
        return this.items.values().stream()
                .filter(Listener.class::isInstance)
                .map(Listener.class::cast)
                .toList();
    }

    /** By their name in {@code missions.json}. */
    public Map<String, MissionItem> forMissions() {
        Map<String, MissionItem> named = new HashMap<>();
        this.items.forEach((good, item) -> named.put(SpaceKeys.of(good.id()).asString(), item));
        return named;
    }
}
