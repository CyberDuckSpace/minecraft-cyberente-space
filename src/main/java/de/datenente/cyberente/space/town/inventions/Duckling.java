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
package de.datenente.cyberente.space.town.inventions;

import com.destroystokyo.paper.entity.ai.VanillaGoal;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.town.residents.Ducks;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One wind-up duckling: a chick of the game that walks behind its owner on its own feet. Java players with the pack see the
 * model at its place instead of it. Neither is saved with the world. Its life is a task of the owner; what is done to the
 * entities happens on their region.
 */
final class Duckling {

    static final int STEP_TICKS = 2;

    /** How often it looks for its owner and who sees it. */
    private static final int LOOK_TICKS = 10;

    private static final int INVENTORY_TICKS = 40;

    /** Closer than this it stands (blocks). */
    private static final double CLOSE = 2.5;

    /** Farther away it runs. */
    private static final double FAR = 6;

    /** From here on it does not catch up any more. */
    static final double LOST = 14;

    /** So many looks far behind, and something is in its way (5 s). */
    private static final int PATIENCE = 10;

    private static final double WALKING = 1.2;
    private static final double RUNNING = 1.9;
    private static final double SEEN = 48;

    /** The key turns while it walks; frame 0 is for standing. */
    private static final int WALK_FRAMES = 8;

    private static final float FRAMES = 16;
    private static final float SIZE = 0.6f;
    private static final double MOVES = 0.02;

    private final Ducks ducks;
    private final Player owner;
    private final BooleanSupplier hasModel;
    private final Function<Player, Optional<Location>> rides;
    private final Chicken chick;
    private final ItemDisplay model;
    private final List<ItemStack> frames;

    private Location shown;
    private int frame;
    private int ticks;
    private int behind;

    /** It sits beside its owner in something that moves. */
    private boolean isRiding;

    /** And does not stand beside its owner again yet. */
    private boolean hasGotOff;

    /** On the thread of the owner, where he stands. */
    Duckling(Ducks ducks, Player owner, BooleanSupplier hasModel, Function<Player, Optional<Location>> rides) {
        this.rides = rides;
        this.ducks = ducks;
        this.owner = owner;
        this.hasModel = hasModel;
        this.frames =
                IntStream.rangeClosed(0, WALK_FRAMES).mapToObj(Duckling::look).toList();
        Location place = owner.getLocation();
        place.setPitch(0);
        this.shown = place;
        this.chick = place.getWorld().spawn(place, Chicken.class, this::prepare);
        this.model = place.getWorld().spawn(place, ItemDisplay.class, display -> {
            ducks.mark(display);
            display.setVisibleByDefault(false);
            display.setItemStack(this.frames.getFirst());
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setTeleportDuration(STEP_TICKS + 1);
            display.setTransformation(new Transformation(
                    new Vector3f(0, SIZE / 2, 0), new Quaternionf(), new Vector3f(SIZE), new Quaternionf()));
        });
        updateViewers();
    }

    private void prepare(Chicken chicken) {
        this.ducks.mark(chicken);
        chicken.setVisibleByDefault(false);
        chicken.setBaby();
        chicken.setAgeLock(true);
        chicken.setSilent(true);
        chicken.setInvulnerable(true);
        chicken.setCollidable(false);
        chicken.setCanPickupItems(false);
        chicken.setRemoveWhenFarAway(false);
        // It only swims by itself
        Bukkit.getMobGoals().getAllGoals(chicken).stream()
                .filter(goal -> !goal.getKey().equals(VanillaGoal.FLOAT))
                .forEach(goal -> Bukkit.getMobGoals().removeGoal(chicken, goal));
    }

