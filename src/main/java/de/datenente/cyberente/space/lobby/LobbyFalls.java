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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.lobby.FallCount.Help;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Keeps players inside the {@link LobbyBounds}. Who falls off is thrown up and back onto the station, to where they stood
 * last; who flies or glides out is pushed back. The third time in a row they are
 * teleported there, the time after that to the spawn.
 *
 * <p>A throw has two parts: straight up beside the station, and from the highest point over to the place. In one go they
 * would hit the station from below, see {@link ThrowArc}. With a slow connection a player falls on until the throw arrives
 * and does not get as high as planned; then the first part is repeated from the highest point.
 */
public final class LobbyFalls implements Listener {

    /** So much higher than the place the throw goes, and more for a wide one. */
    private static final double THROW_ABOVE = 4;

    private static final double THROW_ABOVE_PER_BLOCK = 0.3;

    /** A small hop at the highest point, so the way over looks like an arc. */
    private static final double HOP = 0.25;

    private static final double PUSH = 1.5;

    /** This much too low is still high enough. */
    private static final double TOO_LOW = 1.5;

    private static final int MAX_LIFTS = 3;

    /** Who is not back by then got stuck somewhere. */
    private static final long THROW_TICKS = 120L;

    private final TaskScheduler scheduler;
    private final BuildMode buildMode;
    private final BooleanSupplier enabled;
    private final Consumer<Player> toSpawn;
    private final Gust gust;
    private final LongSupplier clock;

    /** Each entry is only used on the thread of its player. */
    private final Map<UUID, Visit> visits = new ConcurrentHashMap<>();

    /** @param toSpawn brings a player to the spawn of the lobby */
    public LobbyFalls(TaskScheduler scheduler, BuildMode buildMode, BooleanSupplier enabled, Consumer<Player> toSpawn) {
        this(scheduler, buildMode, enabled, toSpawn, new Gust(), System::currentTimeMillis);
    }

    LobbyFalls(
            TaskScheduler scheduler,
            BuildMode buildMode,
            BooleanSupplier enabled,
            Consumer<Player> toSpawn,
            Gust gust,
            LongSupplier clock) {
        this.scheduler = scheduler;
        this.buildMode = buildMode;
        this.enabled = enabled;
        this.toSpawn = toSpawn;
        this.gust = gust;
        this.clock = clock;
    }

    /** The first part of a throw. */
    private enum Rise {
        NONE,
        /** The client does not know about it yet: the player still falls. */
        STARTED,
        /** The player goes up. */
        SEEN
    }

    /** What is known about a player in the lobby. */
    private static final class Visit {
        private final FallCount falls = new FallCount();

        /** Where they stood last, not at an edge. */
        private @Nullable Location safe;

        private Rise rise = Rise.NONE;

        /** How often the last throw went up. */
        private int lifts;
    }

