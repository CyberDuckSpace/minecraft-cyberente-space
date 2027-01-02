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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.persistence.PersistentDataType;

/**
 * Remembers the station of a world in the world's PersistentDataContainer, so it is built only once and an
 * interrupted build goes on at the same place. On the global region.
 */
public final class StationMarker {

    private static final int FIELDS = 5;

    private final NamespacedKey key;

    /** @param name of the building, for its mark on the world */
    public StationMarker(String name) {
        this.key = SpaceKeys.of(name);
    }

    /** How a main station is built. A finished one stays as it is; its number is saved in the world. */
    public enum Version {
        /** From before there was a {@link StorageRoom}. */
        WITHOUT_STORAGE_ROOM,
        /** From before there was the large one: its wings are added later. */
        SMALL,
        /** With all wings and more, see {@link StationLayout}. */
        LARGE;

        /** How new ones are built. */
        static final Version NEWEST = LARGE;

        /** All that older worlds say about one that is not finished. */
        private static final int UNFINISHED = 0;

        private static Version of(int state) {
            return state == UNFINISHED ? SMALL : values()[Math.min(Math.abs(state), values().length) - 1];
        }

        /** In the last field: below zero until it is finished. */
        private int state(boolean done) {
            return done ? ordinal() + 1 : -ordinal() - 1;
        }
    }

    /**
     * The station of a world.
     *
     * @param floor its height
     * @param done whether it is finished
     * @param version only for main stations
     */
    public record Entry(StationSite site, int floor, boolean done, Version version) {

        public Entry(StationSite site, int floor, boolean done) {
            this(site, floor, done, Version.NEWEST);
        }

        public Entry finished() {
            return new Entry(this.site, this.floor, true, this.version);
        }

        public boolean hasStorageRoom() {
            return this.version != Version.WITHOUT_STORAGE_ROOM;
        }

        boolean isLarge() {
            return this.version == Version.LARGE;
        }
    }

    public Optional<Entry> read(World world) {
        int[] data = world.getPersistentDataContainer().get(this.key, PersistentDataType.INTEGER_ARRAY);
        if (data == null || data.length != FIELDS) return Optional.empty();
        return Optional.of(
                new Entry(new StationSite(data[0], data[2], data[3] != 0), data[1], data[4] > 0, Version.of(data[4])));
    }

    public void write(World world, Entry entry) {
        StationSite site = entry.site();
        int state = entry.version().state(entry.done());
        int[] data = {site.x(), entry.floor(), site.z(), site.atSpawn() ? 1 : 0, state};
        world.getPersistentDataContainer().set(this.key, PersistentDataType.INTEGER_ARRAY, data);
    }
}
