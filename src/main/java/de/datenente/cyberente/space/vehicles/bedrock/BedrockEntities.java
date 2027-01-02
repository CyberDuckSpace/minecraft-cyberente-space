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
package de.datenente.cyberente.space.vehicles.bedrock;

import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.plugin.Plugin;

/**
 * Turns an entity of the server into an own entity for Bedrock players. It replaces what they get to see, the entity on
 * the server stays what it is.
 */
public interface BedrockEntities {

    /** No Geyser on this server, or its extension is missing: everybody keeps the armor stand. */
    BedrockEntities NONE = new BedrockEntities() {
        @Override
        public boolean isAvailable() {
            return false;
        }

        @Override
        public void replace(UUID entity, Supplier<BedrockCar> look, Consumer<UUID> replaced) {}

        @Override
        public void update(UUID entity, BedrockCar look, Set<UUID> viewers) {}

        @Override
        public void forget(UUID entity) {}
    };

    /**
     * Looks for Geyser and its extension, not before the first tick. Never fails: without them there is just nothing to replace.
     *
     * @param enabled whether an admin wants it at the moment
     * @param hasPack whether the game of this player has the pictures of the car; asked on any thread
     * @param onFailure everybody needs the old look again; on any thread
     */
    static BedrockEntities find(Plugin plugin, BooleanSupplier enabled, Predicate<UUID> hasPack, Runnable onFailure) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Geyser-Spigot")) return NONE;
        try {
            return GeyserEntities.start(plugin, enabled, hasPack, onFailure);
        } catch (LinkageError | RuntimeException exception) {
            // Older than its interface for entities, or that has changed
            plugin.getLogger().log(Level.INFO, "This Geyser has no own entities for cars: {0}", exception.toString());
            return NONE;
        }
    }

    /** Whether it can replace anything. False while it is switched off, and as soon as something went wrong once. */
    boolean isAvailable();

    /**
     * From now on this entity looks like the car.
     *
     * @param look how the car looks when somebody gets to see it; asked on any thread
     * @param replaced gets each player who sees the car instead, on any thread
     */
    void replace(UUID entity, Supplier<BedrockCar> look, Consumer<UUID> replaced);

    /** The car looks different for these players. */
    void update(UUID entity, BedrockCar look, Set<UUID> viewers);

    void forget(UUID entity);
}
