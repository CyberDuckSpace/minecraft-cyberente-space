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
package de.datenente.cyberente.space.features;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The switches of all features. Listeners and tasks stay registered and ask {@link #isOn} each time, so a switch works at
 * once; what has to be set up or cleared when it changes is added with {@link #onChange}.
 */
public final class Features {

    private final SpaceConfig config;

    /** The own switches, as in the file; replaced as a whole, read from any thread. */
    private volatile Set<Feature> switchedOn;

    private final Map<Feature, List<Consumer<Boolean>>> listeners = new ConcurrentHashMap<>();

    public Features(SpaceConfig config) {
        this.config = config;
        Set<Feature> on = EnumSet.noneOf(Feature.class);
        for (Feature feature : Feature.values()) {
            if (config.isOn(feature)) on.add(feature);
        }
        this.switchedOn = on;
    }

    /** Whether a feature works: its switch and that of its parent are on. From any thread. */
    public boolean isOn(Feature feature) {
        return isOn(this.switchedOn, feature);
    }

    private static boolean isOn(Set<Feature> switches, Feature feature) {
        return switches.contains(feature)
                && feature.parent().map(parent -> isOn(switches, parent)).orElse(true);
    }

    /** {@link #isOn} for classes that only need this one feature. */
    public BooleanSupplier when(Feature feature) {
        return () -> isOn(feature);
    }

    /** Whether its own switch is on, even if its parent is off. */
    public boolean isSwitchedOn(Feature feature) {
        return this.switchedOn.contains(feature);
    }

    /** Runs {@code change} on the global region each time the feature starts (true) or stops (false) working. */
    public void onChange(Feature feature, Consumer<Boolean> change) {
        this.listeners
                .computeIfAbsent(feature, key -> new CopyOnWriteArrayList<>())
                .add(change);
    }

    /**
     * Saves a switch and applies it. On the global region.
     *
     * @return false if it already was like this
     */
    public boolean set(Feature feature, boolean on) {
        if (isSwitchedOn(feature) == on) return false;
        Map<Feature, Boolean> before = working();
        Set<Feature> switches = EnumSet.noneOf(Feature.class);
        switches.addAll(this.switchedOn);
        if (on) switches.add(feature);
        else switches.remove(feature);
        this.config.set(feature, on);
        this.switchedOn = switches;
        working().forEach((changed, works) -> {
            if (before.get(changed).equals(works)) return;
            this.listeners.getOrDefault(changed, List.of()).forEach(change -> change.accept(works));
        });
        return true;
    }

    private Map<Feature, Boolean> working() {
        Map<Feature, Boolean> working = new EnumMap<>(Feature.class);
        for (Feature feature : Feature.values()) working.put(feature, isOn(feature));
        return working;
    }
}
