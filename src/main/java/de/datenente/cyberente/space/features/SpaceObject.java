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

import com.google.gson.JsonElement;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/** The content of {@code config.json}, see {@link SpaceConfig}. */
@Getter
@Setter
public class SpaceObject {

    int configVersion;

    VehicleOwner vehicleOwner = new VehicleOwner();

    /** Whether a feature ({@link Feature#id}) is on. */
    Map<String, Boolean> features = new LinkedHashMap<>();

    /** Room and prices of the storages, see {@code StorageConfig}; as it is written, so a mistake there spoils nothing else. */
    @Nullable JsonElement storage;

    /** When a vehicle is free for everybody. */
    @Getter
    @Setter
    public static class VehicleOwner {

        /** After its owner has not sat in it for so long. */
        int unusedMinutes = 30;

        /** After its owner has left the server for so long. */
        int awayMinutes = 30;
    }
}
