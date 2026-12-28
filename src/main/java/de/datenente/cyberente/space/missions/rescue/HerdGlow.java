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
package de.datenente.cyberente.space.missions.rescue;

import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionBoard;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The light around the stray cows, only for those who look for them. The server can only let an animal glow for everybody.
 * So each cow has a shadow in the same place: an invisible cow that glows, which only they get to see. Bedrock has no such
 * light, those players get sparks above the cow.
 */
public final class HerdGlow {

    /** A shadow, for whoever finds one that belongs to nobody. */
    static final NamespacedKey KEY = SpaceKeys.of("rescue_glow");

    private static final int MOVE_TICKS = 2;
    private static final int VIEWER_TICKS = 20;
    private static final int SPARKS = 4;

    /** A little smaller than the cow: whoever clicks or shoots hits the cow. */
    private static final double SIZE = 0.95;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final BedrockPlayers bedrock;
    private final boolean folia;
    private final MissionBoard board;

    /** By the cow. */
    private final Map<UUID, Cow> shadows = new ConcurrentHashMap<>();

    public HerdGlow(Plugin plugin, TaskScheduler scheduler, BedrockPlayers bedrock, boolean folia, MissionBoard board) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.bedrock = bedrock;
        this.folia = folia;
        this.board = board;
    }

    /** On the region of the cow. It ends with it. */
    void follow(Mob cow, StrayMark mark) {
        Cow shadow = cow.getWorld().spawn(cow.getLocation(), Cow.class, HerdGlow::prepare);
        this.shadows.put(cow.getUniqueId(), shadow);
        int[] ticks = {0};
        this.scheduler.runOnTimer(
                cow,
                task -> {
                    if (!shadow.isValid() || !cow.isValid()) {
                        task.cancel();
                        end(cow);
                        return;
                    }
                    if (!shadow.getLocation().equals(cow.getLocation())) move(shadow, cow.getLocation());
                    if (ticks[0] % VIEWER_TICKS == 0) show(cow, shadow, this.board.workers(mark.owner(), mark.stage()));
                    ticks[0] += MOVE_TICKS;
                },
                null,
                1L,
                MOVE_TICKS);
    }

    private static void prepare(Cow shadow) {
        shadow.setVisibleByDefault(false);
        shadow.setPersistent(false);
        shadow.setInvisible(true);
        shadow.setGlowing(true);
        shadow.setAI(false);
        shadow.setGravity(false);
        shadow.setSilent(true);
        shadow.setInvulnerable(true);
        shadow.setCollidable(false);
        shadow.setAdult();
        AttributeInstance scale = shadow.getAttribute(Attribute.SCALE);
        if (scale != null) scale.setBaseValue(SIZE);
        shadow.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
    }

    private void move(Entity shadow, Location place) {
        // Within one region that is done at once as well
        if (this.folia) shadow.teleportAsync(place);
        else shadow.teleport(place);
    }

    /** Whoever joined or left the mission meanwhile sees it from now on, or not any more. Others come near first (Folia). */
    private void show(Mob cow, Cow shadow, List<UUID> workers) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!Bukkit.isOwnedByCurrentRegion(player)) continue;
            boolean isLooking = workers.contains(player.getUniqueId());
            if (this.bedrock.isBedrock(player)) {
                if (isLooking && player.getWorld().equals(cow.getWorld())) {
                    Location above = cow.getLocation().add(0, cow.getHeight() + 0.4, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, above, SPARKS, 0.3, 0.2, 0.3, 0);
                }
            } else if (isLooking) {
                player.showEntity(this.plugin, shadow);
            } else {
                player.hideEntity(this.plugin, shadow);
            }
        }
    }

    /** The cow is dead, picked up or unloaded. From any thread. */
    void end(Entity cow) {
        Cow shadow = this.shadows.remove(cow.getUniqueId());
        if (shadow != null) this.scheduler.runOn(shadow, shadow::remove, null);
    }
}
