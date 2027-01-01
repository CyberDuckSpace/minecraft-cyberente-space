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
package de.datenente.cyberente.space.town.residents;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.updater.Version;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** All ducks that are there right now: brings clicks to them, protects them and removes what an earlier start left behind. */
public final class Ducks implements Listener {

    /** On every entity of a duck. */
    public static final NamespacedKey MARK = SpaceKeys.of("town_resident");

    /** What the mark says; another one is from before the restart. */
    private static final String THIS_START = UUID.randomUUID().toString();

    /** The first resource pack with ducks for Bedrock; with an older one they would be invisible. */
    static final Version FIRST_BEDROCK_PACK = Version.of(6, 7, 0);

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final NpcViewers viewers;
    private final Predicate<Player> hasBedrockModels;
    private final DuckVoice voice;

    /** By the entities one can click. */
    private final Map<UUID, DuckBody> bodies = new ConcurrentHashMap<>();

    public Ducks(Plugin plugin, TaskScheduler scheduler, NpcViewers viewers, BedrockPacks packs) {
        this(
                plugin,
                scheduler,
                viewers,
                player -> packs.version(player.getUniqueId(), BedrockPacks.CYBERENTE)
                        .filter(Ducks::isIn)
                        .isPresent());
    }

    /** @param hasBedrockModels whether the game of a Bedrock player has the ducks */
    public Ducks(Plugin plugin, TaskScheduler scheduler, NpcViewers viewers, Predicate<Player> hasBedrockModels) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.hasBedrockModels = hasBedrockModels;
        this.voice = new DuckVoice(viewers);
    }

    static boolean isIn(Version pack) {
        return !FIRST_BEDROCK_PACK.isNewerThan(pack);
    }

    public Plugin plugin() {
        return this.plugin;
    }

    public TaskScheduler scheduler() {
        return this.scheduler;
    }

    public NpcViewers viewers() {
        return this.viewers;
    }

    DuckVoice voice() {
        return this.voice;
    }

    boolean seesBedrockModel(Player player) {
        return this.viewers.bedrock().test(player) && this.hasBedrockModels.test(player);
    }

    // region Entities
    /** Before the entity is in the world: it is protected and never saved. */
    public void mark(Entity entity) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(MARK, PersistentDataType.STRING, THIS_START);
    }

    /** Clicks on this entity count for the duck. */
    void add(Entity entity, DuckBody body) {
        this.bodies.put(entity.getUniqueId(), body);
    }

    void forget(Entity entity) {
        this.bodies.remove(entity.getUniqueId());
    }

    /** From any thread. */
    void remove(Entity entity) {
        this.scheduler.runOn(entity, entity::remove, null);
    }

    private static Optional<String> markOf(Entity entity) {
        return Optional.ofNullable(entity.getPersistentDataContainer().get(MARK, PersistentDataType.STRING));
    }

    /** They are never saved, but a copy of a world or another plugin may bring one back. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        if (markOf(entity).filter(mark -> !mark.equals(THIS_START)).isEmpty()) return;
        remove(entity);
    }

    /** Folia does not end the tasks of an entity whose chunk is unloaded, so its duck would never be gone. */
    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        DuckBody body = this.bodies.get(event.getEntity().getUniqueId());
        if (body != null) body.lose(event.getEntity());
    }
    // endregion

    // region Clicks
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (!protect(event.getRightClicked(), event)) return;
        if (event.getHand() == EquipmentSlot.HAND) click(event.getPlayer(), event.getRightClicked(), false);
    }

    /** The same click again, with the position. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        protect(event.getRightClicked(), event);
    }

    /** Tapping on a phone is an attack. */
    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        if (protect(event.getAttacked(), event)) click(event.getPlayer(), event.getAttacked(), true);
    }

    private void click(Player player, Entity entity, boolean isHit) {
        DuckBody body = this.bodies.get(entity.getUniqueId());
        if (body != null) body.click(player, isHit);
    }
    // endregion

    // region Protection
    /** {@code /kill} still works; the duck comes back. */
    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.KILL) protect(event.getEntity(), event);
    }

    /** Boats take animals along. What a duck carries itself is marked, too. */
    @EventHandler(priority = EventPriority.LOW)
    public void onMount(EntityMountEvent event) {
        if (markOf(event.getMount()).isEmpty()) protect(event.getEntity(), event);
    }

    /** No pressure plate, no trampled field. */
    @EventHandler(priority = EventPriority.LOW)
    public void onStep(EntityInteractEvent event) {
        protect(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPortal(EntityPortalEvent event) {
        protect(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onEffect(EntityPotionEffectEvent event) {
        protect(event.getEntity(), event);
    }

    private static boolean protect(Entity entity, Cancellable event) {
        if (markOf(entity).isEmpty()) return false;
        event.setCancelled(true);
        return true;
    }
    // endregion
}
