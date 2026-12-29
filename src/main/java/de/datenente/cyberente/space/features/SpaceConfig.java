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

import com.google.gson.JsonObject;
import de.datenente.cyberente.features.SwitchStore;
import de.datenente.cyberente.utils.configuration.JsonDocument;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * {@code plugins/CyberEnte-Space/config.json}: which features are on, and the limits of the storages. Read on start, {@code /space features} changes it while the
 * server runs. In a new file everything is off: CyberEnte installs this plugin on its own (User, 2026-12-27). A feature
 * missing in an existing file is on and gets added.
 */
public final class SpaceConfig extends JsonDocument<SpaceObject> implements SwitchStore<Feature> {

    public static final String FILE_NAME = "config.json";

    /**
     * Layout of the file. 1: first version (0.1.1). 2: the feature "car" is called "vehicle" (0.2.6).
     * 3: "vehicle" is for all kinds, also UFOs (0.2.9).
     */
    static final int CONFIG_VERSION = 3;

    /** The name of {@link Feature#VEHICLE} in layout 1. */
    private static final String OLD_VEHICLE = "car";

    public SpaceConfig(Logger logger, Path dataDirectory) {
        super(logger, dataDirectory, SpaceObject.class, FILE_NAME);
    }

    @Override
    protected SpaceObject newStorage() {
        SpaceObject storage = super.newStorage();
        if (!this.getFile().exists() || this.getFile().length() == 0) {
            for (Feature feature : Feature.values()) storage.getFeatures().put(feature.id(), false);
        }
        return storage;
    }

    @Override
    public void loadContent() {
        SpaceObject storage = this.getStorage();
        // The order of the enum; names this version does not know stay at the end
        Map<String, Boolean> features = new LinkedHashMap<>();
        Map<String, Boolean> written =
                storage.getFeatures() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(storage.getFeatures());
        // Whoever switched cars off must not get them back under the new name
        Boolean oldVehicle = written.remove(OLD_VEHICLE);
        if (oldVehicle != null) written.putIfAbsent(Feature.VEHICLE.id(), oldVehicle);
        // Up to layout 2 a missing feature was on. Since then new ones wait for their command
        boolean onIfMissing = storage.getConfigVersion() < CONFIG_VERSION;
        if (onIfMissing) splitVehicles(written);
        for (Feature feature : Feature.values()) {
            features.put(feature.id(), Objects.requireNonNullElse(written.get(feature.id()), onIfMissing));
        }
        written.forEach(features::putIfAbsent);
        storage.setFeatures(features);
        storage.setConfigVersion(Math.max(CONFIG_VERSION, storage.getConfigVersion()));
        this.save();
    }

    /** Up to layout 2 UFOs did not depend on the switch for cars and boats: they stay as they were. */
    private static void splitVehicles(Map<String, Boolean> written) {
        boolean withoutCars = Boolean.FALSE.equals(written.get(Feature.VEHICLE.id()));
        if (!withoutCars || Boolean.FALSE.equals(written.get(Feature.UFO.id()))) return;
        written.put(Feature.VEHICLE.id(), true);
        written.put(Feature.CARS.id(), false);
        written.put(Feature.BOATS.id(), false);
    }

    /**
     * The section for the storages; other parts read it themselves.
     *
     * @param first its content if there is none yet, written into the file
     */
    public JsonObject storage(Supplier<JsonObject> first) {
        if (this.getStorage().getStorage() instanceof JsonObject section) return section;
        JsonObject section = first.get();
        this.getStorage().setStorage(section);
        this.save();
        return section;
    }

    @Override
    public boolean isOn(Feature feature) {
        return Boolean.TRUE.equals(this.getStorage().getFeatures().get(feature.id()));
    }

    @Override
    public void set(Feature feature, boolean on) {
        this.getStorage().getFeatures().put(feature.id(), on);
        this.save();
    }
}
