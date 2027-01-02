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
package de.datenente.cyberente.servertest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Runs the checks once the server is up, writes {@code server-test.txt} and stops the server. The same class is in all
 * plugins of CyberEnte; only the checks differ.
 */
public abstract class ServerTestPlugin extends JavaPlugin {

    protected static final boolean DATABASE = Boolean.getBoolean("servertest.database");

    private static final long START_DELAY_TICKS = 60L;
    private static final long TIMEOUT_SECONDS = 30L;
    private static final long POLL_MILLIS = 50L;

    /** For the checks that always run. */
    private static final String NO_GROUP = "-";

    /** Only these groups, for working on them; everything if it is empty. */
    private static final Set<String> CHOSEN = names("servertest.only");

    /** The groups of all shards together, see shards.json; empty if this project has none. */
    private static final Set<String> SHARDED = names("servertest.sharded");

    private final List<String> results = new CopyOnWriteArrayList<>();

    /** See {@link #expectErrors}. */
    private final List<String> expectedErrors = new CopyOnWriteArrayList<>();

    /** Every group there is, also those that do not run. */
    private final Set<String> groups = Collections.synchronizedSet(new LinkedHashSet<>());

    /** The group whose checks run, also on the threads that it starts. */
    private final ThreadLocal<Group> current = new InheritableThreadLocal<>();

    private record Group(String name, AtomicInteger checks) {}

    /** A check; everything it throws is a failure. */
    @FunctionalInterface
    protected interface Check {
        void run() throws Exception;
    }

    /** The checks, on a thread of their own: use {@link #onServer} for everything of the world. */
    protected abstract void checks();

    @Override
    public void onEnable() {
        for (Plugin plugin : getServer().getPluginManager().getPlugins()) {
            if (plugin.getName().startsWith("CyberEnte")) recordErrors(plugin);
        }
        getServer()
                .getGlobalRegionScheduler()
                .runDelayed(
                        this,
                        start -> getServer().getAsyncScheduler().runNow(this, task -> runChecks()),
                        START_DELAY_TICKS);
    }

