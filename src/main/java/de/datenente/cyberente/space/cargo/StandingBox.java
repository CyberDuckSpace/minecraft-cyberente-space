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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyOwner;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What the gravity laser asks about one cargo box in the world. As soon as the box lies still, its new place goes into the
 * database: after a crash it stands where it was put down last. On the region of the box.
 */
final class StandingBox implements HeavyOwner {

    /** Less than this it has not moved (blocks). */
    static final double MOVED = 0.05;

    /** Held as still as this from one check to the next one, it may go into a ship (blocks). */
    private static final double STILL = 1;

    /** Of all boxes. */
    record Services(
            BoxYard yard, BoxDatabase database, BoxAccess access, BoxMenu menu, CargoDecks decks, Messages messages) {}

    private final Services services;
    private final UUID id;

    /** Where it was held at the last check. */
    private @Nullable Location seen;

    /** It has just come out of a ship and must leave it before it can go in again. */
    private boolean isFresh;

    StandingBox(Services services, UUID id) {
        this.services = services;
        this.id = id;
        this.isFresh = services.decks().hasJustLeft(id);
    }

    private @Nullable CargoBox box() {
        return this.services.yard().find(this.id);
    }

    @Override
    public boolean mayMove(Player player) {
        CargoBox box = box();
        return box != null
                && !this.services.yard().isBusy(this.id)
                && this.services.access().mayMove(player.getUniqueId(), box);
    }

    @Override
    public void refuse(Player player, Messages messages) {
        CargoBox box = box();
        if (box == null || this.services.yard().isBusy(this.id)) messages.send(player, "cargo.busy");
        else if (box.isSealed()) messages.send(player, "cargo.sealed");
        else messages.send(player, "cargo.foreign", box.ownerName());
    }

    @Override
    public boolean click(Player player, HeavyObject object) {
        CargoBox box = box();
        if (box == null || this.services.yard().isBusy(this.id))
            this.services.messages().send(player, "cargo.busy");
        else this.services.menu().open(player, box);
        return true;
    }

    @Override
    public boolean staysWithoutLaser() {
        return true;
    }

    @Override
    public void check(HeavyObject object) {
        CargoBox box = box();
        if (box == null) {
            object.vanish();
            return;
        }
        if (this.services.yard().isBusy(this.id)) return;
        if (object.isHeld()) {
            checkShip(object, box);
            return;
        }
        this.seen = null;
        // One that nobody may move also falls if the ground is gone, that is not worth writing down
        boolean isMoved = !box.isSealed() || object.lastHolder().isPresent();
        if (isMoved && object.isResting() && !BoxYard.isAt(object, box.place())) save(object, box);
    }

    private void save(HeavyObject object, CargoBox box) {
        UUID mover = object.lastHolder().orElse(box.owner());
        BoxPlace place = BoxPlace.of(object.location());
        this.services.yard().step(this.id, () -> this.services.database().move(this.id, place, mover), result -> {
            // Not allowed any more, e.g. too late: it comes back where it was
            if (result == Result.SEALED) this.services.decks().runOn(object, object::vanish);
        });
    }

    private void checkShip(HeavyObject object, CargoBox box) {
        Location now = object.location();
        Location before = this.seen;
        this.seen = now;
        List<Player> holders = object.holders();
        boolean isAtShip = this.services.decks().isAtShip(now, holders);
        if (!isAtShip) this.isFresh = false;
        boolean isStill = before != null
                && before.getWorld().equals(now.getWorld())
                && before.distanceSquared(now) < STILL * STILL;
        if (isAtShip && isStill && !this.isFresh) this.services.decks().loadFromBehind(now, box, holders);
    }

    @Override
    public void gone(HeavyObject object) {
        this.services.yard().forget(this.id, object);
    }
}
