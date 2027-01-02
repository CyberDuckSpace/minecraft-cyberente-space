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
package de.datenente.cyberente.space.missions.haul;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.gravity.HeavyHatch;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FailReason;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.Trip;
import de.datenente.cyberente.space.missions.site.SiteBlocks;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters.Freighter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;

/**
 * The heavy objects of the missions. One appears at its start when somebody who works on it comes close, a freighter can take
 * it along, and where it is put down in the marked area it is counted. It is not saved: when it is lost, unloaded or nobody
 * works on it any more it is back at its start.
 */
public final class HaulWork implements FieldWork, HeavyHatch, Listener {

    /** This close to its start it appears (blocks). */
    private static final double APPEARING = 64;

    /** From here one sees where it goes. */
    private static final double MARKING = 48;

    private static final int MARKS = 4;
    private static final long MARK_TICKS = 10L;

    /** The middle of the object this close to the hold: it goes in. */
    private static final double LOADING = 3.5;

    /** After it came out it has to get this far away first, or it would go in again while the player turns around. */
    private static final double LEAVING = 7;

    /** Moved less than this since the last check: who only passes a freighter does not load it. */
    private static final double STILL = 1;

    /** This far around its start it looks for room. */
    private static final int SPREAD = 6;

    /** It sinks to the ground from there. */
    private static final double DROP = 0.5;

    /** Behind and beside a freighter, and above the ground, where something can come out. */
    private static final List<double[]> EXITS =
            List.of(new double[] {0, 0.3}, new double[] {1.5, 1.3}, new double[] {3, 2.3}, new double[] {1.5, 4});

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final HeavyObjects objects;
    private final Freighters freighters;
    private final MissionBoard board;
    private final MissionCounter counter;

    /** By the id of the step. */
    private final Map<String, HaulCargo> cargos = new ConcurrentHashMap<>();

