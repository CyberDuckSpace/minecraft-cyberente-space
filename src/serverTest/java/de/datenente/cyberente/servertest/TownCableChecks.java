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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.cable.CableStation;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Pig;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * The cable cars of several ponds, see {@link CablePond}: each row of checks has one of its own, so nobody waits for a gondola
 * that flies for somebody else. {@link TownRideChecks} are those with players.
 */
final class TownCableChecks {

    private final SpaceServerTest server;
    private final PaperFoliaTaskScheduler scheduler;

    /** @param scheduler for the gondolas; who made it ends it */
    TownCableChecks(SpaceServerTest server, PaperFoliaTaskScheduler scheduler) {
        this.server = server;
        this.scheduler = scheduler;
    }

    void run() {
        List<Consumer<CablePond>> rows =
                new ArrayList<>(List.of(this::flies, this::comesAgain, this::stops, this::board));
        if (ServerTestPlugin.DATABASE) rows.addAll(TownRideChecks.rows(this.server));
        this.server.together(IntStream.range(0, rows.size())
                .<Runnable>mapToObj(number -> () -> atPond(number, rows.get(number)))
                .toList());
    }

    private void atPond(int number, Consumer<CablePond> row) {
        CablePond pond = new CablePond(this.server, this.scheduler, number);
        this.server.check("a gondola waits at pond " + number + ", all of it is there and nothing is saved", () -> {
            pond.open();
            pond.isWhole();
        });
        row.accept(pond);
        this.server.check("without the town there is no gondola at pond " + number, () -> {
            pond.enable(false);
            BaseChecks.patiently(() -> pond.parts().isEmpty(), "something stays");
            Thread.sleep(2000);
            isTrue(pond.parts().isEmpty(), "something comes back");
            pond.load(false);
        });
    }

    private void flies(CablePond pond) {
        this.server.check("a sign and a bell call the gondola, it flies smoothly over the pond", () -> comes(pond));
        this.server.check("nobody else can sit in it, and nobody can break it", () -> isSafe(pond));
    }

    private void comesAgain(CablePond pond) {
        this.server.check("without a part of it the whole gondola comes again", () -> comesBack(pond));
        this.server.check("no gondola stays when its chunk is unloaded, and none comes twice", () -> reloads(pond));
        this.server.check("what an earlier start left of a gondola goes", () -> sweeps(pond));
    }

    private void stops(CablePond pond) {
        this.server.check("something in the way stops it", () -> isBlocked(pond));
    }

    private void board(CablePond pond) {
        this.server.check(
                "there is never more than one board with the best times",
                () -> new TownBoardChecks(this.server, pond).run(this.scheduler));
        this.server.check(
                "who hits the biscuit at the pond has one more, but only as a number",
                () -> new TownClickerChecks(this.server, pond).run(this.scheduler));
    }

    private void comes(CablePond pond) throws Exception {
        String here = pond.call(CableStation.WEST.signs().getFirst());
        isTrue(here.contains("ist da"), "said " + here);
        Thread.sleep(3000);
        pond.waitsAt(CableStation.WEST);
        String comes = pond.call(CableStation.EAST.bell());
        isTrue(comes.contains("kommt"), "said " + comes);
        List<Moment> way = new CopyOnWriteArrayList<>();
        ScheduledTask watch = watch(pond, way);
        pond.waitsAt(CableStation.EAST);
        watch.cancel();
        double before = CablePond.WEST;
        for (Moment now : way) {
            double step = now.place().getX() - before;
            isTrue(step > -0.01 && step < 0.5, "from " + before + " to " + now.place());
            isTrue(Math.abs(now.place().getY() - CablePond.FLOOR) < 0.1, "it is at " + now.place());
            isTrue(Math.abs(now.place().getZ() - 4.5) < 0.1, "it is at " + now.place());
            isTrue(now.toSeats() < 1.1, "a seat is " + now.toSeats() + " away at " + now.place());
            before = now.place().getX();
        }
        isTrue(way.size() > 240, "only " + way.size() + " ticks");
        pond.call(CableStation.WEST.signs().getLast());
        pond.waitsAt(CableStation.WEST);
    }

