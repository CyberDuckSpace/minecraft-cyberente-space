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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxDatabase.Step;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.Crate;
import de.datenente.cyberente.space.gravity.HeavyKind;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * Shows the cargo boxes of this server in the world. What happens to a box is first written into the database, and only its
 * answer changes something here: so whatever fails, the box is where the database has it. Nothing of it is saved in the
 * world, what is missing there comes back within a second.
 */
final class BoxYard {

    private static final int LOOK_TICKS = 20;

    /** So often everything is read again, for what other servers have done and for what was missed. */
    private static final int RELOAD_LOOKS = 60;

    /** So often the database is asked again after it did not answer. */
    private static final int ASK_AGAIN_LOOKS = 5;

    /** If something was built where it stood, it is put on top of it (blocks). */
    private static final int HIGHER = 64;

    /** What the yard needs. */
    record Services(TaskScheduler scheduler, BoxDatabase database, HeavyObjects heavy, BooleanSupplier enabled) {}

    private final Services services;
    private final BoxBook book = new BoxBook();

    /** Those that stand in a world of this server. */
    private final Map<UUID, CargoBox> standing = new ConcurrentHashMap<>();

    private final Map<UUID, HeavyObject> objects = new ConcurrentHashMap<>();

    /** The box of the entity that is clicked. */
    private final Map<UUID, UUID> anchors = new ConcurrentHashMap<>();

    /** Something is happening to them right now. */
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    /** The database did not answer: nobody knows where they are, and nobody can do anything with them. */
    private final Set<UUID> unknown = ConcurrentHashMap.newKeySet();

    private final Function<UUID, StandingBox> owners;
    private final BiConsumer<Location, UUID> clearBlock;
    private volatile Consumer<CargoBox> news = box -> {};
    private int looks;

    /**
     * @param owners makes what the gravity laser asks about a box
     * @param clearBlock takes the block of an old loading crate away that has become this box
     */
    BoxYard(Services services, Function<UUID, StandingBox> owners, BiConsumer<Location, UUID> clearBlock) {
        this.services = services;
        this.owners = owners;
        this.clearBlock = clearBlock;
    }

    /** @param news hears of every change of a box, on any thread */
    void start(Consumer<CargoBox> news) {
        this.news = news;
        this.services.scheduler().runGlobalTimer(task -> look(), LOOK_TICKS, LOOK_TICKS);
    }

    private void look() {
        if (this.looks % RELOAD_LOOKS == 0) reload();
        if (this.looks % ASK_AGAIN_LOOKS == 0) this.unknown.forEach(this::changed);
        this.looks++;
        this.standing.values().forEach(this::showIfLoaded);
    }

    // region What the database says
    private void reload() {
        if (!this.services.database().getHibernateConnection().isConnected()) return;
        if (this.services.enabled().getAsBoolean()) {
            this.services.database().blocks().thenAccept(crates -> crates.forEach(this::convert));
        }
        long question = this.book.question();
        this.services.database().standing().thenAccept(boxes -> {
            boxes.forEach(box -> accept(box, question));
            Set<UUID> there = boxes.stream().map(CargoBox::id).collect(Collectors.toSet());
            this.standing.keySet().stream().filter(id -> !there.contains(id)).forEach(this::changed);
        });
    }

    private void convert(Crate crate) {
        step(crate.id(), () -> this.services.database().convert(crate), result -> {});
    }

    /** Asks how it is now. From any thread. */
    void changed(UUID id) {
        long question = this.book.question();
        this.services.database().look(id).whenComplete((box, error) -> {
            if (error != null) {
                if (this.standing.containsKey(id)) this.unknown.add(id);
                return;
            }
            this.unknown.remove(id);
            box.ifPresent(found -> accept(found, question));
        });
    }

    /** From a trade that has just been done. */
    void accept(CargoBox box) {
        accept(box, this.book.question());
    }

    private void accept(CargoBox box, long question) {
        if (!this.book.isNews(box, question)) return;
        boolean isHere = box.isStanding() && this.services.database().isHere(box);
        CargoBox before = isHere ? this.standing.put(box.id(), box) : this.standing.remove(box.id());
        HeavyObject object = this.objects.get(box.id());
        if (object != null) {
            this.services.scheduler().runOn(object.anchor(), () -> compare(object, before, isHere ? box : null), null);
        }
        this.news.accept(box);
    }

