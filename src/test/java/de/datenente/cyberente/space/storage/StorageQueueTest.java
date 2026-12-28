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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class StorageQueueTest {

    private static final UUID ANNA = new UUID(0, 1);
    private static final UUID BEN = new UUID(0, 2);

    private final StorageQueue queue = new StorageQueue();
    private final List<String> started = new ArrayList<>();

    private CompletableFuture<String> submit(UUID player, String name, CompletableFuture<String> work) {
        return this.queue.submit(player, () -> {
            this.started.add(name);
            return work;
        });
    }

    @Test
    void theWorkOfOnePlayerWaitsForThatBefore() {
        CompletableFuture<String> first = new CompletableFuture<>();
        submit(ANNA, "save", first);
        CompletableFuture<String> second = submit(ANNA, "open", CompletableFuture.completedFuture("done"));
        submit(BEN, "ben", CompletableFuture.completedFuture(""));
        assertEquals(List.of("save", "ben"), this.started);
        assertFalse(second.isDone());
        first.complete("");
        assertEquals(List.of("save", "ben", "open"), this.started);
        assertEquals("done", second.join());
    }

    @Test
    void afterAFailureItGoesOn() {
        CompletableFuture<String> first = new CompletableFuture<>();
        submit(ANNA, "save", first);
        CompletableFuture<String> second = submit(ANNA, "again", CompletableFuture.completedFuture("done"));
        first.completeExceptionally(new IllegalStateException("no database"));
        assertEquals("done", second.join());
    }

    @Test
    void theEndWaitsForEverything() {
        assertTrue(this.queue.await(0));
        CompletableFuture<String> work = new CompletableFuture<>();
        submit(ANNA, "save", work);
        assertFalse(this.queue.await(0));
        work.completeExceptionally(new IllegalStateException("no database"));
        assertTrue(this.queue.await(1));
    }
}