    public HaulWork(
            TaskScheduler scheduler,
            Messages messages,
            HeavyObjects objects,
            Freighters freighters,
            MissionBoard board,
            MissionCounter counter) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.objects = objects;
        this.freighters = freighters;
        this.board = board;
        this.counter = counter;
        objects.addHatch(this);
        board.onChange(this::changed);
    }

    // region Who
    boolean isWorking(UUID player, HaulCargo cargo) {
        return this.board.tracked(player).filter(cargo::belongsTo).isPresent();
    }

    /** Everybody online who works on it, those who carry it first. */
    private List<Player> workers(HaulCargo cargo) {
        HeavyObject object = cargo.object;
        Stream<UUID> carriers = object == null
                ? Stream.empty()
                : Stream.concat(object.holders().stream().map(Player::getUniqueId), object.lastHolder().stream());
        return Stream.concat(carriers, this.board.workers(cargo.first(), cargo.stage()).stream())
                .distinct()
                .filter(player -> isWorking(player, cargo))
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    private void tell(HaulCargo cargo, String key) {
        for (Player player : workers(cargo)) {
            this.messages.send(
                    player, key, this.messages.text(cargo.task().kind().nameKey()));
        }
    }

    void forget(HaulCargo cargo) {
        this.cargos.remove(cargo.step(), cargo);
    }
    // endregion

    // region Start and goal
    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof HaulTask task)) return;
        World here = player.getWorld();
        this.cargos.values().removeIf(HaulCargo::isLost);
        HaulCargo cargo = this.cargos.get(assignment.stepId());
        if (cargo == null) {
            task.place(assignment, here)
                    .filter(start -> FieldWork.isNear(player, start, APPEARING))
                    .ifPresent(start -> this.scheduler.runAt(start, () -> appear(task, assignment, start)));
        } else {
            signal(player, cargo);
        }
        task.goal(assignment, here)
                .filter(goal -> FieldWork.isNear(player, goal, MARKING))
                .ifPresent(goal -> mark(player, task, assignment, goal));
    }

    @Override
    public Trip trip(Assignment assignment) {
        HaulCargo cargo = this.cargos.get(assignment.stepId());
        return cargo != null && cargo.moved && !cargo.isLost() ? Trip.BACK : Trip.OUT;
    }

    /** On the region of the start. */
    private void appear(HaulTask task, Assignment assignment, Location start) {
        if (!start.isChunkLoaded() || !task.mayStart(assignment, start)) return;
        HaulCargo cargo = new HaulCargo(this, task, assignment);
        if (this.cargos.putIfAbsent(cargo.step(), cargo) != null) return;
        cargo.object = spawn(cargo, start).orElse(null);
        if (cargo.object == null) forget(cargo);
    }

    private Optional<HeavyObject> spawn(HaulCargo cargo, Location start) {
        World world = start.getWorld();
        for (int distance = 0; distance <= SPREAD; distance++) {
            for (int turn = 0; turn < (distance == 0 ? 1 : 4); turn++) {
                int x = start.getBlockX() + (turn % 2 == 0 ? distance * (1 - turn) : 0);
                int z = start.getBlockZ() + (turn % 2 == 0 ? 0 : distance * (2 - turn));
                if (!HaulGoal.isMine(world, x, z)) continue;
                double y = world.getHighestBlockYAt(x, z) + 1 + DROP;
                Optional<HeavyObject> object =
                        this.objects.spawn(cargo.task().kind(), cargo, new Location(world, x + 0.5, y, z + 0.5));
                if (object.isPresent()) return object;
            }
        }
        return Optional.empty();
    }

    /** A light shows from far away where it lies. */
    private void signal(Player player, HaulCargo cargo) {
        HeavyObject object = cargo.object;
        if (object == null || !Bukkit.isOwnedByCurrentRegion(object.anchor())) return;
        if (object.isResting() && FieldWork.isNear(player, object.location(), APPEARING)) {
            SiteBlocks.signal(object.ground());
        }
    }

    private void mark(Player player, HaulTask task, Assignment assignment, Location goal) {
        boolean isMine = HaulGoal.isMine(goal.getWorld(), goal.getBlockX(), goal.getBlockZ());
        if (isMine && !task.mayEnd(assignment, goal)) return;
        for (int time = 0; time < MARKS; time++) {
            this.scheduler.runOnLater(player, () -> HaulGoal.show(player, goal), null, 1 + time * MARK_TICKS);
        }
        if (isMine) SiteBlocks.signal(goal.getWorld().getHighestBlockAt(goal));
    }
    // endregion

    // region On the way
    /** Every second on the region of the object. */
    void check(HaulCargo cargo, HeavyObject object) {
        if (cargo.arriving.get()) return;
        if (object.isHeld() || object.lastHolder().isPresent()) cargo.moved = true;
        Player worker = workers(cargo).stream().findFirst().orElse(null);
        Assignment assignment = worker == null
                ? null
                : this.board
                        .tracked(worker.getUniqueId())
                        .filter(cargo::belongsTo)
                        .orElse(null);
        if (assignment == null) {
            object.leave();
        } else if (object.isHeld()) {
            load(cargo, object);
        } else if (object.isResting()) {
            cargo.task()
                    .goal(assignment, object.location().getWorld())
                    .filter(goal -> HaulGoal.isAt(object.location(), goal))
                    .ifPresent(goal -> arrive(cargo, object, worker, assignment));
        }
    }

    /** It lies where it belongs. Only when that is saved it goes; until then nobody moves it. */
    private void arrive(HaulCargo cargo, HeavyObject object, Player worker, Assignment assignment) {
        cargo.arriving.set(true);
        boolean counting = this.counter.countStep(worker, assignment, saved -> {
            if (saved) this.scheduler.runOn(object.anchor(), object::leave, null);
            else cargo.arriving.set(false);
        });
        if (!counting) cargo.arriving.set(false);
    }

    /** The player gave it up, or the party left it: a freighter does not have it any more. */
    private void changed(UUID player) {
        for (HaulCargo cargo : List.copyOf(this.cargos.values())) {
            if (cargo.aboard == null || !cargo.first().equals(player)) continue;
            boolean isOver = this.board
                    .runs(player)
                    .filter(runs -> !runs.contains(cargo.step()))
                    .isPresent();
            if (isOver && workers(cargo).isEmpty()) forget(cargo);
        }
    }
    // endregion

    // region Freighter
    /** Held still at the hold of a freighter it goes in. */
    private void load(HaulCargo cargo, HeavyObject object) {
        Location before = cargo.seen;
        cargo.seen = object.location();
        boolean isNear = this.freighters
                .near(object.location(), cargo.fresh ? LEAVING : LOADING)
                .isPresent();
        if (!isNear) cargo.fresh = false;
        if (!isNear || cargo.fresh) return;
        if (before == null || before.distance(cargo.seen) > STILL) return;
        Freighter freighter = this.freighters
                .near(object.location(), LOADING, object.holders())
                .orElse(null);
        if (freighter == null) {
            object.holders().forEach(holder -> this.messages.send(holder, "haul.not-yours"));
            cargo.fresh = true;
            return;
        }
        for (HaulCargo other : List.copyOf(this.cargos.values())) {
            if (!other.isIn(freighter.id())) continue;
            if (!workers(other).isEmpty() && !other.isLost()) {
                object.holders().forEach(holder -> this.messages.send(holder, "haul.full"));
                cargo.fresh = true;
                return;
            }
            // Nobody works on it any more
            forget(other);
        }
        tell(cargo, "haul.loaded");
        object.location()
                .getWorld()
                .playSound(object.location(), Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1f, 0.6f);
        cargo.aboard = new HaulCargo.Aboard(freighter.id(), System.currentTimeMillis());
        // It may come out in another world
        cargo.seen = null;
        object.vanish();
    }

    @Override
    public boolean takeOut(Player player, Entity clicked) {
        Freighter freighter = this.freighters.of(clicked).orElse(null);
        if (freighter == null) return false;
        HaulCargo cargo = this.cargos.values().stream()
                .filter(some -> some.isIn(freighter.id()) && isWorking(player.getUniqueId(), some))
                .findFirst()
                .orElse(null);
        if (cargo == null) return false;
        HaulCargo.Aboard before = cargo.aboard;
        // Still aboard while it is made: whatever goes wrong, it stays there
        HeavyObject object = exit(cargo, freighter).orElse(null);
        if (object == null) {
            this.messages.send(player, "haul.no-room");
            cargo.aboard = before;
            return true;
        }
        cargo.fresh = true;
        cargo.object = object;
        cargo.aboard = null;
        object.location()
                .getWorld()
                .playSound(object.location(), Sound.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1f, 0.6f);
        this.objects.grab(player, object);
        return true;
    }

    private Optional<HeavyObject> exit(HaulCargo cargo, Freighter freighter) {
        Location stern = freighter.stern();
        for (double[] way : EXITS) {
            Location place = stern.clone()
                    .subtract(stern.getDirection().multiply(way[0]))
                    .add(0, way[1], 0);
            Optional<HeavyObject> object = this.objects.spawn(cargo.task().kind(), cargo, place);
            if (object.isPresent()) return object;
        }
        return Optional.empty();
    }

    /** The ship was packed or destroyed; when it changes the world or is unloaded it still has it. */
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        if (event.getCause() == EntityRemoveEvent.Cause.UNLOAD) return;
        UUID root = event.getEntity().getUniqueId();
        for (HaulCargo cargo : List.copyOf(this.cargos.values())) {
            if (!cargo.isIn(root)) continue;
            boolean isFailed = workers(cargo).stream()
                    .findFirst()
                    .flatMap(player -> this.board.tracked(player.getUniqueId()))
                    .filter(cargo::belongsTo)
                    .filter(assignment -> this.counter.report(assignment, FailReason.CARGO_DESTROYED))
                    .isPresent();
            if (!isFailed) tell(cargo, "haul.returned");
            forget(cargo);
        }
    }
    // endregion
}