    // region Events
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!event.hasChangedPosition() || !this.enabled.getAsBoolean()) return;
        if (!LobbyGenerator.isLobby(player.getWorld()) || mayLeave(player)) return;
        Location to = event.getTo();
        if (player.isInsideVehicle()) {
            if (to.getY() < LobbyBounds.BOTTOM) toSpawn(player);
            return;
        }
        Visit visit = this.visits.computeIfAbsent(player.getUniqueId(), id -> new Visit());
        boolean up = to.getY() > event.getFrom().getY();
        if (visit.rise == Rise.STARTED && up) visit.rise = Rise.SEEN;
        if (visit.rise == Rise.SEEN && !up) atTop(player, visit, to);
        else if (LobbyBounds.contains(to)) inside(event, visit);
        else if (!visit.falls.isSameFall(this.clock.getAsLong())) outside(player, visit, to);
    }

    /** Builders and admins who are spectators may look at the lobby from outside. */
    private boolean mayLeave(Player player) {
        if (!player.isFlying()) return false;
        return this.buildMode.isOn(player)
                || player.getGameMode() == GameMode.SPECTATOR && player.hasPermission(BuildMode.PERMISSION);
    }

    /** {@link LobbyRules} brings them to the spawn. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onVoid(EntityDamageEvent event) {
        if (event.getCause() == DamageCause.VOID)
            this.visits.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        this.visits.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.visits.remove(event.getPlayer().getUniqueId());
    }
    // endregion

    // region Inside
    private void inside(PlayerMoveEvent event, Visit visit) {
        if (visit.falls.isBack() && !event.hasChangedBlock()) return;
        Location to = event.getTo();
        boolean standing = LobbyGround.isBelow(to);
        if (standing) visit.rise = Rise.NONE;
        if (standing || event.getPlayer().isFlying()) visit.falls.arrive(this.clock.getAsLong());
        if (standing && LobbyGround.isAround(to)) visit.safe = to.clone();
    }
    // endregion

    // region Outside
    private void outside(Player player, Visit visit, Location to) {
        switch (visit.falls.fall(this.clock.getAsLong())) {
            case THROW -> {
                if (player.isFlying() || player.isGliding()) push(player, to);
                else throwUp(player, visit, to);
            }
            case TELEPORT -> {
                if (visit.safe == null) toSpawn(player);
                else putBack(player, visit);
            }
            case SPAWN -> toSpawn(player);
        }
    }

    private void toSpawn(Player player) {
        this.visits.remove(player.getUniqueId());
        this.toSpawn.accept(player);
    }

    private void push(Player player, Location to) {
        player.setVelocity(LobbyBounds.back(to).multiply(PUSH));
        this.gust.blow(to);
    }

    /** The first part of the throw; the rest follows in {@link #atTop}. */
    private void throwUp(Player player, Visit visit, Location to) {
        if (visit.safe == null) {
            this.toSpawn.accept(player);
            return;
        }
        this.gust.blow(to);
        visit.lifts = 0;
        lift(player, visit, to);
        long fall = visit.falls.lastFall();
        this.scheduler.runOnLater(player, () -> checkArrival(player, visit, fall), null, THROW_TICKS);
    }

    private void lift(Player player, Visit visit, Location to) {
        Vector from = to.toVector();
        Vector target = visit.safe.toVector();
        ThrowArc arc = new ThrowArc(this.gust.gravityOf(player));
        double speed = arc.speedFor(topOver(to, visit.safe) - from.getY());
        List<Vector> rise = arc.rise(from, speed);
        List<Vector> over = arc.path(rise.getLast(), arc.toward(rise.getLast(), target, HOP), target.getY());
        if (!LobbyGround.isFree(to.getWorld(), rise) || !LobbyGround.isFree(to.getWorld(), over)) {
            putBack(player, visit);
            return;
        }
        visit.lifts++;
        visit.rise = Rise.STARTED;
        player.setVelocity(new Vector(0, speed, 0));
    }

    /** How high a throw from here to there has to go. */
    private static double topOver(Location from, Location safe) {
        double wide = Math.hypot(safe.getX() - from.getX(), safe.getZ() - from.getZ());
        return safe.getY() + THROW_ABOVE + wide * THROW_ABOVE_PER_BLOCK;
    }

    private void atTop(Player player, Visit visit, Location to) {
        if (topOver(to, visit.safe) - to.getY() > TOO_LOW && visit.lifts < MAX_LIFTS) lift(player, visit, to);
        else throwOver(player, visit, to);
    }

    private void throwOver(Player player, Visit visit, Location to) {
        visit.rise = Rise.NONE;
        ThrowArc arc = new ThrowArc(this.gust.gravityOf(player));
        Vector velocity = arc.toward(to.toVector(), visit.safe.toVector(), HOP);
        boolean above = to.getY() > visit.safe.getY() + 1;
        if (above && LobbyGround.isFree(to.getWorld(), arc.path(to.toVector(), velocity, visit.safe.getY()))) {
            player.setVelocity(velocity);
        } else {
            putBack(player, visit);
        }
    }

    /** Whoever hangs somewhere has fallen once more. */
    private void checkArrival(Player player, Visit visit, long fall) {
        if (this.visits.get(player.getUniqueId()) != visit) return;
        if (visit.falls.isBack() || visit.falls.lastFall() != fall) return;
        if (visit.falls.fall(this.clock.getAsLong()) == Help.SPAWN) toSpawn(player);
        else putBack(player, visit);
    }

    /** They may stand still there, so they count as arrived at once. */
    private void putBack(Player player, Visit visit) {
        visit.rise = Rise.NONE;
        visit.falls.arrive(this.clock.getAsLong());
        player.setFallDistance(0);
        player.teleportAsync(visit.safe, TeleportCause.PLUGIN);
    }
    // endregion
}
