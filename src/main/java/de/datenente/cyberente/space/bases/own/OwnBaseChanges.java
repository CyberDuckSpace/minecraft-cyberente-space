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
package de.datenente.cyberente.space.bases.own;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Makes, changes and deletes {@link OwnBase}s, one change after the other on the global region. The admin hears what happened. */
public final class OwnBaseChanges {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final OwnBases bases;
    private final StationZone zone;
    private final OwnBaseWarps warps;

    /** Whether another base or a word of the command is called like that. */
    private final Predicate<String> isTaken;

    public OwnBaseChanges(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            OwnBases bases,
            StationZone zone,
            OwnBaseWarps warps,
            Predicate<String> isTaken) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.bases = bases;
        this.zone = zone;
        this.warps = warps;
        this.isTaken = isTaken;
    }

    // region Changes
    void create(Player admin, String name, Selection area, Location place) {
        this.scheduler.runGlobal(() -> {
            World world = place.getWorld();
            String problem = Stream.of(nameProblem(name, null), areaProblem(world, area, null))
                    .filter(text -> text != null)
                    .findFirst()
                    .orElse(area.contains(place) ? null : "base.own.outside");
            if (problem != null) {
                this.messages.send(admin, problem);
                return;
            }
            String word = OwnBase.word(name);
            OwnBase base =
                    new OwnBase(freeId(word), name.strip(), area.from(), area.to(), OwnBase.Arrival.of(place), false);
            save(admin, world, base, "created");
            this.messages.send(admin, "base.own.created", base.name(), word);
        });
    }

    void rename(Player admin, OwnBases.Found found, String name) {
        change(admin, found, base -> {
            String problem = nameProblem(name, base);
            if (problem != null) {
                this.messages.send(admin, problem);
                return;
            }
            save(admin, found.world(), base.named(name), "renamed");
            this.messages.send(admin, "base.own.renamed", name);
        });
    }

    /** Visitors arrive where they did, if that is still in the base. */
    void resize(Player admin, OwnBases.Found found, Selection area, Location place) {
        change(admin, found, base -> {
            World world = found.world();
            String problem = areaProblem(world, area, base);
            Location arrival = area.contains(base.place(world)) ? base.place(world) : place;
            boolean isInside = world.equals(arrival.getWorld()) && area.contains(arrival);
            if (problem == null && !isInside) problem = "base.own.outside";
            if (problem != null) {
                this.messages.send(admin, problem);
                return;
            }
            save(admin, world, base.in(area, OwnBase.Arrival.of(arrival)), "moved");
            this.messages.send(admin, "base.own.moved", base.name());
        });
    }

    void openWarp(Player admin, OwnBases.Found found, Location place) {
        change(admin, found, base -> {
            if (!found.world().equals(place.getWorld()) || !new Selection(base.from(), base.to()).contains(place)) {
                this.messages.send(admin, "base.own.outside");
                return;
            }
            save(admin, found.world(), base.withWarp(OwnBase.Arrival.of(place)), "opened the warp of");
            this.messages.send(admin, "base.own.warp-on", base.name(), base.id());
        });
    }

    void closeWarp(Player admin, OwnBases.Found found) {
        change(admin, found, base -> {
            save(admin, found.world(), base.withoutWarp(), "closed the warp of");
            this.messages.send(admin, "base.own.warp-off", base.name());
        });
    }

    /** Its blocks stay, and so does what is in the storages. */
    void delete(Player admin, OwnBases.Found found) {
        change(admin, found, base -> {
            this.bases.remove(found.world(), base);
            this.zone.refresh(found.world());
            log(admin, "deleted", found.world(), base);
            this.messages.send(admin, "base.own.deleted", base.name());
        });
    }

    /** With the base as it is by then; another admin may have been faster. */
    private void change(Player admin, OwnBases.Found found, Consumer<OwnBase> work) {
        this.scheduler.runGlobal(() -> this.bases.of(found.world()).stream()
                .filter(base -> base.id().equals(found.base().id()))
                .findFirst()
                .ifPresentOrElse(
                        work,
                        () -> this.messages.send(
                                admin, "base.unknown", found.base().name())));
    }

    private void save(Player admin, World world, OwnBase base, String what) {
        this.bases.save(world, base);
        this.zone.refresh(world);
        this.warps.refresh();
        log(admin, what, world, base);
    }

    private void log(Player admin, String what, World world, OwnBase base) {
        this.logger.info(admin.getName() + " " + what + " the base " + base.id() + " in " + world.getName());
    }
    // endregion

    // region Problems
    /** @return the key of the message, null if there is none */
    private @Nullable String nameProblem(String name, @Nullable OwnBase renamed) {
        if (!OwnBase.isValid(name)) return "base.own.bad-name";
        String word = OwnBase.word(name);
        boolean isSame = renamed != null && renamed.word().equals(word);
        return !isSame && this.isTaken.test(word) ? "base.own.taken" : null;
    }

    private @Nullable String areaProblem(World world, Selection area, @Nullable OwnBase moved) {
        if (Planet.of(world).isEmpty()) return "base.own.no-planet";
        if (!area.isLargeEnough()) return "base.own.too-small";
        if (!area.isSmallEnough()) return "base.own.too-large";
        StationZone.Building wanted = StationZone.Building.area(area.from(), area.to());
        boolean isFree = this.zone.isFree(world, wanted, moved == null ? null : moved.building());
        return isFree ? null : "base.own.overlaps";
    }

    /** One that was renamed may still have the id of this name. */
    private String freeId(String word) {
        return IntStream.iterate(1, number -> number + 1)
                .mapToObj(number -> OwnBase.id(number == 1 ? word : word + "_" + number))
                .filter(id ->
                        this.bases.all().noneMatch(found -> found.base().id().equals(id)))
                .findFirst()
                .orElseThrow();
    }
    // endregion
}