    private static ItemStack look(int frame) {
        ItemStack item = ItemStack.of(Invention.WIND_UP_DUCKLING.material());
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addString(SpaceKeys.of(Invention.WIND_UP_DUCKLING.id()).asString())
                        .addFloat(frame / FRAMES));
        return item;
    }

    // region Life
    /**
     * Until the owner has it no longer.
     *
     * @param mayStay asked on the thread of the owner
     * @param onGone once, whatever the reason
     */
    void live(Predicate<Player> mayStay, Runnable onGone) {
        Runnable end = () -> {
            remove();
            onGone.run();
        };
        TaskHandle life = this.ducks
                .scheduler()
                .runOnTimer(
                        this.owner,
                        task -> {
                            if (step(mayStay)) return;
                            task.cancel();
                            end.run();
                        },
                        end,
                        STEP_TICKS,
                        STEP_TICKS);
        if (life == null) end.run();
    }

    /** From any thread. */
    void remove() {
        for (Entity part : List.of(this.chick, this.model)) {
            this.ducks.scheduler().runOn(part, part::remove, null);
        }
    }

    /** @return false when it has to go */
    private boolean step(Predicate<Player> mayStay) {
        this.ticks += STEP_TICKS;
        if (!mayStay.test(this.owner) || !isWhole()) return false;
        if (this.ticks % INVENTORY_TICKS == 0 && !hasItem()) return false;
        Location goal = this.owner.getLocation();
        if (!Bukkit.isOwnedByCurrentRegion(this.chick)) {
            fetch(goal);
            return true;
        }
        boolean looks = this.ticks % LOOK_TICKS == 0;
        if (looks) updateViewers();
        Location seat = this.rides.apply(this.owner).orElse(null);
        if (seat != null) {
            ride(seat);
            return true;
        }
        if (this.isRiding) getOff();
        if (looks) follow(goal);
        show();
        return true;
    }

    /** Its chunk may be gone, or somebody has removed it with a command. */
    private boolean isWhole() {
        return this.chick.isValid() && this.model.isValid() && this.owner.getWorld() == this.chick.getWorld();
    }

    /** Whoever gives it away has no duckling. */
    private boolean hasItem() {
        for (ItemStack item : this.owner.getInventory().getContents()) {
            if (InventionItems.is(item, Invention.WIND_UP_DUCKLING)) return true;
        }
        return InventionItems.is(this.owner.getItemOnCursor(), Invention.WIND_UP_DUCKLING);
    }
    // endregion

    // region Movement
    private void follow(Location goal) {
        double distance = this.chick.getLocation().distance(goal);
        this.behind = distance > FAR ? this.behind + 1 : 0;
        if (distance > LOST || this.behind > PATIENCE || this.hasGotOff) {
            fetch(goal);
        } else if (distance > CLOSE) {
            this.chick.getPathfinder().moveTo(this.owner, distance > FAR ? RUNNING : WALKING);
        } else {
            this.chick.getPathfinder().stopPathfinding();
        }
    }

    /** Not while the owner falls or flies: it would only fall, too. */
    private void fetch(Location goal) {
        if (this.ticks % LOOK_TICKS != 0 || !hasGround()) return;
        this.hasGotOff = false;
        Location place = goal.clone();
        place.setPitch(0);
        this.ducks.scheduler().runOn(this.chick, () -> this.chick.teleportAsync(place), null);
    }

    /** It moves with its owner, and does not fall. */
    private void ride(Location seat) {
        if (!this.isRiding) {
            this.isRiding = true;
            this.chick.getPathfinder().stopPathfinding();
            hold(true);
        }
        this.chick.teleportAsync(seat);
        show(seat, 0);
    }

    /** With the next look it is where its owner is. */
    private void getOff() {
        this.isRiding = false;
        this.hasGotOff = true;
        hold(false);
    }

    private void hold(boolean isHeld) {
        this.chick.setAware(!isHeld);
        this.chick.setGravity(!isHeld);
    }

    private boolean hasGround() {
        return !this.owner.isFlying()
                && !this.owner.isGliding()
                && !this.owner.isInsideVehicle()
                && (this.owner.isInWater()
                        || this.owner
                                .getLocation()
                                .subtract(0, 0.2, 0)
                                .getBlock()
                                .isSolid());
    }
    // endregion

    // region Look
    /** The model goes where the chick is. */
    private void show() {
        Location here = this.chick.getLocation();
        here.setYaw(this.chick.getBodyYaw());
        here.setPitch(0);
        show(here, moves(here) ? this.frame % WALK_FRAMES + 1 : 0);
    }

    private boolean moves(Location here) {
        return here.getWorld() != this.shown.getWorld() || here.distance(this.shown) > MOVES;
    }

    private void show(Location here, int next) {
        if (next != this.frame) {
            this.frame = next;
            this.model.setItemStack(this.frames.get(next));
        }
        if (!moves(here) && here.getYaw() == this.shown.getYaw()) return;
        this.shown = here;
        this.model.teleportAsync(here);
    }

    /** Again and again: people come near, and the pack may be loaded long after the join. */
    private void updateViewers() {
        for (Player player : this.chick.getLocation().getNearbyPlayers(SEEN)) {
            if (!Bukkit.isOwnedByCurrentRegion(player)) continue;
            boolean isWelcome = player.canSee(this.owner);
            boolean seesModel =
                    this.hasModel.getAsBoolean() && this.ducks.viewers().seesSkin(player);
            set(player, this.model, isWelcome && seesModel);
            set(player, this.chick, isWelcome && !seesModel);
        }
    }

    private void set(Player player, Entity part, boolean isVisible) {
        if (player.canSee(part) == isVisible) return;
        if (isVisible) player.showEntity(this.ducks.plugin(), part);
        else player.hideEntity(this.ducks.plugin(), part);
    }
    // endregion
}