    /** What stands there has to go if the box is somewhere else now. On its region. */
    private static void compare(HeavyObject object, @Nullable CargoBox before, @Nullable CargoBox now) {
        if (now == null || isTakenBack(before, now)) object.vanish();
        else if (before != null
                && !before.place().equals(now.place())
                && object.isResting()
                && !isAt(object, now.place())) object.vanish();
    }

    /** The carrier does not have the order any more: it leaves them, also out of the laser. */
    static boolean isTakenBack(@Nullable CargoBox before, CargoBox now) {
        if (before == null || before.order() == null || before.order().trip() == null) return false;
        return !now.isCarriedBy(before.order().trip().carrier())
                && !before.place().equals(now.place());
    }

    static boolean isAt(HeavyObject object, BoxPlace place) {
        Location there = place.find();
        Location here = object.location();
        return there != null
                && there.getWorld().equals(here.getWorld())
                && there.distanceSquared(here) < StandingBox.MOVED * StandingBox.MOVED;
    }
    // endregion

    // region Steps
    /**
     * Something happens to a box; one thing at a time. From any thread.
     *
     * @param then what came of it, null if the database did not answer; on any thread
     * @return false if something else is going on: then nothing happens
     */
    boolean step(UUID id, Supplier<CompletableFuture<Step>> work, Consumer<@Nullable Result> then) {
        if (!this.busy.add(id)) return false;
        long question = this.book.question();
        work.get().whenComplete((step, error) -> {
            if (error == null) {
                if (step.box() != null) accept(step.box(), question);
            } else {
                // It may have happened all the same
                this.unknown.add(id);
            }
            this.busy.remove(id);
            then.accept(error == null ? step.result() : null);
        });
        return true;
    }

    boolean isBusy(UUID id) {
        return this.busy.contains(id) || this.unknown.contains(id);
    }
    // endregion

    // region In the world
    private void showIfLoaded(CargoBox box) {
        if (this.objects.containsKey(box.id()) || isBusy(box.id())) return;
        Location place = box.place().find();
        if (place == null || !place.getWorld().isChunkLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4)) return;
        this.services.scheduler().runAt(place, () -> show(box.id(), place));
    }

    /** On the region of the place. */
    private void show(UUID id, Location place) {
        CargoBox box = this.standing.get(id);
        if (box == null
                || this.objects.containsKey(id)
                || !place.equals(box.place().find())) return;
        this.clearBlock.accept(place, id);
        HeavyKind kind = kind(box.size());
        for (int up = 0; up <= HIGHER; up++) {
            Location free = place.clone().add(0, up, 0);
            if (!this.services.heavy().hasRoom(free, kind)) continue;
            this.services.heavy().spawn(kind, this.owners.apply(id), free).ifPresent(object -> {
                this.anchors.put(object.anchor().getUniqueId(), id);
                HeavyObject other = this.objects.putIfAbsent(id, object);
                if (other != null) object.vanish();
            });
            return;
        }
    }

    static HeavyKind kind(BoxSize size) {
        return size == BoxSize.LARGE ? HeavyKind.CARGO_BOX_LARGE : HeavyKind.CARGO_BOX_SMALL;
    }

    void forget(UUID id, HeavyObject object) {
        this.anchors.remove(object.anchor().getUniqueId());
        this.objects.remove(id, object);
    }

    /** How a box that stands here is; null if it does not. */
    @Nullable CargoBox find(UUID id) {
        return this.standing.get(id);
    }

    /** The box this entity belongs to. */
    Optional<CargoBox> of(Entity entity) {
        UUID id = this.anchors.get(entity.getUniqueId());
        return id == null ? Optional.empty() : Optional.ofNullable(this.standing.get(id));
    }

    @Nullable HeavyObject object(UUID id) {
        return this.objects.get(id);
    }

    List<UUID> shown() {
        return List.copyOf(this.objects.keySet());
    }
    // endregion
}
