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
package de.datenente.cyberente.space.flags;

import de.datenente.cyberente.configuration.BoundedConfig;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * {@code plugins/CyberEnte-Space/flag-settings.json}: limits of the flags. Read on start; values outside their range are
 * clamped (logged once), the file keeps what was written. {@link FlagTakeover} writes it first.
 */
final class FlagSettings extends BoundedConfig<FlagSettingsObject> {

    static final String FILE_NAME = "flag-settings.json";

    // region Ranges
    static final int MAX_FLAGS_PER_CHUNK = 256;
    static final int MAX_DISPLAYS = 1024;
    static final int MAX_UPDATE_PERIOD = 20;
    static final int MIN_DESIGN_SIZE = 8;
    static final int MAX_DESIGN_SIZE = 256;
    static final double MAX_LENGTH = 32.0;
    static final double MAX_HEIGHT = 32.0;
    static final int MAX_PRICE = 1_000_000;
    // endregion

    FlagSettings(Logger logger, Path dataDirectory) {
        super(logger, dataDirectory, FlagSettingsObject.class, FILE_NAME);
    }

    @Override
    public void loadContent() {
        // Keys of newer versions show up in the file
        this.save();
    }

    int maxPerChunk() {
        return bounded("maxPerChunk", this.getStorage().getMaxPerChunk(), 1, MAX_FLAGS_PER_CHUNK);
    }

    int maxDisplays() {
        return bounded("maxDisplays", this.getStorage().getMaxDisplays(), 1, MAX_DISPLAYS);
    }

    int updatePeriod() {
        return bounded("updatePeriod", this.getStorage().getUpdatePeriod(), 1, MAX_UPDATE_PERIOD);
    }

    int maxDesignSize() {
        return bounded("maxDesignSize", this.getStorage().getMaxDesignSize(), MIN_DESIGN_SIZE, MAX_DESIGN_SIZE);
    }

    FlagPrices prices() {
        return new FlagPrices(
                bounded("priceSmall", this.getStorage().getPriceSmall(), 1, MAX_PRICE),
                bounded("priceMedium", this.getStorage().getPriceMedium(), 1, MAX_PRICE),
                bounded("priceLarge", this.getStorage().getPriceLarge(), 1, MAX_PRICE));
    }

    FlagItem.Limits itemLimits() {
        return new FlagItem.Limits(
                bounded("maxLength", this.getStorage().getMaxLength(), FlagItem.MIN_LENGTH, MAX_LENGTH),
                bounded("maxHeight", this.getStorage().getMaxHeight(), FlagItem.MIN_HEIGHT, MAX_HEIGHT));
    }
}
