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
package de.datenente.cyberente.space.suit.modules;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** The modules in a part of a space suit, as saved in the item. Does not change; each step makes a new one. */
public record ModuleSet(Map<SuitModule, Installed> modules) {

    /** @param isOn whether the player wants it to work */
    public record Installed(int level, boolean isOn) {}

    /** In it: the id of each module with its level, negative while it is switched off. */
    private static final NamespacedKey KEY = SpaceKeys.of("suit_modules");

    public static final ModuleSet NONE = new ModuleSet(Map.of());

    public ModuleSet {
        modules = modules.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(modules));
    }

    // region Changes
    /** Built in, instead of another level of it. It works at once. */
    public ModuleSet with(SuitModule module, int level) {
        return put(module, new Installed(level, true));
    }

    public ModuleSet without(SuitModule module) {
        Map<SuitModule, Installed> changed = copy();
        changed.remove(module);
        return new ModuleSet(changed);
    }

    /** Switched on or off, if it is there. */
    public ModuleSet switched(SuitModule module, boolean isOn) {
        return find(module)
                .map(installed -> put(module, new Installed(installed.level(), isOn)))
                .orElse(this);
    }

    /** Another level of what is there; switched off it stays off. */
    public ModuleSet raised(SuitModule module, int level) {
        return find(module)
                .map(installed -> put(module, new Installed(level, installed.isOn())))
                .orElse(this);
    }

    private ModuleSet put(SuitModule module, Installed installed) {
        Map<SuitModule, Installed> changed = copy();
        changed.put(module, installed);
        return new ModuleSet(changed);
    }

    private Map<SuitModule, Installed> copy() {
        Map<SuitModule, Installed> copy = new EnumMap<>(SuitModule.class);
        copy.putAll(this.modules);
        return copy;
    }
    // endregion

    public Optional<Installed> find(SuitModule module) {
        return Optional.ofNullable(this.modules.get(module));
    }

    /** 0 if it is not there. */
    public int level(SuitModule module) {
        return find(module).map(Installed::level).orElse(0);
    }

    public int size() {
        return this.modules.size();
    }

    public boolean isEmpty() {
        return this.modules.isEmpty();
    }

    // region In the item
    public static ModuleSet read(PersistentDataContainerView item) {
        PersistentDataContainer saved = item.get(KEY, PersistentDataType.TAG_CONTAINER);
        if (saved == null) return NONE;
        Map<SuitModule, Installed> modules = new EnumMap<>(SuitModule.class);
        for (SuitModule module : SuitModule.values()) {
            Integer level = saved.get(SpaceKeys.of(module.id()), PersistentDataType.INTEGER);
            if (level == null || level == 0) continue;
            modules.put(module, new Installed(Math.min(Math.abs(level), SuitModule.MAX_LEVEL), level > 0));
        }
        return new ModuleSet(modules);
    }

    /** Modules this version does not know stay in the item. */
    public void write(PersistentDataContainer item) {
        PersistentDataContainer saved = item.get(KEY, PersistentDataType.TAG_CONTAINER);
        if (saved == null) saved = item.getAdapterContext().newPersistentDataContainer();
        for (SuitModule module : SuitModule.values()) {
            NamespacedKey key = SpaceKeys.of(module.id());
            Installed installed = this.modules.get(module);
            if (installed == null) saved.remove(key);
            else saved.set(key, PersistentDataType.INTEGER, installed.isOn() ? installed.level() : -installed.level());
        }
        if (saved.isEmpty()) item.remove(KEY);
        else item.set(KEY, PersistentDataType.TAG_CONTAINER, saved);
    }
    // endregion
}
