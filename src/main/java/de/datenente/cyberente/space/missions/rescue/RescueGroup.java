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
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionDesk;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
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
 * and picked up. They are not saved: nothing is left when the player leaves or works on another mission, and they appear
 * again afterwards.
 */
abstract class RescueGroup implements FieldWork, Listener, Rescued {

    /** @param arriving whether it is being counted at the moment */
    protected record Stray(Mob mob, UUID owner, Mission mission, AtomicBoolean arriving) {

        boolean belongsTo(Assignment assignment) {
            return this.owner.equals(assignment.player()) && this.mission.equals(assignment.mission());
        }
    }

    /** @param since in milliseconds */
    private record Boarded(StrayMark mark, long since) {}

    /** After this long somebody else appears for those in a ship: it can be lost with everybody inside. */
    private static final long MAX_TRIP_MILLIS = 15 * 60 * 1000L;

    protected final TaskScheduler scheduler;
    private final MissionBoard board;
    private final MissionDesk desk;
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
            MissionDesk desk,
            NamespacedKey key,
            int maxGroup,
            long checkTicks) {
        this.scheduler = scheduler;
        this.board = board;
        this.desk = desk;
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

    /** Every time it is looked after and not home yet. On its region. */
    protected void accompany(Mob mob, Player owner) {}

    /** It goes for good. On its region. */
    protected void beforeLeaving(Mob mob) {}

    // region Group
    protected final List<Mob> group(Assignment assignment) {
        return this.strays.values().stream()
                .filter(stray -> stray.belongsTo(assignment))
                .map(Stray::mob)
                .toList();
    }

    /** The mission one of them belongs to. */
    protected final Optional<Assignment> assignmentOf(Entity entity) {
        return Optional.ofNullable(this.strays.get(entity.getUniqueId()))
                .flatMap(stray -> this.board.tracked(stray.owner(), stray.mission()));
    }

    protected final boolean isStray(Entity entity) {
        return this.strays.containsKey(entity.getUniqueId());
    }

    /** How many have to appear. */
    protected final int missing(Assignment assignment) {
        long latest = System.currentTimeMillis() - MAX_TRIP_MILLIS;
        this.aboard.values().removeIf(boarded -> boarded.since() < latest);
        long riding = this.aboard.values().stream()
                .filter(boarded -> boarded.mark().belongsTo(assignment))
                .count();
        return Math.min(assignment.missing(), this.maxGroup) - group(assignment).size() - (int) riding;
    }

    protected final void welcome(Mob mob, Assignment assignment) {
        mob.setPersistent(false);
        StrayMark.of(assignment).write(mob, this.key);
        Stray stray = new Stray(mob, assignment.player(), assignment.mission(), new AtomicBoolean());
        this.strays.put(mob.getUniqueId(), stray);
        this.scheduler.runOnTimer(mob, task -> check(stray), null, this.checkTicks, this.checkTicks);
    }

    /** On the region of the stray. */
    private void check(Stray stray) {
        if (stray.arriving().get()) return;
        Player owner = Bukkit.getPlayer(stray.owner());
        if (owner == null || !isWanted(stray)) {
            leave(stray.mob());
            return;
        }
        if (!isHome(stray.mob().getLocation())) {
            accompany(stray.mob(), owner);
            return;
        }
        stray.arriving().set(true);
        boolean counting = this.desk.count(owner, stray.mission(), saved -> {
            if (saved) this.scheduler.runOn(stray.mob(), () -> leave(stray.mob()), null);
            else stray.arriving().set(false);
        });
        if (!counting) stray.arriving().set(false);
    }

    private boolean isWanted(Stray stray) {
        return this.board.tracked(stray.owner(), stray.mission()).isPresent();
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
        Assignment assignment = this.board
                .tracked(mark.owner())
                .filter(mark::belongsTo)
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
