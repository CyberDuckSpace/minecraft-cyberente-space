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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.space.modes.MinigameMode;
import java.util.logging.Logger;

/** The islands as a mode of Core: every world with islands is in it. */
final class LuckyMode {

    /** Never change it: inventories and money are saved with it. */
    static final PlayMode MODE = new PlayMode("lucky_block");

    private LuckyMode() {}

    /** @param name for players */
    static MinigameMode create(Logger logger, PlayModes modes, WorldsConfig worlds, String name) {
        return new MinigameMode(
                logger,
                modes,
                worlds,
                new MinigameMode.Kind(
                        MODE,
                        name,
                        world -> LuckyGenerator.TYPE.equalsIgnoreCase(
                                worlds.getWorld(world).getGenerator()),
                        LuckyGenerator::hasIslands));
    }
}
