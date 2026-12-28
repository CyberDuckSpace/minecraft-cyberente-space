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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * After a crash or without a database: saves and unlocks what this server still had open, as soon as the database is there,
 * also for players who do not come back.
 */
final class StorageRecovery implements Listener {

    /** Whose locks these are. A copy of a server needs its own, so there the file has to be deleted. */
    static final String SERVER_FILE = "storage-server.txt";

    private static final Pattern SERVER = Pattern.compile("[A-Za-z0-9-]{1,36}");

    private static final long PERIOD_TICKS = 30 * 20;

    private final TaskScheduler scheduler;
    private final StorageDatabase database;
    private final StorageDesk desk;

    /** Whether the locks from before the start are being dealt with. */
    private final AtomicBoolean isDone = new AtomicBoolean();

    StorageRecovery(TaskScheduler scheduler, StorageDatabase database, StorageDesk desk) {
        this.scheduler = scheduler;
        this.database = database;
        this.desk = desk;
    }

    /** The name of this server in the database, made at the first start. */
    static String server(Path dataDirectory) throws IOException {
        Path file = dataDirectory.resolve(SERVER_FILE);
        if (Files.exists(file)) {
            String known = Files.readString(file).strip();
            if (SERVER.matcher(known).matches()) return known;
        }
        String created = UUID.randomUUID().toString();
        Files.createDirectories(dataDirectory);
        Files.writeString(file, created + "\n");
        return created;
    }

    void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    this.desk.retry();
                    unlock();
                },
                1,
                PERIOD_TICKS);
    }

    private void unlock() {
        if (!this.database.isAvailable() || !this.isDone.compareAndSet(false, true)) return;
        this.database.locked().whenComplete((players, error) -> {
            if (error == null) players.forEach(this::unlock);
            else this.isDone.set(false);
        });
    }

    /** On a thread of the database: for players who are not there this reads their file. */
    private void unlock(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) this.desk.recover(uuid, StorageChange.of(uuid, Bukkit.getOfflinePlayer(uuid)));
        else this.scheduler.runOn(player, () -> this.desk.recover(uuid, StorageChange.of(player)), null);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        StorageChange change = StorageChange.of(player);
        if (change != null) this.desk.recover(player.getUniqueId(), change);
    }
}
