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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.space.freight.CargoBox;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Which answer of the database about a box is the newest. Answers can arrive in another order than they were given: every
 * question gets a number before it is asked. Boxes that are gone are remembered until the server stops, so an old answer
 * brings none back. From any thread.
 */
final class BoxBook {

    /** @param question the number of the question */
    private record Page(long version, long question) {}

    private final AtomicLong questions = new AtomicLong();
    private final Map<UUID, Page> pages = new ConcurrentHashMap<>();

    /** Before the database is asked. */
    long question() {
        return this.questions.incrementAndGet();
    }

    /** Whether this is newer than everything heard before. An order changes without a new version of the box. */
    boolean isNews(CargoBox box, long question) {
        Page heard = new Page(box.version(), question);
        return this.pages.merge(
                        box.id(),
                        heard,
                        (before, now) -> now.version() > before.version()
                                        || now.version() == before.version() && now.question() > before.question()
                                ? now
                                : before)
                == heard;
    }
}
