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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.town.residents.ChickRow.Place;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/**
 * The chicks of a mother. Their bodies are only there while somebody sees her; without them only their places in the
 * {@link ChickRow} go on. The mother decides on her region where each of them should be, and each goes there on its own one: a row
 * may be in two regions of Folia.
 */
final class Brood {

    /** Looks without anybody who sees the mother, before the chicks go (10 s). */
    private static final int PATIENCE = 20;

    /** What the chicks get to know from their mother. */
    private record Orders(List<Place> places, Activity rest) {}

    private static final class Nest {

        private volatile @Nullable ChickActor chick;

        /** Somebody is on his way to put one in. */
        private volatile boolean isBusy;

        private boolean isEmpty() {
            ChickActor present = this.chick;
            return !this.isBusy && (present == null || present.body().isGone());
        }
    }

    private final Ducks ducks;
    private final DuckLook look;
    private final ChickRow row;
    private final List<Nest> nests;
    private final Runnable onPeep;

    private volatile Orders orders;
    private volatile boolean isNeeded;
    private int unseen = PATIENCE;

    /** On the region of the mother. */
    private final PeepTimer timer = new PeepTimer(new SplittableRandom());

    /** @param onPeep when somebody clicks a chick; on the thread of the player */
    Brood(Ducks ducks, Townsfolk.Chicks chicks, ChickRow row, Runnable onPeep) {
        this.ducks = ducks;
        this.look = DuckLook.chick(chicks.down());
        this.row = row;
        this.nests = IntStream.range(0, chicks.count())
                .mapToObj(number -> new Nest())
                .toList();
        this.onPeep = onPeep;
        this.orders = new Orders(row.places(), Activity.STAND);
    }

    // region Mother
    /**
     * One step, after the one of the mother.
     *
     * @param sleeps whether she sits at home for the night
     * @param rest what she does when she does not walk
     */
    void follow(DuckWalk mother, boolean sleeps, float yaw, Activity rest) {
        if (sleeps) this.row.gather(yaw);
        this.row.follow(mother.position(), mother.swims());
        this.orders = new Orders(this.row.places(), rest);
        if (this.unseen > 0 || sleeps || !this.timer.isTime()) return;
        Nest nest = this.nests.get(ThreadLocalRandom.current().nextInt(this.nests.size()));
        peep(nest, ChickActor::murmur);
    }

    /** Whether the chicks are needed, again and again. */
    void look(DuckBody mother) {
        this.unseen = mother.isSeen() ? 0 : this.unseen + 1;
        this.isNeeded = this.unseen < PATIENCE;
        if (this.unseen > 0) return;
        World world = mother.place().getWorld();
        for (int i = 0; i < this.nests.size(); i++) {
            if (this.nests.get(i).isEmpty()) call(i, world);
        }
    }

    /** They go as soon as they notice it, each on its own region. */
    void end() {
        this.isNeeded = false;
    }
    // endregion

    // region Chicks
    private void call(int number, World world) {
        Location place = place(number, world);
        if (!Residents.isLoaded(place)) return;
        Nest nest = this.nests.get(number);
        nest.isBusy = true;
        this.ducks.scheduler().runAt(place, () -> {
            try {
                bring(number, world);
            } finally {
                nest.isBusy = false;
            }
        });
    }

    private Location place(int number, World world) {
        Place place = this.orders.places().get(number);
        return place.position().toLocation(world, place.yaw(), 0);
    }

    /** On the region where it was a moment ago. */
    private void bring(int number, World world) {
        Location place = place(number, world);
        if (!this.isNeeded || !Residents.isOpen(place)) return;
        Nest nest = this.nests.get(number);
        DuckBody.Person person = DuckBody.Person.chick(this.look, player -> peep(nest));
        DuckBody body = DuckBody.spawn(this.ducks, person, place, player -> true, false);
        ChickActor chick = new ChickActor(this.ducks, body, place.getYaw());
        nest.chick = chick;
        body.live(
                task -> {
                    if (this.isNeeded) {
                        Orders now = this.orders;
                        chick.play(now.places().get(number), now.rest());
                    } else {
                        task.cancel();
                        body.remove();
                    }
                },
                () -> {});
    }

    private void peep(Nest nest) {
        if (peep(nest, ChickActor::peep)) this.onPeep.run();
    }

    private boolean peep(Nest nest, Consumer<ChickActor> how) {
        ChickActor chick = nest.chick;
        if (chick == null) return false;
        this.ducks.scheduler().runOn(chick.body().carrier(), () -> how.accept(chick), null);
        return true;
    }
    // endregion
}
