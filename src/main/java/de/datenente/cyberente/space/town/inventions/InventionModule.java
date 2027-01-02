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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.upgrades.QuackPower;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/** What the inventions of Professor Zahnrad do, in all worlds. */
public final class InventionModule {

    private final InventionItems items;
    private final List<Listener> listeners;

    /**
     * @param hasModels whether the resource pack of the server has them
     * @param rides where a duckling stays while its owner rides in something that has a place for it
     * @param quackPower what the levels of the quackophone bring
     */
    public InventionModule(
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Ducks ducks,
            InventionRules rules,
            BooleanSupplier hasModels,
            Function<Player, Optional<Location>> rides,
            Track<QuackPower> quackPower) {
        this.items = new InventionItems(messages);
        this.items.addTo(core.getExtraItems(), rules.enabled());
        Ducklings ducklings = new Ducklings(ducks, messages, rules, hasModels, rides);
        this.listeners = List.of(
                new CraftingGuard(List.of(InventionGuard::isInvention)),
                new InventionGuard(),
                new Umbrellas(scheduler, rules),
                new PondBoots(scheduler, rules, core.getBedrockPlayers()::isBedrock),
                ducklings,
                new InventionListener(
                        core.getBedrockPlayers(),
                        new Quackophone(messages, rules, ducks.viewers(), quackPower),
                        ducklings));
    }

    public InventionItems items() {
        return this.items;
    }

    public List<Listener> listeners() {
        return this.listeners;
    }
}
