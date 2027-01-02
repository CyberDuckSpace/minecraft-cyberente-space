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

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.hibernate.database.PlayerDatabase;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.messages.TextClicks;
import de.datenente.cyberente.space.menus.Windows;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /mission admin <what> <player> ...}, also for players who are offline and from the console. What takes something away
 * has to be confirmed, and every change is logged with the name of the admin.
 */
final class MissionAdmin {

    static final String PERMISSION = "cyberente.missions.admin";

    /** The literal, and the first word of its arguments. */
    static final String NAME = "admin";

    static final String CONFIRM = "confirm";
    private static final String SELF = "@s";
    static final int MAX_BREAK_MINUTES = (int) (MissionProgress.BREAK_MILLIS / 60_000);

    /** What can be done, all but the first two with a mission. */
    enum Action {
        SHOW(""),
        LEVEL("mission.admin.level"),
        GIVE("mission.admin.give"),
        CANCEL("mission.admin.cancel"),
        FINISH("mission.admin.finish"),
        FAIL("mission.admin.fail"),
        UNLOCK("mission.admin.unlock"),
        LOCK("mission.admin.lock"),
        PAUSE("mission.admin.pause");

        private final String doneKey;

        Action(String doneKey) {
            this.doneKey = doneKey;
        }

        String word() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Optional<Action> of(String word) {
            return Arrays.stream(values())
                    .filter(action -> action.word().equals(word))
                    .findFirst();
        }
    }

    /** Somebody who was here before. */
    record Target(UUID id, String name) {}

    /**
     * One order.
     *
     * @param words behind the player
     * @param then after the answer, on any thread
     */
    record Order(CommandSender sender, Action action, Target target, List<String> words, Runnable then) {

        boolean isConfirmed() {
            return !this.words.isEmpty() && this.words.getLast().equals(CONFIRM);
        }

        /** The same with the word that confirms it. */
        String confirming() {
            return "/mission " + NAME + " " + this.action.word() + " " + this.target.name() + " "
                    + String.join(" ", this.words) + " " + CONFIRM;
        }

        OptionalInt number(int min, int max) {
            if (this.words.size() < 2 || !this.words.get(1).matches("\\d{1,4}")) return OptionalInt.empty();
            int number = Integer.parseInt(this.words.get(1));
            return number < min || number > max ? OptionalInt.empty() : OptionalInt.of(number);
        }
    }

    private final Logger logger;
    private final Messages messages;
    private final PlayerDatabase players;
    private final MissionRules rules;
    private final MissionControl control;
    private final PartyRuns runs;
    private final MissionTexts texts;
    private final MissionAdminMenu menu;

    MissionAdmin(
            Logger logger,
            Messages messages,
            PlayerDatabase players,
            MissionRules rules,
            MissionControl control,
            PartyRuns runs,
            MissionTexts texts,
            Windows windows) {
        this.logger = logger;
        this.messages = messages;
        this.players = players;
        this.rules = rules;
        this.control = control;
        this.runs = runs;
        this.texts = texts;
        this.menu = new MissionAdminMenu(this, windows, messages, rules, control, runs, texts);
    }

    // region Orders
    /** @param words behind {@link #NAME} */
    void execute(CommandSender sender, List<String> words) {
        if (words.isEmpty() && sender instanceof Player admin) {
            this.menu.players(admin);
            return;
        }
        Action action = words.isEmpty()
                ? null
                : Action.of(words.getFirst().toLowerCase(Locale.ROOT)).orElse(null);
        if (action == null || words.size() < 2) {
            usage(sender);
            return;
        }
        List<String> rest = List.copyOf(words.subList(2, words.size()));
        find(sender, words.get(1)).whenComplete((target, error) -> {
            if (error != null) this.messages.send(sender, "mission.unavailable");
            else if (target.isEmpty()) this.messages.send(sender, "mission.admin.no-player", words.get(1));
            else if (action == Action.SHOW && sender instanceof Player admin) this.menu.player(admin, target.get());
            else run(new Order(sender, action, target.get(), rest, () -> {}));
        });
    }

