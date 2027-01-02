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
package de.datenente.cyberente.space.vacuum;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityAirChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jspecify.annotations.Nullable;

/**
 * Moon and Mars have no air (User, 2027-01-01): without a helmet of a space suit players are warned in the protected zones, and
 * outside of them their air runs out as under water, until they die. Rooms with air, cabins and creative mode are safe.
 *
 * <p>Nobody is caught in it: everybody has some time after each arrival and gets a {@link LentHelmet} from the people in the
 * stations, outside of them at once. And whoever has died of it does not die of it again before they were in a safe place.
 */
public final class Vacuum implements Listener {

    /** As much as under water. */
    private static final double DAMAGE = 2;

    /** Who is moved this far has come from somewhere else (blocks). */
    private static final double JOURNEY = 64;

    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Predicate<Location> isProtected;
    private final Settings settings;
    private final VacuumWarning warning;
    private final List<Predicate<Player>> spared = new CopyOnWriteArrayList<>();
    private volatile @Nullable LentHelmet helmet;

    private final Map<UUID, AirLeft> players = new ConcurrentHashMap<>();

    /** Who is out there without air right now. */
    private final Map<UUID, Exposure> exposed = new ConcurrentHashMap<>();

    /** Who has come from somewhere else and is not looked at yet. */
    private final Map<UUID, Boolean> arrived = new ConcurrentHashMap<>();

    /**
     * @param airSeconds until the air outside has run out
     * @param graceSeconds after each arrival, in which it does not run out
     */
    public record Settings(int airSeconds, int graceSeconds) {}

    /** @param isProtected the zones in which nobody suffocates; from any thread */
    public Vacuum(Messages messages, BooleanSupplier enabled, Predicate<Location> isProtected, Settings settings) {
        this.messages = messages;
        this.enabled = enabled;
        this.isProtected = isProtected;
        this.settings = settings;
        this.warning = new VacuumWarning(messages);
    }

    /** Once it is known who lends helmets. */
    public void lendWith(LentHelmet lent) {
        this.helmet = lent;
    }

    /** More players who need no air, for example in a cabin. Asked on their thread. */
    public void spare(Predicate<Player> needsNone) {
        this.spared.add(needsNone);
    }

    // region Each second
    /**
     * A player is on moon or Mars. Once per second, on their thread.
     *
     * @param isInAir whether the room around them has air
     */
    public void update(Player player, boolean isInAir) {
        UUID id = player.getUniqueId();
        if (!this.enabled.getAsBoolean()) {
            if (this.players.containsKey(id)) leave(player);
            return;
        }
        // They have not come to another place yet
        if (player.isDead()) return;
        boolean isNew = this.arrived.remove(id) != null || !this.players.containsKey(id);
        AirLeft left = this.players.computeIfAbsent(id, unknown -> new AirLeft(this.settings.airSeconds()));
        if (isNew) left.arrive(this.settings.graceSeconds());
        Exposure exposure = Exposure.of(isInAir || needsNoAir(player), this.isProtected.test(player.getLocation()));
        this.exposed.put(id, exposure);
        if (exposure != Exposure.OUTSIDE) left.breathe();
        switch (exposure) {
            case SAFE -> this.warning.forget(id);
            case SHELTERED -> this.warning.sheltered(player);
            case OUTSIDE -> {
                if (isNew) lend(player);
                // It is on their head now
                if (wearsHelmet(player)) return;
                suffer(player, left);
            }
        }
    }

    private void suffer(Player player, AirLeft left) {
        AirLeft.Step step = left.hold();
        this.warning.outside(player, left, step);
        if (step == AirLeft.Step.GRACE) return;
        int air = (int) Math.round(player.getMaximumAir() * left.share());
        if (player.getRemainingAir() > air) player.setRemainingAir(air);
        if (step != AirLeft.Step.SUFFOCATING) return;
        SoundGroup.WARNINGS.play(
                player, player.getLocation(), Sound.ENTITY_PLAYER_HURT_DROWN, SoundCategory.PLAYERS, 0.8f, 0.8f);
        player.damage(DAMAGE, DamageSource.builder(DamageType.DROWN).build());
    }

    private boolean needsNoAir(Player player) {
        return player.getGameMode().isInvulnerable()
                || wearsHelmet(player)
                || this.spared.stream().anyMatch(test -> test.test(player));
    }

    private static boolean wearsHelmet(Player player) {
        return LentHelmet.isHelmet(player.getInventory().getHelmet());
    }
    // endregion

    // region Helmets
    /** Somebody of a station talks to a player. On their thread. */
    public void meet(Player player) {
        // Not on other planets
        if (this.enabled.getAsBoolean() && this.players.containsKey(player.getUniqueId())) lend(player);
    }

    private void lend(Player player) {
        LentHelmet lent = this.helmet;
        if (lent != null && !player.getGameMode().isInvulnerable()) lent.lend(player);
    }

    /** The player has left the planet, or it was switched off. On their thread. */
    public void leave(Player player) {
        forget(player.getUniqueId());
        LentHelmet.takeBack(player);
    }
    // endregion

    // region Events
    private void forget(UUID player) {
        this.players.remove(player);
        this.exposed.remove(player);
        this.arrived.remove(player);
        this.warning.forget(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer().getUniqueId());
    }

    /** Also within a world. A pearl, or getting out of a vehicle, is no journey. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        boolean isFar = !from.getWorld().equals(to.getWorld()) || from.distanceSquared(to) > JOURNEY * JOURNEY;
        if (isFar) arrive(event.getPlayer());
    }

    /** Somebody will be at another place, without walking there. */
    private void arrive(Player player) {
        if (this.players.containsKey(player.getUniqueId())) this.arrived.put(player.getUniqueId(), true);
    }

    /** The game fills the lungs of everybody who is not under water. */
    @EventHandler(ignoreCancelled = true)
    public void onAir(EntityAirChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getAmount() <= player.getRemainingAir()) return;
        AirLeft left = this.players.get(player.getUniqueId());
        boolean isOutside = this.exposed.get(player.getUniqueId()) == Exposure.OUTSIDE;
        if (left != null && isOutside && left.graceSeconds() == 0 && this.enabled.getAsBoolean() && !player.isDead()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        // Wherever they wake up, maybe in a bed out there
        arrive(player);
        if (event.getDamageSource().getDamageType() != DamageType.DROWN
                || this.exposed.get(id) != Exposure.OUTSIDE
                || player.isInWater()) return;
        Objects.requireNonNull(this.players.get(id), "only these are exposed").spare();
        event.deathMessage(this.messages.text("vacuum.died", player.displayName()));
    }
    // endregion
}
