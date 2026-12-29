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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.freight.FreightDatabase.Registration;
import de.datenente.cyberente.space.freight.FreightDatabase.Removal;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Puts loading crates up and takes them away. The database comes first: a crate whose goods it still has stays. */
final class CrateYard {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final FreightDatabase database;
    private final StationBases bases;
    private final CrateItem item;
    private final BooleanSupplier enabled;

    CrateYard(
            TaskScheduler scheduler,
            Messages messages,
            FreightDatabase database,
            StationBases bases,
            CrateItem item,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.bases = bases;
        this.item = item;
        this.enabled = enabled;
    }

    // region Placing
    /** Only where there is a station to bring the goods to, but not in it. Tells the player if not. */
    boolean canPlace(Player player, Block block) {
        String problem = null;
        if (!this.enabled.getAsBoolean()) problem = "auction.disabled";
        else if (this.bases.of(block.getWorld()).isEmpty()) problem = "crate.wrong-world";
        else if (this.bases.isInStation(block)) problem = "crate.in-station";
        if (problem != null) this.messages.send(player, problem);
        return problem == null;
    }

    void placed(Player player, Block block) {
        CrateItem.mark(block, player);
        CrateItem.read(block)
                .ifPresent(crate -> register(player, crate, () -> this.messages.send(player, "crate.placed")));
    }

    /** Goes on once the crate is in the list; one too many falls down again. */
    void register(Player player, Crate crate, Runnable next) {
        this.database.register(crate).whenComplete((result, error) -> {
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else if (result == Registration.KNOWN) this.scheduler.runOn(player, next, null);
            // The block is only left over, e.g. from a world that is older than the database
            else if (result == Registration.BOX) takeAway(crate, false);
            else if (result == Registration.COPY) this.messages.send(player, "crate.copy");
            else {
                this.messages.send(player, "crate.too-many");
                takeAway(crate, player.getGameMode() != GameMode.CREATIVE);
            }
        });
    }
    // endregion

    // region Taking away
    /** The owner can take an empty one away, an admin every one. */
    void dismantle(Player player, Crate crate) {
        boolean isOwner = crate.owner().equals(player.getUniqueId());
        boolean isAdmin = !isOwner && player.hasPermission(AuctionAccess.ADMIN);
        if (!isOwner && !isAdmin) {
            this.messages.send(player, "crate.foreign", crate.ownerName());
            return;
        }
        boolean drops = player.getGameMode() != GameMode.CREATIVE;
        AtomicBoolean isBox = new AtomicBoolean();
        this.database
                .register(crate)
                .whenComplete((result, error) -> isBox.set(result == Registration.BOX))
                .thenCompose(result -> switch (result) {
                    // Nothing is in one that is not in the list, and the goods of a copy are in the other one
                    case TOO_MANY, COPY, BOX -> CompletableFuture.completedFuture(Removal.REMOVED);
                    case KNOWN ->
                        isOwner ? this.database.remove(crate.id()) : this.database.clear(crate.id(), crate.world());
                })
                .whenComplete((removal, error) -> {
                    if (error != null) this.messages.send(player, "common.database-unavailable");
                    else if (removal == Removal.REMOVED) takeAway(crate, drops && !isBox.get());
                    else this.messages.send(player, removal == Removal.IN_USE ? "crate.in-use" : "crate.not-empty");
                });
    }

    /** From any thread. Only if it still stands there: of two at once one item falls down. */
    private void takeAway(Crate crate, boolean drops) {
        World world = crate.findWorld();
        if (world == null) return;
        Location place = new Location(world, crate.x(), crate.y(), crate.z());
        this.scheduler.runAt(place, () -> {
            Block block = place.getBlock();
            if (CrateItem.read(block).filter(crate::isSame).isEmpty()) return;
            block.setType(Material.AIR);
            if (drops) world.dropItemNaturally(place.toCenterLocation(), this.item.create());
        });
    }

    /**
     * Brings what is in a crate that does not stand any more into a station. Tells the player what came of it.
     *
     * @param then on the player's thread
     */
    void rescue(Player player, Crate crate, StationBase base, Consumer<Player> then) {
        ifGone(
                player,
                crate,
                () -> this.database.clear(crate.id(), base.id()).whenComplete((removal, error) -> {
                    if (error != null) this.messages.send(player, "common.database-unavailable");
                    else if (removal == Removal.IN_USE) this.messages.send(player, "crate.in-use");
                    else {
                        this.messages.send(player, "crate.rescued", base.name());
                        this.scheduler.runOn(player, () -> then.accept(player), null);
                    }
                }));
    }

    /** From a crate that is still there the goods have to be carried. */
    private void ifGone(Player player, Crate crate, Runnable next) {
        World world = crate.findWorld();
        if (world == null) {
            next.run();
            return;
        }
        Location place = new Location(world, crate.x(), crate.y(), crate.z());
        world.getChunkAtAsync(place)
                .whenComplete((chunk, error) -> this.scheduler.runAt(place, () -> {
                    boolean isThere = CrateItem.read(place.getBlock())
                            .filter(crate::isSame)
                            .isPresent();
                    if (isThere) this.messages.send(player, "crate.still-there");
                    else next.run();
                }));
    }
    // endregion
}
