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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FailReason;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.Trip;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueShips;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.jspecify.annotations.Nullable;

/**
 * Those a player has to bring home. They appear when their player comes to the place, and at home each one is counted
 * and picked up. In a party they follow somebody else when that player leaves. They are not saved: nothing is left when
 * nobody works on the mission any more, and they appear again afterwards.
 */
abstract class RescueGroup implements FieldWork, Listener, RescueShips.Guests {

    /** @param arriving whether it is being counted at the moment */
    private record Stray(Mob mob, StrayMark mark, AtomicBoolean arriving) {}

    /** @param since in milliseconds */
    private record Boarded(StrayMark mark, long since) {}

    /** After this long somebody else appears for those in a ship: it can be lost with everybody inside. */
    private static final long MAX_TRIP_MILLIS = 15 * 60 * 1000L;

    protected final TaskScheduler scheduler;
    private final MissionBoard board;
    private final MissionCounter counter;
    private final int maxGroup;
    private final long checkTicks;
    private final Map<UUID, Stray> strays = new ConcurrentHashMap<>();

    /** Under it an entity knows whose it is, see {@link StrayMark}. */
    private final NamespacedKey key;

    /** In a ship, by the id they had outside. */
    private final Map<UUID, Boarded> aboard = new ConcurrentHashMap<>();

    /**
     * @param key another one for each kind of group
     * @param maxGroup at most this many at a time, a stage can have more
     * @param checkTicks how often each one is looked after
     */
    protected RescueGroup(
            TaskScheduler scheduler,
            MissionBoard board,
            MissionCounter counter,
            NamespacedKey key,
            int maxGroup,
            long checkTicks) {
        this.scheduler = scheduler;
        this.board = board;
        this.counter = counter;
        this.key = key;
        this.maxGroup = maxGroup;
        this.checkTicks = checkTicks;
    }

    /** Whether somebody there is saved. On the region of the place. */
    protected abstract boolean isHome(Location place);

    /** Whether a ship may take this one along. On its region. */
    protected boolean mayBoard(Entity stray) {
        return true;
    }

    /** What is not saved with an entity is done again for one that comes out of a ship. On its region. */
    protected void arrive(Mob mob) {}

    /** It is there and knows whose it is. On its region. */
    protected void welcomed(Mob mob, StrayMark mark) {}

    /** Whether somebody is bringing it home. From any thread. */
    protected abstract boolean isUnderway(Entity stray);

    /** Every time it is looked after and not home yet. On its region. */
    protected void accompany(Mob mob, Player owner) {}

    /** It goes for good. On its region. */
    protected void beforeLeaving(Mob mob) {}

    // region Group
    protected final List<Mob> group(Assignment assignment) {
        return this.strays.values().stream()
                .filter(stray -> stray.mark().belongsTo(assignment))
                .map(Stray::mob)
                .toList();
    }

    /** The mission of this player if this one belongs to it. */
    protected final Optional<Assignment> assignmentOf(Player player, Entity entity) {
        return Optional.ofNullable(this.strays.get(entity.getUniqueId()))
                .flatMap(stray -> this.board.tracked(player.getUniqueId()).filter(stray.mark()::belongsTo));
    }

    /** Whether this one follows the player. */
    protected final boolean isWith(Player player, Entity entity) {
        Stray stray = this.strays.get(entity.getUniqueId());
        return stray != null && stray.mark().owner().equals(player.getUniqueId());
    }

    /** Whether somebody who works on its mission is less than this far away (blocks). On its region. */
    protected final boolean isAnybodyNear(Mob mob, double reach) {
        return !workersNear(mob, reach).isEmpty();
    }

