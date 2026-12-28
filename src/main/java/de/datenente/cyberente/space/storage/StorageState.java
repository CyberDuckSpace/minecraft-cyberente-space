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
package de.datenente.cyberente.space.storage;

import java.util.concurrent.atomic.AtomicBoolean;
import org.jspecify.annotations.Nullable;

/** What happens with the storage of a player on this server. Without a state nothing is open and all is saved. */
sealed interface StorageState permits StorageState.Opening, StorageState.Settling, StorageView {

    /** A compartment is being loaded. */
    final class Opening implements StorageState {

        private volatile boolean isGivenUp;

        /** It has taken too long; whatever comes now is not shown. */
        void giveUp() {
            this.isGivenUp = true;
        }

        boolean isGivenUp() {
            return this.isGivenUp;
        }
    }

    /** It was closed and the database does not have everything yet. Tried again until it works. */
    final class Settling implements StorageState {

        private final @Nullable StorageChange change;
        private final AtomicBoolean isRunning = new AtomicBoolean();
        private final AtomicBoolean isTold = new AtomicBoolean();

        /** @param change {@code null} if it only has to be unlocked */
        Settling(@Nullable StorageChange change) {
            this.change = change;
        }

        @Nullable StorageChange change() {
            return this.change;
        }

        /** @return false if a try is running */
        boolean begin() {
            return this.isRunning.compareAndSet(false, true);
        }

        void failed() {
            this.isRunning.set(false);
        }

        /** Whether the player has to be told about the problem: once, and only if there is something to save. */
        boolean isNews() {
            return this.change != null && this.isTold.compareAndSet(false, true);
        }
    }
}
