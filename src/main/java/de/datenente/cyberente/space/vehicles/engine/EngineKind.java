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
package de.datenente.cyberente.space.vehicles.engine;

import org.jspecify.annotations.Nullable;

/** How the engine of a vehicle sounds: with the resource pack, and without it. */
public enum EngineKind {
    CAR("car", null),
    BOAT("boat", null),
    SHIP("ship", new EngineTone("minecraft:block.beacon.ambient", 40, 40, 0.6f, 0.6f, 1.6f, 1.6f)),
    PLANE("plane", new EngineTone("minecraft:entity.minecart.riding", 20, 20, 0.25f, 0.6f, 0.6f, 1.7f));

    private static final String PACK_SOUND = "cyberente:vehicle/engine.";

    private final EngineTone pack;
    private final @Nullable EngineTone plain;

    EngineKind(String id, @Nullable EngineTone plain) {
        // The sound lasts 30 ticks and fades out in the last 8: the next one starts after 22, the faster it plays the
        // sooner
        this.pack = new EngineTone(PACK_SOUND + id, 24, 20, 0.35f, 1f, 0.9f, 1.1f);
        this.plain = plain;
    }

    EngineTone pack() {
        return this.pack;
    }

    /** A sound of Minecraft; null if it stays silent without the pack. */
    @Nullable EngineTone plain() {
        return this.plain;
    }
}
