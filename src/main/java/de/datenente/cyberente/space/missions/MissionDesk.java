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
import java.util.Optional;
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
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Accepting missions, handing in items and rewards. One step at a time per player: while the database works on one,
 * further clicks are ignored.
 *
 * <p>Items leave the inventory before they are saved and come back if that fails. A finished mission is saved with
 * its reward still due, which is only cleared when the player gets it: nobody loses it by leaving. What is done
 * outside is counted here as well.
 */
public final class MissionDesk {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;
    private final MissionDatabase database;
    private final List<Mission> missions;
    private final MissionWallet wallet;
    private final MissionBoard board;

    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    public MissionDesk(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            List<Mission> missions,
            MissionWallet wallet,
            MissionBoard board) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
        this.database = database;
        this.missions = missions;
        this.wallet = wallet;
        this.board = board;
    }

    // region Steps
    /** Opens the menu, after an open reward. {@code near} tells whether the player is still at the leader. */
    void visit(Player player, BooleanSupplier near) {
        step(player, () -> this.database.load(player.getUniqueId()), () -> {}, all -> {
            for (Mission mission : this.missions) {
                if (progress(all, mission).reward(mission).isEmpty()) continue;
                reward(player, mission, progress(all, mission));
                return;
            }
            List<Assignment> offered = this.missions.stream()
                    .map(mission -> assignment(player, mission, progress(all, mission)))
                    .filter(offer ->
                            offer.progress().active() || offer.mission().task().isOpen())
                    .toList();
            if (offered.isEmpty()) this.messages.send(player, "mission.none");
            else if (offered.size() > 1) choose(player, offered, near);
            else menu(player, offered.getFirst(), near);
        });
    }

    private static MissionProgress progress(Map<String, MissionProgress> all, Mission mission) {
        return all.getOrDefault(mission.id(), MissionProgress.NONE);
    }

    private static Assignment assignment(Player player, Mission mission, MissionProgress progress) {
        return new Assignment(player.getUniqueId(), mission, progress);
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
                tell(player, assignment(player, mission, progress));
            }
            if (due) this.messages.send(player, "mission.progress.reward");
            else if (!open) this.messages.send(player, "mission.progress.nothing");
            this.messages.send(player, "mission.progress.completed", completed);
        });
    }

    private void tell(Player player, Assignment assignment) {
        Mission mission = assignment.mission();
        MissionProgress progress = assignment.progress();
        MissionStage stage = progress.stage(mission);
        MissionItem item = assignment.item().orElse(null);
        if (item == null) {
            this.messages.send(
                    player,
                    "mission.task.active-outside",
                    mission.name(),
                    stage.number(),
                    progress.delivered(),
                    stage.goal());
        } else {
            this.messages.send(
                    player,
                    "mission.task.active",
                    mission.name(),
                    stage.number(),
                    progress.delivered(),
                    stage.goal(),
                    item.count(player.getInventory()));
        }
        ways(player, assignment).forEach(player::sendMessage);
    }

    /** Where to go and where to bring it, as text. */
    private List<Component> ways(Player player, Assignment assignment) {
        List<Component> ways = new ArrayList<>();
        target(player, assignment).ifPresent(ways::add);
        if (assignment.mission().task().isForLeader()) ways.add(this.messages.text("mission.delivery.leader"));
        assignment
                .delivery(player.getWorld())
                .map(place -> this.messages.text("mission.delivery.garage", place.getBlockX(), place.getBlockZ()))
                .ifPresent(ways::add);
        return ways;
    }

    private Optional<Component> target(Player player, Assignment assignment) {
        return assignment
                .place(player.getWorld())
                .map(place -> this.messages.text(
                        "mission.target",
                        place.getBlockX(),
                        place.getBlockZ(),
                        place.getWorld().getName()));
    }

    private void accept(Player player, Mission mission, BooleanSupplier near) {
        if (isAway(player, near)) return;
        step(player, () -> this.database.accept(player.getUniqueId(), mission), () -> {}, progress -> {
            this.board.update(player.getUniqueId(), mission, progress);
            this.messages.send(
                    player,
                    "mission.task.accepted",
                    mission.task().goal(progress.stage(mission).goal()));
            ways(player, assignment(player, mission, progress)).forEach(player::sendMessage);
            player.give(mission.task().supplies());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1f, 1f);
        });
    }

    /** {@code shown} is what the menu showed; only this menu can change it. */
    private void deliver(Player player, Assignment shown, MissionItem item, BooleanSupplier near) {
        if (isAway(player, near) || this.busy.contains(player.getUniqueId())) return;
        Mission mission = shown.mission();
        int taken = item.take(player.getInventory(), shown.missing());
        if (taken == 0) {
            this.messages.send(player, "mission.task.missing", item.name());
            return;
        }
        Runnable giveBack = () -> player.give(item.stacks(taken));
        step(player, () -> this.database.deliver(player.getUniqueId(), mission, taken), giveBack, progress -> {
            this.board.update(player.getUniqueId(), mission, progress);
            if (progress.reward(mission).isPresent()) {
                reward(player, mission, progress);
                return;
            }
            this.messages.send(player, "mission.task.delivered", taken, item.name(), progress.missing(mission));
            target(player, assignment(player, mission, progress)).ifPresent(player::sendMessage);
        });
    }

    /**
     * Counts something the player did outside. From any thread.
     *
     * @param done whether it is saved
     * @return false if the player is in the middle of another step: try again later
     */
    public boolean count(Player player, Mission mission, Consumer<Boolean> done) {
        UUID uuid = player.getUniqueId();
        if (!this.busy.add(uuid)) return false;
        this.database.advance(uuid, mission).whenComplete((progress, error) -> {
            this.busy.remove(uuid);
            if (error == null) this.board.update(uuid, mission, progress);
            done.accept(error == null);
            if (error != null) return;
            run(player, () -> {}, () -> {
                boolean finished = progress.reward(mission).isPresent();
                if (finished) this.messages.send(player, "mission.task.finished-outside", mission.name());
                else tell(player, assignment(player, mission, progress));
            });
        });
        return true;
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
    private void choose(Player player, List<Assignment> offered, BooleanSupplier near) {
        List<ActionButton> buttons = new ArrayList<>();
        for (Assignment offer : offered) {
            buttons.add(this.dialogs.button(
                    Component.text(offer.mission().name()),
                    Material.WRITABLE_BOOK,
                    (clicker, view) -> menu(clicker, offer, near)));
        }
        show(player, this.messages.text("mission.menu.choose"), List.of(), buttons);
    }

    private void menu(Player player, Assignment shown, BooleanSupplier near) {
        Mission mission = shown.mission();
        MissionProgress progress = shown.progress();
        if (progress.isFinished(mission)) {
            this.messages.send(player, "mission.task.finished", mission.name());
            return;
        }
        MissionStage stage = progress.stage(mission);
        List<DialogBody> body = new ArrayList<>();
        body.add(line(this.messages.text("mission.menu.job", mission.task().goal(stage.goal()))));
        if (!mission.description().isBlank()) body.add(line(Component.text(mission.description())));
        body.add(line(this.messages.text("mission.menu.reward", rewardText(stage))));
        ways(player, shown).forEach(way -> body.add(line(way)));
        ActionButton button = progress.active()
                ? next(player, shown, body, near)
                : this.dialogs.button(
                        this.messages.text("mission.menu.accept"),
                        Material.LIME_DYE,
                        (clicker, view) -> accept(clicker, mission, near));
        show(player, this.messages.text("mission.menu.stage", mission.name(), stage.number()), body, List.of(button));
    }

    /** Adds how far it is and returns the button for the next step. */
    private ActionButton next(Player player, Assignment shown, List<DialogBody> body, BooleanSupplier near) {
        int done = shown.progress().delivered();
        int goal = shown.progress().stage(shown.mission()).goal();
        MissionItem item = shown.item().orElse(null);
        if (item == null) {
            body.add(line(this.messages.text("mission.menu.progress-outside", done, goal)));
            return this.dialogs.button(this.messages.text("mission.menu.go"), Material.COMPASS, (clicker, view) -> {});
        }
        body.add(line(this.messages.text("mission.menu.progress", done, goal, item.count(player.getInventory()))));
        return this.dialogs.button(
                this.messages.text("mission.menu.give"),
                Material.CHEST,
                (clicker, view) -> deliver(clicker, shown, item, near));
    }

    private void show(Player player, Component title, List<DialogBody> body, List<ActionButton> buttons) {
        ActionButton close =
                this.dialogs.button(this.messages.text("mission.menu.close"), Material.BARRIER, (clicker, view) -> {});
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
