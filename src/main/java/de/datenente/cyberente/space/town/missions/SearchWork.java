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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * The hidden feathers. One lies there while somebody who looks for it is near, and only they see it. It is not saved: if it is
 * lost or unloaded, it appears again.
 */
final class SearchWork implements FieldWork, Listener {

    /** The step it belongs to; also keeps it from becoming one with other items. */
    private static final NamespacedKey STEP = SpaceKeys.of("town_feather");

    /** This close to it it appears (blocks). */
    private static final double APPEARING = 40;

    /** From here it sparkles. */
    private static final double SPARKLING = 8;

    /** Nobody looks for it any more: longer than {@code MissionField} takes to ask again. */
    private static final long ALONE_NANOS = 5_000_000_000L;

    private static final long CHECK_TICKS = 40L;

    /** How close the player is, for the hint. */
    enum Heat {
        HOT(10, "town.mission.search.hot"),
        WARM(20, "town.mission.search.warm"),
        COLD(38, "town.mission.search.cold"),
        FREEZING(Double.MAX_VALUE, "town.mission.search.freezing");

        private final double below;
        private final String textKey;

        Heat(double below, String textKey) {
            this.below = below;
            this.textKey = textKey;
        }

        static Heat at(double distance) {
            for (Heat heat : values()) if (distance < heat.below) return heat;
            return FREEZING;
        }
    }

    /** @param wanted when somebody looked for it the last time */
    private record Feather(Item item, long wanted) {}

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Missions missions;

    /** By the id of the step. */
    private final Map<String, Feather> feathers = new ConcurrentHashMap<>();

    SearchWork(Plugin plugin, TaskScheduler scheduler, Messages messages, Missions missions) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.messages = messages;
        this.missions = missions;
    }

    // region Looking
    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof SearchTask task) || !task.isOpen()) return;
        Location hidden = task.hidden(assignment, player.getWorld()).orElse(null);
        if (hidden == null || !player.getWorld().equals(hidden.getWorld())) return;
        double distance = player.getLocation().distance(hidden);
        if (!isInTown(task, player)) return;
        player.sendActionBar(this.messages.text(Heat.at(distance).textKey));
        if (distance > APPEARING) return;
        String step = assignment.stepId();
        Feather feather =
                this.feathers.computeIfPresent(step, (key, old) -> new Feather(old.item(), System.nanoTime()));
        if (feather == null) {
            this.scheduler.runAt(hidden, () -> appear(step, hidden));
            return;
        }
        player.showEntity(this.plugin, feather.item());
        if (distance < SPARKLING) {
            player.spawnParticle(Particle.END_ROD, hidden.clone().add(0, 0.6, 0), 3, 0.2, 0.3, 0.2, 0.01);
        }
    }

    private static boolean isInTown(SearchTask task, Player player) {
        return task.spots()
                .town(player.getWorld())
                .filter(town -> town.isInside(player.getLocation()))
                .isPresent();
    }

    /** On the region of the place. */
    private void appear(String step, Location place) {
        if (!place.isChunkLoaded() || this.feathers.containsKey(step)) return;
        ItemStack stack = ItemStack.of(Material.FEATHER);
        stack.editMeta(meta -> {
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(STEP, PersistentDataType.STRING, step);
        });
        Item item = place.getWorld().dropItem(place.clone().add(0, 0.2, 0), stack, SearchWork::prepare);
        this.feathers.put(step, new Feather(item, System.nanoTime()));
        this.scheduler.runOnTimer(
                item,
                task -> {
                    Feather feather = this.feathers.get(step);
                    if (feather != null
                            && feather.item().equals(item)
                            && item.isValid()
                            && System.nanoTime() - feather.wanted() < ALONE_NANOS) return;
                    task.cancel();
                    remove(step, item);
                },
                () -> forget(step, item),
                CHECK_TICKS,
                CHECK_TICKS);
    }

    private static void prepare(Item item) {
        item.setVisibleByDefault(false);
        item.setPersistent(false);
        item.setUnlimitedLifetime(true);
        item.setCanMobPickup(false);
        item.setGravity(false);
        item.setInvulnerable(true);
        item.setVelocity(new Vector());
    }

    private void remove(String step, Item item) {
        forget(step, item);
        item.remove();
    }

    private void forget(String step, Item item) {
        this.feathers.computeIfPresent(step, (key, feather) -> feather.item().equals(item) ? null : feather);
    }
    // endregion

    /** Also with a full inventory. Others walk through it. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(PlayerAttemptPickupItemEvent event) {
        Item item = event.getItem();
        String step = item.getItemStack().getPersistentDataContainer().get(STEP, PersistentDataType.STRING);
        if (step == null) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        this.missions
                .tracked(player.getUniqueId())
                .filter(assignment -> assignment.stepId().equals(step))
                .filter(assignment -> item.isValid())
                .ifPresent(assignment -> {
                    // If it does not count it appears again
                    remove(step, item);
                    this.missions.countStep(player, assignment);
                    SoundGroup.MISSIONS.play(
                            player,
                            player.getLocation(),
                            Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                            SoundCategory.PLAYERS,
                            1f,
                            1.4f);
                });
    }
}
