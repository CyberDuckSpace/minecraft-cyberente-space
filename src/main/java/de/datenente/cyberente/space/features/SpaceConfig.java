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
import com.google.gson.JsonPrimitive;
import de.datenente.cyberente.configuration.BoundedConfig;
import de.datenente.cyberente.features.SwitchStore;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code plugins/CyberEnte-Space/config.json}: which features are on, when vehicles are free and the limits of the
 * storages; the sections are in {@link ConfigLayout}. Read on start, {@code /space features} changes it while the server
 * runs. In a new file everything is off: CyberEnte installs this plugin on its own (User, 2026-12-27). A switch missing in
 * an existing file is added and off.
 */
public final class SpaceConfig extends BoundedConfig<JsonObject> implements SwitchStore<Feature> {

    public static final String FILE_NAME = "config.json";

    /*
     * Layout of the file. 1: first version (0.1.1). 2: the feature "car" is called "vehicle" (0.2.6). 3: "vehicle" is for
     * all kinds, also UFOs (0.2.9). 4: sections by topic, names in camelCase, see ConfigLayout. 5: "lobby" and
     * "lobbyHome" are called "spaceStation" and "spaceStationHome".
     */

    /** 30 days. */
    private static final int MAX_OWNER_MINUTES = 30 * 24 * 60;

    public SpaceConfig(Logger logger, Path dataDirectory) {
        super(logger, dataDirectory, JsonObject.class, FILE_NAME);
    }

    @Override
    public void load() throws FileNotFoundException {
        try {
            super.load();
        } catch (ClassCastException ex) {
            // Valid JSON, but no object: like a broken file
            this.getPluginLogger().log(Level.SEVERE, "Could not load " + this.getFile() + ", using default values", ex);
            this.storage = new JsonObject();
        }
    }

    @Override
    protected JsonObject newStorage() {
        JsonObject storage = new JsonObject();
        // A broken file is read like one of the first layout, where everything was on
        if (!this.getFile().exists() || this.getFile().length() == 0) {
            storage.addProperty(ConfigLayout.CONFIG_VERSION, ConfigLayout.VERSION);
        }
        return storage;
    }

    @Override
    public void loadContent() {
        JsonObject written = this.getStorage();
        int version = ConfigLayout.version(written);
        if (version >= ConfigLayout.VERSION) {
            this.storage = ConfigLayout.complete(written, this::warn);
        } else {
            this.storage = SpaceConfigUpgrade.upgrade(written, this::warn);
            this.getPluginLogger()
                    .info("Brought the switches of " + FILE_NAME + " from layout " + version + " to "
                            + ConfigLayout.VERSION);
        }
        this.save();
    }

    private void warn(String problem) {
        this.getPluginLogger().warning(FILE_NAME + ": " + problem);
    }

    // region Owners of vehicles
    /** After so long without its owner in it a vehicle is free. */
    public int getVehicleUnusedMinutes() {
        return bounded(
                ownerPath(ConfigLayout.UNUSED_MINUTES),
                ownerMinutes(ConfigLayout.UNUSED_MINUTES),
                1,
                MAX_OWNER_MINUTES);
    }

    /** So long the owner of a vehicle can come back after leaving the server. */
    public int getVehicleAwayMinutes() {
        return bounded(
                ownerPath(ConfigLayout.AWAY_MINUTES), ownerMinutes(ConfigLayout.AWAY_MINUTES), 0, MAX_OWNER_MINUTES);
    }

    private int ownerMinutes(String key) {
        JsonObject owner = section(ConfigLayout.VEHICLES).getAsJsonObject(ConfigLayout.OWNER);
        if (owner.get(key) instanceof JsonPrimitive minutes && minutes.isNumber()) {
            return minutes.getAsNumber().intValue();
        }
        warn(ownerPath(key) + " is no number, using " + ConfigLayout.USUAL_OWNER_MINUTES);
        return ConfigLayout.USUAL_OWNER_MINUTES;
    }

    private int number(ConfigLayout.Value value) {
        if (section(value.section()).get(value.key()) instanceof JsonPrimitive number && number.isNumber()) {
            return bounded(value.path(), number.getAsNumber().intValue(), value.least(), value.most());
        }
        warn(value.path() + " is no number, using " + value.usual());
        return value.usual();
    }

    /** Of the ring around the protected zones (blocks). */
    public int getRingWidth() {
        return number(ConfigLayout.Value.RING_WIDTH);
    }

    /** Defense lasers each player can have on this server. */
    public int getLasersPerPlayer() {
        return number(ConfigLayout.Value.LASERS_PER_PLAYER);
    }

    /** Until the air of somebody without a suit has run out. */
    public int getAirSeconds() {
        return number(ConfigLayout.Value.AIR_SECONDS);
    }

    /** After each arrival, in which it does not run out. */
    public int getGraceSeconds() {
        return number(ConfigLayout.Value.GRACE_SECONDS);
    }

    private static String ownerPath(String key) {
        return ConfigLayout.VEHICLES + "." + ConfigLayout.OWNER + "." + key;
    }
    // endregion

    /**
     * The section for the storages; other parts read it themselves. Its switch {@value ConfigLayout#ENABLED} is not
     * their business.
     *
     * @param first its content if there is none yet, written into the file
     */
    public JsonObject storage(Supplier<JsonObject> first) {
        JsonObject section = section(ConfigLayout.STORAGE);
        if (section.keySet().stream().anyMatch(key -> !key.equals(ConfigLayout.ENABLED))) return section;
        first.get().entrySet().forEach(entry -> section.add(entry.getKey(), entry.getValue()));
        this.save();
        return section;
    }

    @Override
    public boolean isOn(Feature feature) {
        ConfigLayout.Place place = ConfigLayout.place(feature);
        return ConfigLayout.isTrue(container(place).get(place.key()));
    }

    @Override
    public void set(Feature feature, boolean on) {
        ConfigLayout.Place place = ConfigLayout.place(feature);
        container(place).addProperty(place.key(), on);
        this.save();
    }

    private JsonObject container(ConfigLayout.Place place) {
        return place.onTop() ? this.getStorage() : section(place.section());
    }

    /** {@link ConfigLayout#complete} has made every section an object. */
    private JsonObject section(String name) {
        return this.getStorage().getAsJsonObject(name);
    }
}