    /**
     * Of a ride.
     *
     * @param toSeats the largest distance between a seat and the middle
     */
    private record Moment(Vector place, double toSeats) {}

    /** In every tick. */
    private ScheduledTask watch(CablePond pond, List<Moment> way) throws Exception {
        Pig carrier = pond.carrier();
        Vector middle = pond.middle().toVector();
        List<Pig> pigs = pond.parts(Pig.class);
        return carrier.getScheduler()
                .runAtFixedRate(
                        this.server,
                        task -> {
                            Location place = carrier.getLocation();
                            double toSeats = pigs.stream()
                                    .mapToDouble(pig -> pig.getLocation().distance(place))
                                    .max()
                                    .orElseThrow();
                            way.add(new Moment(place.toVector().subtract(middle), toSeats));
                        },
                        null,
                        1,
                        1);
    }

    private void isSafe(CablePond pond) throws Exception {
        pond.goWest();
        List<Pig> pigs = pond.parts(Pig.class);
        this.server.at(pond.middle(), () -> {
            Pig stranger = pond.middle().getWorld().spawn(pond.place(CableStation.WEST.bell()), Pig.class);
            for (Pig pig : pigs) {
                isTrue(!pig.addPassenger(stranger), "a pig rides");
                pig.damage(1000);
                isTrue(pig.isValid() && pig.getHealth() > 0, "it is dead");
            }
            stranger.remove();
            return null;
        });
        pond.waitsAt(CableStation.WEST);
    }

    private void comesBack(CablePond pond) throws Exception {
        pond.goWest();
        for (Class<? extends Entity> type : List.of(BlockDisplay.class, Interaction.class, Minecart.class)) {
            replaces(pond, pond.parts(type).getFirst());
        }
        replaces(pond, pond.carrier());
        pond.isWhole();
    }

    private void replaces(CablePond pond, Entity part) throws Exception {
        List<Entity> before = pond.parts();
        this.server.at(pond.middle(), () -> {
            part.remove();
            return null;
        });
        BaseChecks.patiently(
                () -> pond.parts().stream().noneMatch(before::contains), "the rest stays without " + part.getType());
        pond.waitsAt(CableStation.WEST);
    }

    private void isBlocked(CablePond pond) throws Exception {
        pond.goWest();
        Location stone = pond.place(new BlockPos(0, 10, 4));
        pond.set(stone, Material.STONE);
        String blocked = pond.call(CableStation.EAST.bell());
        isTrue(blocked.contains("im Weg"), "said " + blocked);
        Thread.sleep(4000);
        pond.waitsAt(CableStation.WEST);
        pond.set(stone, Material.AIR);
        pond.call(CableStation.EAST.bell());
        pond.waitsAt(CableStation.EAST);
        pond.call(CableStation.WEST.bell());
        pond.waitsAt(CableStation.WEST);
    }

    private void reloads(CablePond pond) throws Exception {
        pond.goWest();
        List<Entity> before = pond.parts();
        pond.load(false);
        BaseChecks.patiently(() -> before.stream().noneMatch(Entity::isValid), "the gondola is not unloaded");
        pond.load(true);
        pond.waitsAt(CableStation.WEST);
        pond.isWhole();
        isTrue(pond.parts().stream().noneMatch(before::contains), "something was saved");
    }

    private void sweeps(CablePond pond) throws Exception {
        Pig old = this.server.at(
                pond.middle(),
                () -> pond.middle()
                        .getWorld()
                        .spawn(
                                pond.place(CableStation.EAST.bell()),
                                Pig.class,
                                pig -> pig.getPersistentDataContainer()
                                        .set(TownFixtures.MARK, PersistentDataType.STRING, "before")));
        BaseChecks.patiently(() -> this.server.at(pond.middle(), () -> !old.isValid()), "it stays");
        pond.isWhole();
    }
}
