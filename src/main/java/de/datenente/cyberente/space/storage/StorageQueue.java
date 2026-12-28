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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** The work in the database for one player, one after the other in the order it came. From any thread. */
final class StorageQueue {

    private final Map<UUID, CompletableFuture<?>> last = new ConcurrentHashMap<>();

    /** The work starts even if that before it failed. */
    @SuppressWarnings("unchecked")
    <T> CompletableFuture<T> submit(UUID player, Supplier<CompletableFuture<T>> work) {
        CompletableFuture<T> next = (CompletableFuture<T>) this.last.compute(player, (id, before) -> {
            if (before == null) return work.get();
            return before.handle((result, error) -> null).thenCompose(ignored -> work.get());
        });
        next.whenComplete((result, error) -> this.last.remove(player, next));
        return next;
    }

    /** @return false if something was still running after that time */
    boolean await(long seconds) {
        CompletableFuture<?>[] running = this.last.values().stream()
                .map(work -> work.handle((result, error) -> null))
                .toArray(CompletableFuture<?>[]::new);
        try {
            CompletableFuture.allOf(running).get(seconds, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (TimeoutException | ExecutionException ex) {
            return false;
        }
    }
}
