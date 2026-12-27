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

import de.datenente.cyberente.switches.SwitchStore;
import de.datenente.cyberente.utils.configuration.JsonDocument;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * {@code plugins/CyberEnte-Space/config.json}: which features are on. Read on start, {@code /space} changes it while the
 * server runs. In a new file everything is off: CyberEnte installs this plugin on its own (User, 2026-12-27). A feature
 * missing in an existing file is on and gets added.
 */
public final class SpaceConfig extends JsonDocument<SpaceObject> implements SwitchStore<Feature> {

    public static final String FILE_NAME = "config.json";

    /** Layout of the file. 1: first version (0.1.1). 2: the feature "car" is called "vehicle" (0.2.6). */
    static final int CONFIG_VERSION = 2;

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
        for (Feature feature : Feature.values()) {
            features.put(feature.id(), !Boolean.FALSE.equals(written.get(feature.id())));
        }
        written.forEach(features::putIfAbsent);
        storage.setFeatures(features);
        storage.setConfigVersion(Math.max(CONFIG_VERSION, storage.getConfigVersion()));
        this.save();
    }

    @Override
    public boolean isOn(Feature feature) {
        return !Boolean.FALSE.equals(this.getStorage().getFeatures().get(feature.id()));
    }

    @Override
    public void set(Feature feature, boolean on) {
        this.getStorage().getFeatures().put(feature.id(), on);
        this.save();
    }
}
