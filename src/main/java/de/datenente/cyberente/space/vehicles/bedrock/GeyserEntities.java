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

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.cloudburstmc.math.vector.Vector3f;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.connection.GeyserConnection;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.entity.data.GeyserEntityDataTypes;
import org.geysermc.geyser.api.entity.property.BatchPropertyUpdater;
import org.geysermc.geyser.api.entity.property.GeyserEntityProperty;
import org.geysermc.geyser.api.entity.type.GeyserEntity;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.java.ServerSpawnEntityEvent;

/**
 * Own entities through Geyser. Its interface for that is experimental and may change with any version, so after the first
 * error everybody keeps the armor stand. Without Geyser this class cannot even be loaded, so only {@link BedrockEntities#find} may name it.
 */
final class GeyserEntities implements BedrockEntities {

    /** On the ground below the seat, like the car on the server. */
    private static final Vector3f SEAT = Vector3f.ZERO;

    private record Replacement(Supplier<BedrockCar> look, Consumer<UUID> replaced) {}

    private final Logger logger;
    private final CustomEntityDefinition definition;
    private final BooleanSupplier enabled;
    private final Predicate<UUID> hasPack;
    private final Runnable onFailure;
    private final Map<UUID, Replacement> replacements = new ConcurrentHashMap<>();
    private volatile boolean broken;
    private volatile boolean packMissing;

    private GeyserEntities(
            Logger logger,
            CustomEntityDefinition definition,
            BooleanSupplier enabled,
            Predicate<UUID> hasPack,
            Runnable onFailure) {
        this.logger = logger;
        this.definition = definition;
        this.enabled = enabled;
        this.hasPack = hasPack;
        this.onFailure = onFailure;
    }

    /** Fails with a {@link LinkageError} without Geyser or with an old one, see {@link BedrockEntities#find}. */
    static BedrockEntities start(Plugin plugin, BooleanSupplier enabled, Predicate<UUID> hasPack, Runnable onFailure) {
        CustomEntityDefinition definition = CustomEntityDefinition.of(BedrockCar.ID);
        if (!definition.registered()) return NONE;
        GeyserEntities entities = new GeyserEntities(plugin.getLogger(), definition, enabled, hasPack, onFailure);
        GeyserApi.api()
                .eventBus()
                .subscribe(EventRegistrar.of(plugin), ServerSpawnEntityEvent.class, entities::onSpawn);
        return entities;
    }

    @Override
    public boolean isAvailable() {
        return !this.broken && this.enabled.getAsBoolean();
    }

    @Override
    public void replace(UUID entity, Supplier<BedrockCar> look, Consumer<UUID> replaced) {
        this.replacements.put(entity, new Replacement(look, replaced));
    }

    @Override
    public void forget(UUID entity) {
        this.replacements.remove(entity);
    }

    private void onSpawn(ServerSpawnEntityEvent event) {
        Replacement replacement = this.replacements.get(event.uuid());
        if (replacement == null || !isAvailable()) return;
        UUID viewer = event.connection().javaUuid();
        try {
            if (!this.hasPack.test(viewer)) {
                reportMissingPack();
                return;
            }
            event.definition(this.definition);
            event.preSpawnConsumer(entity -> prepare(entity, replacement, viewer));
        } catch (LinkageError | RuntimeException exception) {
            fail(exception);
        }
    }

    private void prepare(GeyserEntity entity, Replacement replacement, UUID viewer) {
        try {
            // The entity on the server is a text without text, Geyser makes those invisibly small
            entity.override(GeyserEntityDataTypes.SCALE, 1f);
            entity.override(GeyserEntityDataTypes.SEAT_OFFSET, SEAT);
            write(entity, replacement.look().get());
            replacement.replaced().accept(viewer);
        } catch (LinkageError | RuntimeException exception) {
            fail(exception);
        }
    }

    @Override
    public void update(UUID entity, BedrockCar look, Set<UUID> viewers) {
        if (this.broken) return;
        try {
            for (UUID viewer : viewers) {
                GeyserConnection connection = GeyserApi.api().connectionByUuid(viewer);
                GeyserEntity shown =
                        connection == null ? null : connection.entities().byUuid(entity);
                // Too far away at the moment, or not there yet
                if (shown != null && shown.definition().equals(this.definition)) write(shown, look);
            }
        } catch (LinkageError | RuntimeException exception) {
            fail(exception);
        }
    }

    private void write(GeyserEntity entity, BedrockCar look) {
        entity.updatePropertiesBatched(
                properties -> {
                    for (GeyserEntityProperty<?> property : this.definition.properties())
                        set(properties, property, look);
                },
                false);
    }

    @SuppressWarnings("unchecked")
    private static void set(BatchPropertyUpdater properties, GeyserEntityProperty<?> property, BedrockCar look) {
        Object value = switch (property.identifier().toString()) {
            case BedrockCar.COLOR -> look.color();
            case BedrockCar.SPEED -> look.speed();
            case BedrockCar.DRIVEN -> look.has(BedrockSignal.DRIVEN);
            case BedrockCar.DARK -> look.has(BedrockSignal.DARK);
            case BedrockCar.BRAKING -> look.has(BedrockSignal.BRAKING);
            case BedrockCar.BITE -> look.bite();
            // Of a newer extension
            default -> null;
        };
        if (value != null) properties.update((GeyserEntityProperty<Object>) property, value);
    }

    private void reportMissingPack() {
        if (this.packMissing) return;
        this.packMissing = true;
        this.logger.warning(
                "A Bedrock player keeps the old look of the cars: Geyser has not given him the resource pack "
                        + BedrockCar.FIRST_PACK + " or newer");
    }

    private void fail(Throwable cause) {
        if (this.broken) return;
        this.broken = true;
        this.logger.log(
                Level.WARNING, "Bedrock players keep the old look of the cars, Geyser cannot show them:", cause);
        this.onFailure.run();
    }
}
