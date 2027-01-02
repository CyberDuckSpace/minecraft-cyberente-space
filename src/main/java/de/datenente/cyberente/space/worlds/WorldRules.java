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
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.RoomAir.Breath;
import de.datenente.cyberente.space.vacuum.Vacuum;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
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

    private static final int MARS_JUMP_AMPLIFIER = 1;

    private final Features features;
    private final MoonRules moonRules;
    private final RoomAir air;
    private final Vacuum vacuum;
    private final Consumer<World> refresh;
    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Which rules a player has right now ({@link #rulesOf}); saved, so they end even after a restart or a switch. */
    private final NamespacedKey key = SpaceKeys.of("world_rules");

    /** What the players had around them a moment ago. */
    private final Map<UUID, Breath> breaths = new ConcurrentHashMap<>();

    /** @param refresh looks for finished buildings in a world, on the global region */
    public WorldRules(
            Features features,
            MoonRules moonRules,
            RoomAir air,
            Vacuum vacuum,
            Consumer<World> refresh,
            TaskScheduler scheduler,
            Messages messages) {
        this.features = features;
        this.moonRules = moonRules;
        this.air = air;
        this.vacuum = vacuum;
        this.refresh = refresh;
        this.scheduler = scheduler;
        this.messages = messages;
        features.onChange(Feature.MOON, on -> updateAll());
        features.onChange(Feature.MARS, on -> updateAll());
    }

    /** Rooms with air, finished buildings and a switch: nothing reports them. */
    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    Bukkit.getWorlds().stream().filter(WorldRules::isSpaceWorld).forEach(this.refresh);
                    updateAll();
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    @EventHandler
    public void onWorldChange(WorldChangedEvent event) {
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

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.breaths.remove(event.getPlayer().getUniqueId());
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
                SafeFall.start(this.scheduler, player);
            }
        }
        if (wanted != null) enter(player, wanted);
    }

    /** In tight rooms there is air and players walk as on Earth. */
    private void gravity(Player player, String rules) {
        Breath breath = this.air.breathe(player);
        tell(player, breath);
        if (breath.hasAir()) {
            for (PotionEffectType type : MoonRules.GRAVITY) {
                PotionEffect effect = player.getPotionEffect(type);
                // Potions of the player go on
                if (effect != null && MoonRules.isGravity(effect)) player.removePotionEffect(type);
            }
        } else {
            lighten(player, rules);
        }
        this.vacuum.update(player, breath.hasAir());
    }

    /** Whether there is air changed, or it leaves. */
    private void tell(Player player, Breath breath) {
        Breath before = this.breaths.put(player.getUniqueId(), breath);
        if (breath == Breath.LEAKING) player.sendActionBar(this.messages.text("air.leaking"));
        else if (before != null && before != breath) {
            String text = switch (breath) {
                case AIR, LEAKING -> "air.inside";
                case UNSUPPLIED -> "air.no-generator";
                case NONE -> "air.none";
            };
            player.sendActionBar(this.messages.text(text));
        }
    }

    private static void lighten(Player player, String rules) {
        if (rules.equals(MOON)) MoonRules.gravity(player);
        else MoonRules.renew(player, PotionEffectType.JUMP_BOOST, MARS_JUMP_AMPLIFIER);
    }

    private @Nullable String current(Player player) {
        return player.getPersistentDataContainer().get(this.key, PersistentDataType.STRING);
    }

    /** Moon or Mars. */
    public static boolean isSpaceWorld(World world) {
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
        this.vacuum.leave(player);
        this.breaths.remove(player.getUniqueId());
        player.getPersistentDataContainer().remove(this.key);
        player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.setGameMode(GameMode.SURVIVAL);
    }
}