    private void usage(CommandSender sender) {
        this.messages.send(sender, "mission.admin.usage", MAX_BREAK_MINUTES, MissionLevel.MAX);
    }

    CompletableFuture<Optional<Target>> find(CommandSender sender, String name) {
        Player online = name.equals(SELF) && sender instanceof Player self ? self : Bukkit.getPlayerExact(name);
        if (online != null) {
            return CompletableFuture.completedFuture(Optional.of(new Target(online.getUniqueId(), online.getName())));
        }
        return this.players
                .getPlayer(name)
                .thenApply(
                        found -> found.map(player -> new Target(UUID.fromString(player.getUuid()), player.getName())));
    }

    void run(Order order) {
        switch (order.action()) {
            case SHOW -> show(order);
            case LEVEL -> level(order);
            default -> mission(order);
        }
    }

    private void mission(Order order) {
        String id = order.words().isEmpty() ? "" : order.words().getFirst();
        Mission mission = this.rules.byId(id).orElse(null);
        if (mission == null) {
            if (id.isEmpty()) usage(order.sender());
            else this.messages.send(order.sender(), "mission.admin.no-mission", id);
            return;
        }
        UUID player = order.target().id();
        switch (order.action()) {
            case GIVE -> tell(order, mission.name(), this.control.give(player, mission));
            case FINISH -> tell(order, mission.name(), this.control.finish(player, mission));
            case UNLOCK -> tell(order, mission.name(), this.control.unlock(player, mission, true));
            case LOCK -> tell(order, mission.name(), this.control.unlock(player, mission, false));
            case CANCEL -> {
                if (isSure(order, mission.name(), lossOf(player, mission))) {
                    tell(order, mission.name(), this.control.cancel(player, mission));
                }
            }
            case FAIL -> {
                if (isSure(order, mission.name(), lossOf(player, mission))) {
                    tell(order, mission.name(), this.control.fail(player, mission, FailReason.STOPPED));
                }
            }
            case PAUSE -> pause(order, mission);
            default -> usage(order.sender());
        }
    }

    private void pause(Order order, Mission mission) {
        OptionalInt minutes = order.number(0, MAX_BREAK_MINUTES);
        if (minutes.isEmpty()) {
            usage(order.sender());
            return;
        }
        tell(order, mission.name(), this.control.pause(order.target().id(), mission, minutes.getAsInt() * 60_000L));
    }

    private void level(Order order) {
        MissionType type = order.words().isEmpty()
                ? null
                : MissionType.byId(order.words().getFirst()).orElse(null);
        OptionalInt level = order.number(1, MissionLevel.MAX);
        if (type == null || level.isEmpty()) {
            usage(order.sender());
            return;
        }
        look(order, all -> {
            boolean isLower = level.getAsInt() < this.rules.level(type, all).level();
            String name = this.messages.raw(type.nameKey());
            if (isLower && !isSure(order, name, "mission.admin.loses-level")) return;
            tell(order, name, this.control.level(order.target().id(), type, level.getAsInt()));
        });
    }
    // endregion

    // region Confirming
    /** The key of the message that says what is lost. */
    String lossOf(UUID player, Mission mission) {
        boolean isParty = this.runs
                .assignment(player)
                .filter(assignment -> assignment.mission().equals(mission))
                .isPresent();
        return isParty ? "mission.admin.loses-party" : "mission.admin.loses-stage";
    }

    /** Otherwise it says what is lost and how to go on. */
    private boolean isSure(Order order, String subject, String lossKey) {
        if (order.isConfirmed()) return true;
        String command = order.confirming();
        this.messages.send(order.sender(), lossKey, order.target().name(), subject);
        this.messages.send(
                order.sender(),
                "mission.admin.confirm",
                TextClicks.whole(
                        this.messages.text("mission.admin.command", command), ClickEvent.suggestCommand(command)));
        return false;
    }
    // endregion

