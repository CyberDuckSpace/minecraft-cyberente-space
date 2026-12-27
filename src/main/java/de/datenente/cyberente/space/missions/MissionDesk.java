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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.MissionDatabase.State;
import de.datenente.cyberente.space.moon.crystal.CrystalItem;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Accepting missions, handing in crystals and rewards. One step at a time per player: while the database works on one,
 * further clicks are ignored.
 *
 * <p>Crystals leave the inventory before they are saved and come back if that fails. A finished mission is saved with
 * its reward still due, which is only cleared when the player gets it: nobody loses it by leaving.
 */
public final class MissionDesk {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;
    private final MissionDatabase database;
    private final CrystalItem crystals;

    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    public MissionDesk(
            Logger logger, TaskScheduler scheduler, Messages messages, MissionDatabase database, CrystalItem crystals) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
        this.database = database;
        this.crystals = crystals;
    }

    // region Steps
    /** Opens the menu, after an open reward. {@code near} tells whether the player is still at the leader. */
    void visit(Player player, BooleanSupplier near) {
        step(player, () -> this.database.load(player.getUniqueId()), () -> {}, state -> {
            if (state.progress().reward().isPresent()) reward(player, state);
            else menu(player, state, near);
        });
    }

    /** Tells the progress in the chat. */
    void tellProgress(Player player) {
        step(player, () -> this.database.load(player.getUniqueId()), () -> {}, state -> {
            MissionProgress progress = state.progress();
            MissionStage stage = progress.stage();
            if (progress.reward().isPresent()) {
                this.messages.send(player, "mission.progress.reward");
            } else if (progress.active()) {
                int carried = this.crystals.count(player.getInventory());
                this.messages.send(
                        player, "mission.progress.active", stage.number(), progress.delivered(), stage.goal(), carried);
            } else {
                this.messages.send(player, "mission.progress.none");
            }
            this.messages.send(player, "mission.progress.points", state.points(), progress.completed());
        });
    }

    private void accept(Player player, BooleanSupplier near) {
        if (isAway(player, near)) return;
        step(player, () -> this.database.accept(player.getUniqueId()), () -> {}, state -> {
            MissionStage stage = state.progress().stage();
            this.messages.send(player, "mission.accepted", stage.goal());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
        });
    }

    /** {@code missing} is what the menu showed; only this menu can change it. */
    private void deliver(Player player, int missing, BooleanSupplier near) {
        if (isAway(player, near) || this.busy.contains(player.getUniqueId())) return;
        int taken = this.crystals.take(player.getInventory(), missing);
        if (taken == 0) {
            this.messages.send(player, "mission.no-crystals");
            return;
        }
        Runnable giveBack = () -> player.give(this.crystals.create(taken));
        step(player, () -> this.database.deliver(player.getUniqueId(), taken), giveBack, state -> {
            if (state.progress().reward().isPresent()) {
                reward(player, state);
                return;
            }
            this.messages.send(
                    player, "mission.delivered", taken, state.progress().missing());
        });
    }

    /** Hands out the due items once the database knows that they are not due any more. */
    private void reward(Player player, State finished) {
        MissionStage stage = finished.progress().reward().orElseThrow();
        UUID uuid = player.getUniqueId();
        if (!this.busy.add(uuid)) return;
        this.database.rewardDue(uuid, 0).whenComplete((state, error) -> {
            Runnable gone = () -> {
                this.busy.remove(uuid);
                if (error == null) this.database.rewardDue(uuid, stage.number());
            };
            run(player, gone, () -> {
                this.busy.remove(uuid);
                if (error != null) {
                    this.messages.send(player, "mission.unavailable");
                    return;
                }
                List<ItemStack> items = stage.rewards().stream()
                        .map(reward -> ItemStack.of(reward.material(), reward.amount()))
                        .toList();
                // What does not fit is dropped
                player.give(items);
                player.giveExp(stage.experience());
                this.messages.send(player, "mission.finished", stage.number(), rewardText(stage), state.points());
                player.playSound(
                        player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.NEUTRAL, 0.7f, 1f);
            });
        });
    }

    private boolean isAway(Player player, BooleanSupplier near) {
        if (near.getAsBoolean()) return false;
        this.messages.send(player, "mission.too-far");
        return true;
    }

    /** Runs {@code work} and then {@code next}, or {@code undo} if it failed, on the player's thread. */
    private void step(Player player, Supplier<CompletableFuture<State>> work, Runnable undo, Consumer<State> next) {
        UUID uuid = player.getUniqueId();
        if (!this.busy.add(uuid)) return;
        work.get()
                .whenComplete((state, error) -> run(
                        player,
                        () -> {
                            this.busy.remove(uuid);
                            if (error != null) {
                                this.logger.warning(
                                        uuid + " left while the database failed, handed in crystals may be lost");
                            }
                        },
                        () -> {
                            this.busy.remove(uuid);
                            if (error == null) {
                                next.accept(state);
                                return;
                            }
                            undo.run();
                            this.messages.send(player, "mission.unavailable");
                        }));
    }

    /** On the player's thread, or {@code gone} if the player has left. */
    private void run(Player player, Runnable gone, Runnable task) {
        if (this.scheduler.runOn(player, task, gone) == null) gone.run();
    }
    // endregion

    // region Menu
    private void menu(Player player, State state, BooleanSupplier near) {
        MissionProgress progress = state.progress();
        MissionStage stage = progress.stage();
        List<DialogBody> body = new ArrayList<>();
        body.add(line(this.messages.text("mission.menu.story", stage.goal())));
        body.add(line(this.messages.text("mission.menu.reward", rewardText(stage))));
        List<ActionButton> buttons = new ArrayList<>();
        if (progress.active()) {
            int carried = this.crystals.count(player.getInventory());
            body.add(line(this.messages.text("mission.menu.progress", progress.delivered(), stage.goal(), carried)));
            int missing = progress.missing();
            buttons.add(this.dialogs.button(
                    this.messages.text("mission.menu.deliver"), (clicker, view) -> deliver(clicker, missing, near)));
        } else {
            buttons.add(this.dialogs.button(
                    this.messages.text("mission.menu.accept"), (clicker, view) -> accept(clicker, near)));
        }
        body.add(line(this.messages.text("mission.menu.points", state.points())));
        this.dialogs.show(
                player,
                this.messages.text("mission.menu.title", stage.number()),
                body,
                List.of(),
                buttons,
                1,
                this.dialogs.button(this.messages.text("mission.menu.close"), (clicker, view) -> {}));
    }

    private static DialogBody line(Component text) {
        return DialogBody.plainMessage(text);
    }

    private Component rewardText(MissionStage stage) {
        List<Component> parts = new ArrayList<>();
        for (MissionStage.Reward reward : stage.rewards()) {
            parts.add(this.messages.text(
                    "mission.reward.item",
                    reward.amount(),
                    Component.translatable(reward.material().translationKey())));
        }
        parts.add(this.messages.text("mission.reward.experience", stage.experience()));
        parts.add(this.messages.text("mission.reward.points", stage.points()));
        return Component.join(JoinConfiguration.commas(true), parts);
    }
    // endregion
}