    /** Everybody online who works on its mission, whom it follows first. */
    private Stream<Player> workers(Stray stray) {
        return this.board.workers(stray.mark().owner(), stray.mark().stage()).stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull);
    }

    /** Those of them who are less than this far away (blocks). On its region. */
    protected final List<Player> workersNear(Mob mob, double reach) {
        Stray stray = this.strays.get(mob.getUniqueId());
        if (stray == null) return List.of();
        return workers(stray).filter(player -> isNear(player, mob, reach)).toList();
    }

    /** On Folia a player in another region is far away. */
    protected static boolean isNear(Player player, Mob mob, double reach) {
        return Bukkit.isOwnedByCurrentRegion(player)
                && player.getWorld().equals(mob.getWorld())
                && player.getLocation().distance(mob.getLocation()) <= reach;
    }

    /** From now on it follows this player of the same party. On its region. */
    protected final void follow(Mob mob, UUID player) {
        Stray after = this.strays.computeIfPresent(
                mob.getUniqueId(),
                (id, stray) -> new Stray(stray.mob(), stray.mark().with(player), stray.arriving()));
        if (after != null) after.mark().write(mob, this.key);
    }

    protected final boolean isStray(Entity entity) {
        return this.strays.containsKey(entity.getUniqueId());
    }

    /** The mission of those who work on it, whoever of the party is there. */
    private Optional<Assignment> assignmentOf(Entity entity) {
        return Optional.ofNullable(this.strays.get(entity.getUniqueId()))
                .flatMap(stray -> this.board
                        .workers(stray.mark().owner(), stray.mark().stage())
                        .stream()
                        .findFirst()
                        .flatMap(this.board::tracked)
                        .filter(stray.mark()::belongsTo));
    }

    /** Whether its mission fails without it. */
    protected final boolean isIrreplaceable(Entity entity) {
        return assignmentOf(entity)
                .filter(assignment -> assignment.mission().failing().isOn(FailReason.RESCUE_DIED))
                .isPresent();
    }

    /** It is dead. */
    protected final void mourn(Entity entity) {
        assignmentOf(entity).ifPresent(assignment -> this.counter.report(assignment, FailReason.RESCUE_DIED));
    }

    /** How many have to appear. */
    protected final int missing(Assignment assignment) {
        long latest = System.currentTimeMillis() - MAX_TRIP_MILLIS;
        this.aboard.values().removeIf(boarded -> boarded.since() < latest);
        return Math.min(assignment.missing(), this.maxGroup) - group(assignment).size() - riding(assignment);
    }

    private int riding(Assignment assignment) {
        return (int) this.aboard.values().stream()
                .filter(boarded -> boarded.mark().belongsTo(assignment))
                .count();
    }

    @Override
    public final Trip trip(Assignment assignment) {
        int following =
                (int) group(assignment).stream().filter(this::isUnderway).count();
        return Trip.of(following + riding(assignment), assignment.missing());
    }

    protected final void welcome(Mob mob, Assignment assignment) {
        mob.setPersistent(false);
        StrayMark mark = StrayMark.of(assignment);
        mark.write(mob, this.key);
        this.strays.put(mob.getUniqueId(), new Stray(mob, mark, new AtomicBoolean()));
        this.scheduler.runOnTimer(mob, task -> check(mob), null, this.checkTicks, this.checkTicks);
        welcomed(mob, mark);
    }

    /** On the region of the stray. */
    private void check(Mob mob) {
        Stray stray = this.strays.get(mob.getUniqueId());
        if (stray == null || stray.arriving().get()) return;
        Player owner = workers(stray).findFirst().orElse(null);
        Assignment assignment = owner == null ? null : assignmentOf(owner, mob).orElse(null);
        if (assignment == null) {
            leave(mob);
            return;
        }
        if (!isWith(owner, mob)) follow(mob, owner.getUniqueId());
        if (!isHome(mob.getLocation())) {
            accompany(mob, owner);
            return;
        }
        stray.arriving().set(true);
        boolean counting = this.counter.count(owner, assignment, saved -> {
            if (saved) this.scheduler.runOn(mob, () -> leave(mob), null);
            else stray.arriving().set(false);
        });
        if (!counting) stray.arriving().set(false);
    }

    /** It is picked up or gives up. On its region. */
    protected final void leave(Mob mob) {
        beforeLeaving(mob);
        farewell(mob.getLocation().add(0, mob.getHeight() / 2, 0));
        mob.remove();
    }

    private static void farewell(Location middle) {
        World world = middle.getWorld();
        world.spawnParticle(Particle.END_ROD, middle, 40, 0.5, 0.8, 0.5, 0.05);
        world.playSound(middle, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.NEUTRAL, 1f, 1.2f);
    }

    /**
     * Dead, picked up or unloaded. The subclasses have the handler for it: the server does not find one in a class that is
     * not public.
     */
    protected final void forget(Entity entity) {
        this.strays.remove(entity.getUniqueId());
    }
    // endregion

    // region Ships
    @Override
    public final boolean isGuest(LivingEntity somebody) {
        Stray stray = this.strays.get(somebody.getUniqueId());
        boolean arriving = stray != null && stray.arriving().get();
        return !arriving && StrayMark.read(somebody, this.key).isPresent() && mayBoard(somebody);
    }

    @Override
    public final void loaded(LivingEntity guest, @Nullable Player pilot) {
        this.strays.remove(guest.getUniqueId());
        StrayMark.read(guest, this.key)
                .ifPresent(mark -> this.aboard.put(guest.getUniqueId(), new Boarded(mark, System.currentTimeMillis())));
    }

    @Override
    public final void unloaded(LivingEntity guest, Player pilot) {
        StrayMark mark = StrayMark.read(guest, this.key).orElse(null);
        if (mark == null || !(guest instanceof Mob mob)) return;
        this.aboard.entrySet().stream()
                .filter(boarded -> boarded.getValue().mark().equals(mark))
                .findFirst()
                .ifPresent(boarded -> this.aboard.remove(boarded.getKey()));
        // Who brought them is with them
        Assignment assignment = Stream.of(pilot.getUniqueId(), mark.owner())
                .flatMap(first -> this.board.workers(first, mark.stage()).stream())
                .findFirst()
                .flatMap(this.board::tracked)
                .orElse(null);
        if (assignment == null) {
            leave(mob);
            return;
        }
        arrive(mob);
        welcome(mob, assignment);
    }
    // endregion
}
