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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the storage of the stations together. */
public final class StorageModule {

    private final PluginDatabase connection;
    private final StorageDatabase database;
    private final StorageDesk desk;

    /** Opens the database, blocks until connected or failed. */
    public StorageModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases) {
        Logger logger = plugin.getLogger();
        Path folder = plugin.getDataFolder().toPath();
        BooleanSupplier enabled = features.when(Feature.STORAGE);
        this.connection = core.getDatabases().openFor(plugin, StorageDatabase.ENTITIES);
        this.database = new StorageDatabase(this.connection, server(folder));
        this.desk = new StorageDesk(logger, scheduler, messages, this.database, enabled);
        StorageTill till = new StorageTill(
                logger, scheduler, messages, this.database, StorageConfig.load(folder, logger), core::getMoney);
        StorageMenu menu = new StorageMenu(scheduler, messages, this.database, bases, till, this.desk);
        listen(plugin, new StorageListener(messages, bases, menu, this.desk, enabled));
        // Also while it is off: something may be left from before
        StorageRecovery recovery = new StorageRecovery(scheduler, this.database, this.desk);
        listen(plugin, recovery);
        recovery.start();
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private static String server(Path folder) {
        try {
            return StorageRecovery.server(folder);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read or write " + StorageRecovery.SERVER_FILE, ex);
        }
    }

    /** For other parts that have items for a player. */
    public StorageService service() {
        return this.database;
    }

    /** After the scheduler: closes what is open and lets the work finish. */
    public void close() {
        this.desk.shutdown();
        this.connection.close();
    }
}
