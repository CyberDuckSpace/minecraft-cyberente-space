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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.CarViewers;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/** All {@link HeavyObject}s of the server. */
public final class HeavyObjects implements Listener {

    /** Marks every entity they consist of. */
    static final NamespacedKey KEY = SpaceKeys.of("heavy_object");

    /**
     * What they need.
     *
     * @param hands who holds which one
     * @param isProtected places they stay out of
     * @param enabled while it is off all of them disappear
     */
    public record Services(
            Plugin plugin,
            boolean folia,
            TaskScheduler scheduler,
            Messages messages,
            CarViewers viewers,
            LaserHands hands,
            Predicate<Block> isProtected,
            BooleanSupplier enabled) {}

    private final Services services;
    private final Room room;

    /** By the id of their box. */
    private final Map<UUID, HeavyObject> objects = new ConcurrentHashMap<>();

    private final List<HeavyHatch> hatches = new CopyOnWriteArrayList<>();

    public HeavyObjects(Services services) {
        this.services = services;
        this.room = new Room(services.isProtected());
    }

    Services services() {
        return this.services;
    }

    public boolean isEnabled() {
        return this.services.enabled().getAsBoolean();
    }

    // region Coming and going
    /**
     * Puts one into the world. On the region of the place.
     *
     * @param place the middle of its bottom; it sinks from there
     * @return empty if there is no room or another plugin does not want it
     */
    public Optional<HeavyObject> spawn(HeavyKind kind, HeavyOwner owner, Location place) {
        if (!isFree(place.getWorld(), place.toVector(), kind)) return Optional.empty();
        HeavyObject object = new HeavyObject(this, kind, owner, place);
        this.objects.put(object.anchor().getUniqueId(), object);
        if (object.start()) return Optional.of(object);
        object.vanish();
        return Optional.empty();
    }

    HeavyBody body(Location foot, HeavyKind kind) {
        return new HeavyBody(this.services.plugin(), this.services.viewers(), this.services.folia(), foot, kind);
    }

    void forget(HeavyObject object) {
        this.objects.remove(object.anchor().getUniqueId());
    }

    /** Unloaded with its chunk or removed by somebody. */
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        HeavyObject object = this.objects.get(event.getEntity().getUniqueId());
        if (object == null) return;
        if (event.getCause() == EntityRemoveEvent.Cause.UNLOAD) object.gone();
        else object.vanish();
    }

    /** What is not saved stays in the memory for a while and can come back with its chunk. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity.getPersistentDataContainer().has(KEY)) {
                this.services.scheduler().runOn(entity, entity::remove, null);
            }
        }
    }
    // endregion

    // region Room
    /** On the region of the place. */
    boolean isFree(World world, Vector foot, HeavyKind kind) {
        BoundingBox box = HeavyObject.box(foot, kind);
        if (box.getMinY() < world.getMinHeight() || box.getMaxY() > world.getMaxHeight()) return false;
        return this.room.isHere(world, box) && !world.hasCollisionsIn(box) && !this.room.isProtected(world, box);
    }

    boolean isProtected(World world, Vector foot, HeavyKind kind) {
        return this.room.isProtected(world, HeavyObject.box(foot, kind));
    }
    // endregion

    // region Holding
    /** The object this entity belongs to. */
    public Optional<HeavyObject> of(Entity entity) {
        return Optional.ofNullable(this.objects.get(entity.getUniqueId()));
    }

    /** The laser takes hold of it if it may. On the region of both. */
    public void grab(Player player, HeavyObject object) {
        if (player.isInsideVehicle()) {
            this.services.messages().send(player, "gravity.in-vehicle");
        } else if (!object.owner().mayMove(player)) {
            this.services.messages().send(player, "mission.site.foreign");
        } else {
            object.grab(player);
            boolean bedrock = this.services.viewers().isBedrock(player);
            this.services.messages().send(player, bedrock ? "gravity.controls-bedrock" : "gravity.controls");
        }
    }

    void tellStatus(Player player, HeavyKind kind, double distance, int lasers, boolean isRefused) {
        Messages messages = this.services.messages();
        player.sendActionBar(
                isRefused
                        ? messages.text("gravity.protected")
                        : messages.text(
                                "gravity.status",
                                messages.text(kind.nameKey()),
                                Math.round(distance),
                                lasers,
                                kind.lasers()));
    }
    // endregion

    // region Hatches
    public void addHatch(HeavyHatch hatch) {
        this.hatches.add(hatch);
    }

    /** Whether something came out of there. */
    boolean takeOut(Player player, Entity clicked) {
        return this.hatches.stream().anyMatch(hatch -> hatch.takeOut(player, clicked));
    }
    // endregion
}
