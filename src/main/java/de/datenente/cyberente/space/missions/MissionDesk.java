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
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
 * Accepting missions, handing in items and rewards. One step at a time per player: while the database works on one,
 * further clicks are ignored.
 *
 * <p>Items leave the inventory before they are saved and come back if that fails. A finished mission is saved with
 * its reward still due, which is only cleared when the player gets it: nobody loses it by leaving.
 */
public final class MissionDesk {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;
    private final MissionDatabase database;
    private final List<Mission> missions;
    private final MissionWallet wallet;

    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    public MissionDesk(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            List<Mission> missions,
            MissionWallet wallet) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
        this.database = database;
        this.missions = missions;
        this.wallet = wallet;
    }

    // region Steps
    /** Opens the menu, after an open reward. {@code near} tells whether the player is still at the leader. */
    void visit(Player player, BooleanSupplier near) {
        if (this.missions.isEmpty()) {
            this.messages.send(player, "mission.none");
            return;
        }
        step(player, () -> this.database.load(player.getUniqueId()), () -> {}, all -> {
            for (Mission mission : this.missions) {
                if (progress(all, mission).reward(mission).isEmpty()) continue;
                reward(player, mission, progress(all, mission));
                return;
            }
            if (this.missions.size() > 1) choose(player, all, near);
            else menu(player, this.missions.getFirst(), progress(all, this.missions.getFirst()), near);
        });
    }

    private static MissionProgress progress(Map<String, MissionProgress> all, Mission mission) {
        return all.getOrDefault(mission.id(), MissionProgress.NONE);
    }

    /** Tells the progress in the chat. */
    void tellProgress(Player player) {
        step(player, () -> this.database.load(player.getUniqueId()), () -> {}, all -> {
            boolean open = false;
            boolean due = false;
            int completed = 0;
            for (Mission mission : this.missions) {
                MissionProgress progress = progress(all, mission);
                completed += progress.completed();
                due |= progress.reward(mission).isPresent();
                if (!progress.active()) continue;
                open = true;
                MissionStage stage = progress.stage(mission);
                this.messages.send(
                        player,
                        "mission.task.active",
                        mission.name(),
                        stage.number(),
                        progress.delivered(),
                        stage.goal(),
                        mission.item().count(player.getInventory()));
            }
            if (due) this.messages.send(player, "mission.progress.reward");
            else if (!open) this.messages.send(player, "mission.progress.none");
            this.messages.send(player, "mission.progress.completed", completed);
        });
    }

    private void accept(Player player, Mission mission, BooleanSupplier near) {
        if (isAway(player, near)) return;
        step(player, () -> this.database.accept(player.getUniqueId(), mission), () -> {}, progress -> {
            this.messages.send(
                    player,
                    "mission.task.accepted",
                    progress.stage(mission).goal(),
                    mission.item().name());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
        });
    }

    /** {@code missing} is what the menu showed; only this menu can change it. */
    private void deliver(Player player, Mission mission, int missing, BooleanSupplier near) {
        if (isAway(player, near) || this.busy.contains(player.getUniqueId())) return;
        MissionItem item = mission.item();
        int taken = item.take(player.getInventory(), missing);
        if (taken == 0) {
            this.messages.send(player, "mission.task.missing", item.name());
            return;
        }
        Runnable giveBack = () -> player.give(item.stacks(taken));
        step(player, () -> this.database.deliver(player.getUniqueId(), mission, taken), giveBack, progress -> {
            if (progress.reward(mission).isPresent()) {
                reward(player, mission, progress);
                return;
            }
            this.messages.send(player, "mission.task.delivered", taken, item.name(), progress.missing(mission));
        });
    }

    /** Hands out the due items once the database knows that they are not due any more. */
    private void reward(Player player, Mission mission, MissionProgress finished) {
        MissionStage stage = finished.reward(mission).orElseThrow();
        UUID uuid = player.getUniqueId();
        if (!this.busy.add(uuid)) return;
        this.database.rewardDue(uuid, mission, 0).whenComplete((progress, error) -> {
            Runnable gone = () -> {
                this.busy.remove(uuid);
                if (error == null) this.database.rewardDue(uuid, mission, stage.number());
            };
            run(player, gone, () -> {
                this.busy.remove(uuid);
                if (error != null) {
                    this.messages.send(player, "mission.unavailable");
                    return;
                }
                List<ItemStack> items = stage.rewards().stream()
                        .flatMap(reward -> reward.item().stacks(reward.amount()).stream())
                        .toList();
                // What does not fit is dropped
                player.give(items);
                player.giveExp(stage.experience());
                this.wallet.payOut(uuid);
                this.messages.send(player, "mission.task.done", mission.name(), stage.number(), rewardText(stage));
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
    private <T> void step(Player player, Supplier<CompletableFuture<T>> work, Runnable undo, Consumer<T> next) {
        UUID uuid = player.getUniqueId();
        if (!this.busy.add(uuid)) return;
        work.get()
                .whenComplete((progress, error) -> run(
                        player,
                        () -> {
                            this.busy.remove(uuid);
                            if (error != null) {
                                this.logger.warning(
                                        uuid + " left while the database failed, handed in items may be lost");
                            }
                        },
                        () -> {
                            this.busy.remove(uuid);
                            if (error == null) {
                                next.accept(progress);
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
    private void choose(Player player, Map<String, MissionProgress> all, BooleanSupplier near) {
        List<ActionButton> buttons = new ArrayList<>();
        for (Mission mission : this.missions) {
            buttons.add(this.dialogs.button(
                    Component.text(mission.name()),
                    (clicker, view) -> menu(clicker, mission, progress(all, mission), near)));
        }
        show(player, this.messages.text("mission.menu.choose"), List.of(), buttons);
    }

    private void menu(Player player, Mission mission, MissionProgress progress, BooleanSupplier near) {
        if (progress.isFinished(mission)) {
            this.messages.send(player, "mission.task.finished", mission.name());
            return;
        }
        MissionStage stage = progress.stage(mission);
        List<DialogBody> body = new ArrayList<>();
        body.add(line(this.messages.text(
                "mission.menu.task", stage.goal(), mission.item().name())));
        if (!mission.description().isBlank()) body.add(line(Component.text(mission.description())));
        body.add(line(this.messages.text("mission.menu.reward", rewardText(stage))));
        ActionButton button;
        if (progress.active()) {
            int carried = mission.item().count(player.getInventory());
            body.add(line(this.messages.text("mission.menu.progress", progress.delivered(), stage.goal(), carried)));
            int missing = progress.missing(mission);
            button = this.dialogs.button(
                    this.messages.text("mission.menu.give"),
                    (clicker, view) -> deliver(clicker, mission, missing, near));
        } else {
            button = this.dialogs.button(
                    this.messages.text("mission.menu.accept"), (clicker, view) -> accept(clicker, mission, near));
        }
        show(player, this.messages.text("mission.menu.stage", mission.name(), stage.number()), body, List.of(button));
    }

    private void show(Player player, Component title, List<DialogBody> body, List<ActionButton> buttons) {
        ActionButton close = this.dialogs.button(this.messages.text("mission.menu.close"), (clicker, view) -> {});
        this.dialogs.show(player, title, body, List.of(), buttons, 1, close);
    }

    private static DialogBody line(Component text) {
        return DialogBody.plainMessage(text);
    }

    private Component rewardText(MissionStage stage) {
        List<Component> parts = new ArrayList<>();
        for (MissionStage.Reward reward : stage.rewards()) {
            parts.add(this.messages.text(
                    "mission.reward.item", reward.amount(), reward.item().name()));
        }
        if (stage.experience() > 0) parts.add(this.messages.text("mission.reward.experience", stage.experience()));
        if (stage.coins() > 0) this.wallet.text(stage.coins()).ifPresent(parts::add);
        return Component.join(JoinConfiguration.commas(true), parts);
    }
    // endregion
}
