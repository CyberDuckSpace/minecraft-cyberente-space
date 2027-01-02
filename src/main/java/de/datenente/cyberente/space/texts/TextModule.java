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
package de.datenente.cyberente.space.texts;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Puts the floating texts of players together. */
public final class TextModule {

    private final FloatingTexts texts;
    private final List<Listener> listeners;

    public TextModule(
            Plugin plugin, CyberEnteCore core, TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.texts = new FloatingTexts(scheduler, enabled);
        TextMenu menu = new TextMenu(scheduler, messages, core.getMenus(), this.texts);
        this.listeners = List.of(
                this.texts,
                new TextListener(scheduler, messages, menu, core.getBedrockPlayers()::isBedrock, enabled),
                new SwitchedRecipe(recipe -> TextItem.is(recipe.getResult()), enabled));
        TextItem.registerRecipe(plugin, messages);
        core.getExtraItems().add(TextItem.ID, enabled, () -> TextItem.create(messages));
    }

    public List<Listener> listeners() {
        return this.listeners;
    }

    /** Those in chunks that are loaded already. */
    public void start() {
        this.texts.start();
    }
}
