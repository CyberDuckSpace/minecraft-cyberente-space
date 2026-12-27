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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.StationAir;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.Nullable;

/** Game mode and effects of moon and Mars. The items: world groups of CyberEnte. */
public final class WorldRules implements Listener {

    static final String MOON = "moon";
    /** Not only "mars": up to 0.2.3 that was a creative world, players there get the new rules. */
    static final String MARS = "mars_survival";

    private static final long PERIOD_TICKS = 20L;

    /** Slow falling for players whose world lost its rules. */
    private static final int SAFE_FALL_TICKS = 60 * 20;

    private final Features features;
    private final MoonRules moonRules;
    private final StationAir air;
    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Which rules a player has right now ({@link #rulesOf}); saved, so they end even after a restart or a switch. */
    private final NamespacedKey key = SpaceKeys.of("world_rules");

    public WorldRules(
            Features features, MoonRules moonRules, StationAir air, TaskScheduler scheduler, Messages messages) {
        this.features = features;
        this.moonRules = moonRules;
        this.air = air;
        this.scheduler = scheduler;
        this.messages = messages;
        features.onChange(Feature.MOON, on -> updateAll());
        features.onChange(Feature.MARS, on -> updateAll());
    }

    /** Folia reports no world changes: there the rules follow within a second. */
    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    Bukkit.getWorlds().stream().filter(WorldRules::isSpaceWorld).forEach(this.air::refresh);
                    updateAll();
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        // Somebody who was there before the rules were saved on the player
        if (current(player) == null && rulesOf(event.getFrom()) != null) leave(player);
        update(player);
        String rules = rulesOf(player.getWorld());
        if (rules == null) return;
        this.messages.send(player, rules.equals(MOON) ? "worlds.welcome-moon" : "worlds.welcome-mars");
    }

    /** The world may have been switched while the player was offline. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        update(event.getPlayer());
    }

    private void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> update(player), null);
        }
    }

    /** Gives the player the rules of their world, if they do not have them already. On the player's thread. */
    void update(Player player) {
        String current = current(player);
        String wanted = rulesOf(player.getWorld());
        if (Objects.equals(current, wanted)) {
            if (wanted != null) gravity(player, wanted);
            return;
        }
        if (current != null) {
            leave(player);
            // The world was switched off around the player, maybe in mid-air
            if (isSpaceWorld(player.getWorld()) && wanted == null) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, SAFE_FALL_TICKS, 0));
            }
        }
        if (wanted != null) enter(player, wanted);
    }

    /** In the stations there is air and players walk as on Earth. */
    private void gravity(Player player, String rules) {
        if (this.air.isInside(player.getLocation())) {
            for (PotionEffectType type : MoonRules.GRAVITY) {
                PotionEffect effect = player.getPotionEffect(type);
                // Potions of the player go on
                if (effect != null && effect.isInfinite()) player.removePotionEffect(type);
            }
        } else if (!player.hasPotionEffect(PotionEffectType.JUMP_BOOST)) {
            lighten(player, rules);
        }
    }

    private static void lighten(Player player, String rules) {
        if (rules.equals(MOON)) MoonRules.gravity(player);
        else player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, PotionEffect.INFINITE_DURATION, 1));
    }

    private @Nullable String current(Player player) {
        return player.getPersistentDataContainer().get(this.key, PersistentDataType.STRING);
    }

    private static boolean isSpaceWorld(World world) {
        return MoonRules.isMoon(world) || world.getGenerator() instanceof MarsGenerator;
    }

    /** The rules of a world, null if it has none at the moment. */
    private @Nullable String rulesOf(World world) {
        if (MoonRules.isMoon(world)) return this.features.isOn(Feature.MOON) ? MOON : null;
        return world.getGenerator() instanceof MarsGenerator && this.features.isOn(Feature.MARS) ? MARS : null;
    }

    private void enter(Player player, String rules) {
        player.getPersistentDataContainer().set(this.key, PersistentDataType.STRING, rules);
        if (rules.equals(MOON)) {
            this.moonRules.enter(player);
            return;
        }
        lighten(player, rules);
        player.setGameMode(GameMode.SURVIVAL);
    }

    private void leave(Player player) {
        player.getPersistentDataContainer().remove(this.key);
        player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.setGameMode(GameMode.SURVIVAL);
    }
}