    // region Answers
    private void tell(Order order, String subject, CompletableFuture<MissionResult> work) {
        String target = order.target().name();
        work.whenComplete((result, error) -> {
            if (error != null) {
                this.messages.send(order.sender(), "mission.unavailable");
                return;
            }
            if (result == MissionResult.DONE) {
                this.logger.info(order.sender().getName() + ": mission "
                        + order.action().word() + " " + target + " " + String.join(" ", order.words()));
            }
            this.messages.send(
                    order.sender(),
                    result == MissionResult.DONE ? order.action().doneKey : refusal(result),
                    target,
                    subject,
                    order.words().size() > 1 ? order.words().get(1) : "");
            order.then().run();
        });
    }

    private static String refusal(MissionResult result) {
        return switch (result) {
            case ALREADY_ACCEPTED -> "mission.admin.already-accepted";
            case NOTHING_LEFT -> "mission.admin.nothing-left";
            case REWARD_DUE -> "mission.admin.reward-due";
            case SWITCHED_OFF -> "mission.disabled";
            case DONE, NOT_ACCEPTED -> "mission.admin.not-accepted";
        };
    }

    private void look(Order order, Consumer<Map<String, MissionProgress>> then) {
        this.control.look(order.target().id()).whenComplete((all, error) -> {
            if (error != null) this.messages.send(order.sender(), "mission.unavailable");
            else then.accept(all);
        });
    }

    private void show(Order order) {
        CommandSender sender = order.sender();
        UUID player = order.target().id();
        look(order, all -> {
            this.messages.send(sender, "mission.admin.show", order.target().name());
            this.texts.levels(this.rules.levels(all)).forEach(sender::sendMessage);
            Stream.concat(this.runs.assignment(player).stream(), this.rules.accepted(player, all).stream())
                    .forEach(assignment -> this.messages.send(
                            sender,
                            assignment.isParty() ? "mission.admin.show-party" : "mission.admin.show-accepted",
                            assignment.mission().name(),
                            assignment.progress().stage(assignment.mission()).number(),
                            assignment.progress().delivered(),
                            assignment.progress().stage(assignment.mission()).goal()));
            long now = System.currentTimeMillis();
            for (Mission mission : this.rules.missions()) {
                MissionProgress progress = MissionRules.progress(all, mission);
                long wait = progress.waitMillis(now);
                if (wait > 0) {
                    this.messages.send(sender, "mission.admin.show-break", mission.name(), MissionTexts.duration(wait));
                }
                if (progress.unlocked()) this.messages.send(sender, "mission.admin.show-unlocked", mission.name());
            }
        });
    }
    // endregion

    /** {@code admin} with everything behind it. */
    LiteralArgumentBuilder<CommandSourceStack> arguments(Nodes nodes) {
        LiteralArgumentBuilder<CommandSourceStack> admin = nodes.literal(NAME, PERMISSION);
        for (Action action : Action.values()) {
            LiteralArgumentBuilder<CommandSourceStack> literal = nodes.literal(action.word());
            admin.then(
                    switch (action) {
                        case SHOW -> literal.then(nodes.player("spieler"));
                        case LEVEL ->
                            literal.then(nodes.choices(
                                    nodes.player("spieler"),
                                    Arrays.stream(MissionType.values())
                                            .map(MissionType::id)
                                            .toList(),
                                    nodes.integer("level", 1, MissionLevel.MAX).then(nodes.literal(CONFIRM))));
                        default ->
                            literal.then(nodes.player("spieler")
                                    .then(nodes.text("mission", (sender, args) -> suggestions(action))));
                    });
        }
        return admin;
    }

    /** The whole rest of the command. */
    private List<String> suggestions(Action action) {
        Stream<String> ids = this.rules.missions().stream().map(Mission::id);
        if (action != Action.PAUSE) return ids.toList();
        return ids.flatMap(id -> IntStream.rangeClosed(0, MAX_BREAK_MINUTES).mapToObj(minutes -> id + " " + minutes))
                .toList();
    }
}