    private static Set<String> names(String property) {
        return Stream.of(System.getProperty(property, "").split(","))
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    private void runChecks() {
        try {
            counted(NO_GROUP, this::checks);
            finishGroups();
        } catch (Throwable failure) {
            // Outside of a check: without this the checks after it would be missing and nobody would notice
            getLogger().log(Level.WARNING, "The checks stopped", failure);
            this.results.add("FAIL the checks stopped: " + failure);
        } finally {
            write();
            getServer().getGlobalRegionScheduler().execute(this, getServer()::shutdown);
        }
    }

    private void recordErrors(Plugin plugin) {
        plugin.getLogger().addHandler(new Handler() {
            @Override
            public void publish(LogRecord log) {
                if (log.getLevel().intValue() >= Level.SEVERE.intValue() && !isExpected(log.getMessage())) {
                    ServerTestPlugin.this.results.add("FAIL error in the log: " + log.getMessage());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
    }

    /**
     * For a check in which something has to go wrong: errors in the log with this in them are no failure.
     *
     * @param part only found in those, such as a random id
     */
    final void expectErrors(String part) {
        this.expectedErrors.add(part);
    }

    private boolean isExpected(String error) {
        return this.expectedErrors.stream().anyMatch(error::contains);
    }

    /** Other groups that have to run before this one, as it needs what they leave behind. */
    protected Set<String> needs(String group) {
        return Set.of();
    }

    /** Checks that can be chosen with {@code -PtestOnly}; without it all groups run. */
    protected final void group(String name, Runnable checks) {
        this.groups.add(name);
        if (CHOSEN.isEmpty() || CHOSEN.stream().anyMatch(chosen -> isNeeded(name, chosen))) counted(name, checks);
    }

    /** Adds how many checks it were and how long they took: the sum of all shards must not be less than everything. */
    private void counted(String name, Runnable checks) {
        long start = System.nanoTime();
        Group outer = this.current.get();
        Group group = new Group(name, new AtomicInteger());
        this.current.set(group);
        try {
            checks.run();
        } finally {
            this.current.set(outer);
            this.results.add(String.format(
                    Locale.ROOT, "GROUP %s %d %.1f", name, group.checks().get(), seconds(start)));
        }
    }

    private static double seconds(long start) {
        return (System.nanoTime() - start) / 1e9;
    }

    private boolean isNeeded(String name, String chosen) {
        return name.equals(chosen) || needs(chosen).stream().anyMatch(other -> isNeeded(name, other));
    }

    /** A typing error must not look like a passed test, and a part not like everything. */
    private void finishGroups() {
        if (!SHARDED.isEmpty()) {
            for (String group : this.groups) {
                if (!SHARDED.contains(group))
                    this.results.add("FAIL no shard runs the group " + group + ", see shards.json");
            }
            for (String group : SHARDED) {
                if (!this.groups.contains(group)) this.results.add("FAIL shards.json has an unknown group " + group);
            }
        }
        if (CHOSEN.isEmpty()) return;
        this.results.add("ONLY " + String.join(", ", new TreeSet<>(CHOSEN)) + ", not the complete test");
        for (String chosen : CHOSEN) {
            if (!this.groups.contains(chosen)) {
                this.results.add("FAIL no group " + chosen + ", there are " + this.groups);
            }
        }
    }

    /**
     * Runs rows of checks at the same time, and waits for all of them. Only for what has nothing to do with each other: other
     * places, other players, and no switch of the server.
     */
    protected final void together(List<Runnable> rows) {
        List<CompletableFuture<Void>> running;
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            running = rows.stream()
                    .map(row -> CompletableFuture.runAsync(row, threads))
                    .toList();
        }
        running.forEach(CompletableFuture::join);
    }

    protected final void check(String name, Check check) {
        long start = System.nanoTime();
        String result;
        try {
            check.run();
            result = "PASS " + name;
        } catch (Exception | LinkageError | AssertionError failure) {
            getLogger().log(Level.WARNING, name, failure);
            result = "FAIL " + name + ": " + failure;
        }
        result += String.format(Locale.ROOT, " (%.1f s)", seconds(start));
        this.current.get().checks().incrementAndGet();
        this.results.add(result);
        // Also there if the time runs out
        getLogger().info(result);
    }

    /** A check this server cannot do; the result names it, so nobody takes it for done. */
    protected final void skip(String name, String reason) {
        this.results.add("SKIP " + name + ": " + reason);
    }

    protected static void isTrue(boolean condition, String otherwise) {
        if (!condition) throw new AssertionError(otherwise);
    }

    /** Runs {@code action} on the global region and waits for it. */
    protected final <T> T onServer(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        getServer().getGlobalRegionScheduler().execute(this, () -> complete(result, action));
        return await(result);
    }

    /** Runs {@code action} on the region of the place and waits for it. */
    protected final <T> T onRegion(Location place, Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        getServer().getRegionScheduler().execute(this, place, () -> complete(result, action));
        return await(result);
    }

    /** Hands on what the action returns or throws, also a failed {@link #isTrue}. */
    protected static <T> void complete(CompletableFuture<T> result, Callable<T> action) {
        try {
            result.complete(action.call());
        } catch (Exception | LinkageError | AssertionError failure) {
            result.completeExceptionally(failure);
        }
    }

    /** What the sender of a command with all permissions is told at once. */
    protected final String answer(String command) throws Exception {
        StringBuilder answer = new StringBuilder();
        onServer(() -> {
            CommandSender sender = getServer()
                    .createCommandSender(line -> answer.append(
                                    PlainTextComponentSerializer.plainText().serialize(line))
                            .append('\n'));
            return getServer().dispatchCommand(sender, command);
        });
        return answer.toString();
    }

    /** Whether the server knows the command: a feature that is off takes its commands along. */
    protected final boolean isUsable(String command) throws Exception {
        return onServer(() -> getServer().dispatchCommand(getServer().createCommandSender(line -> {}), command));
    }

    /** Waits until something is true that the server does in a later tick. */
    protected static void eventually(Callable<Boolean> condition, String otherwise) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (!condition.call()) {
            isTrue(System.nanoTime() < end, otherwise);
            TimeUnit.MILLISECONDS.sleep(POLL_MILLIS);
        }
    }

    protected static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    protected final void isEnabled(String plugin) {
        isTrue(getServer().getPluginManager().isPluginEnabled(plugin), plugin + " is off");
    }

    private void write() {
        try {
            Files.write(Path.of("server-test.txt"), this.results);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
