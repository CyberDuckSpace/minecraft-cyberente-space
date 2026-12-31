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

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The missions for other plugins, from {@code CyberEnteSpace#getMissions}. The built-in kinds are registered here as well.
 *
 * <p>Register on the global region or while the plugins are enabled; everything else works from any thread. A mission that
 * the party of a player has ends for the whole party.
 */
public final class Missions {

    private final MissionCatalog catalog;
    private final MissionRules rules;
    private final MissionPlaces places;
    private final MissionBoard board;
    private final MissionEvents events;
    private final MissionCounter counter;
    private final MissionControl control;
    private final MissionDesk desk;
    private final LeaderPlaces leaderPlaces;
    private final Consumer<Leader> onLeader;

    /** @param onLeader lets somebody new appear */
    Missions(
            MissionCatalog catalog,
            MissionRules rules,
            MissionPlaces places,
            MissionBoard board,
            MissionEvents events,
            MissionDesk desk,
            LeaderPlaces leaderPlaces,
            Consumer<Leader> onLeader) {
        this.catalog = catalog;
        this.rules = rules;
        this.places = places;
        this.board = board;
        this.events = events;
        this.counter = desk.counter();
        this.control = desk.control();
        this.desk = desk;
        this.leaderPlaces = leaderPlaces;
        this.onLeader = onLeader;
    }

    // region Registering
    /**
     * From now on {@code missions.json} and {@link #registerMission} can name it; missions of the file that wait for it are
     * there at once.
     *
     * @throws IllegalArgumentException if there is one with this type
     */
    public void registerKind(MissionKind kind) {
        this.catalog.register(kind);
    }

    /**
     * Somebody new who hands out missions.
     *
     * @throws IllegalArgumentException if there is one with this id or at this place
     */
    public void registerLeader(Leader leader) {
        this.catalog.register(leader);
        this.onLeader.accept(leader);
    }

    /**
     * A mission that is in no file. It has to be registered again after each start; the progress of the players stays.
     *
     * @param entry the same as in {@code missions.json}
     * @throws IllegalArgumentException tells what is wrong with it
     */
    public Mission registerMission(JsonObject entry) {
        return this.catalog.register(entry);
    }

    public void addListener(MissionListener listener) {
        this.events.add(listener);
    }
    // endregion

    // region Reading
    /** All in the order the leaders offer them. */
    public List<Mission> all() {
        return List.copyOf(this.rules.missions());
    }

    public Optional<Mission> find(String id) {
        return this.rules.byId(id);
    }

    /** What a player on this server has accepted; empty while missions are switched off. */
    public List<Assignment> accepted(UUID player) {
        return this.board.accepted(player);
    }

    /** The one of them that makes progress. */
    public Optional<Assignment> tracked(UUID player) {
        return this.board.tracked(player);
    }

    /** Everybody on this server for whom the same count makes progress, the player first. */
    public List<UUID> workers(Assignment assignment) {
        return this.board.workers(assignment.player(), assignment.stageId());
    }

    /** Targets around the stations, the same ones for everybody with the same seed. */
    public MissionPlaces places() {
        return this.places;
    }
    // endregion

    // region Leaders with a figure of their own
    /** Compasses lead there. A leader has one place in each world, until it is unloaded. */
    public void standAt(Leader leader, Location place) {
        this.leaderPlaces.put(leader, place);
    }

    /**
     * Opens the menu of a leader. On the player's thread.
     *
     * @param isNear asked again for every button, on the player's thread
     */
    public void visit(Player player, Leader leader, BooleanSupplier isNear) {
        this.desk.visit(player, new Talk(leader, isNear));
    }

    // endregion

    // region Changing
    /**
     * Counts one more for the stage, for a {@link FieldWork} or a listener. The answer is false if the player rests it, has
     * left or it is over.
     *
     * @param shown from {@link #tracked}
     */
    public CompletableFuture<Boolean> count(Player player, Assignment shown) {
        boolean isGoingOn = tracked(player.getUniqueId())
                .filter(now -> now.stageId().equals(shown.stageId()))
                .isPresent();
        if (!isGoingOn) return CompletableFuture.completedFuture(false);
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        this.counter.countSoon(player, shown, answer::complete);
        return answer;
    }

    /**
     * The same for what is there only once for each step: if two of a party do it at the same moment, one is too late. The
     * answer is also false while another step of the player is being saved.
     */
    public CompletableFuture<Boolean> countStep(Player player, Assignment shown) {
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        if (!this.counter.countStep(player, shown, answer::complete)) answer.complete(false);
        return answer;
    }

    /**
     * The same for what costs material: it is gone if the step counts and comes back if not, also after a crash. On the player's
     * thread.
     *
     * @param taken takes the material out of the inventory; not asked if the answer is false at once
     */
    public CompletableFuture<Boolean> handInStep(Player player, Assignment shown, Supplier<List<ItemStack>> taken) {
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        if (!this.counter.handInStep(player, shown, taken, answer::complete)) answer.complete(false);
        return answer;
    }

    /** The player accepts the next stage and tracks it, whatever level, unlocking and break say. */
    public CompletableFuture<MissionResult> give(UUID player, Mission mission) {
        return this.control.give(player, mission);
    }

    /** The accepted stage counts as finished, with its reward. */
    public CompletableFuture<MissionResult> finish(UUID player, Mission mission) {
        return this.control.finish(player, mission);
    }

    /** The accepted stage is over without a reward, and has a break. */
    public CompletableFuture<MissionResult> fail(UUID player, Mission mission, FailReason reason) {
        return this.control.fail(player, mission, reason);
    }

    /** Gives the accepted stage up, without a break. */
    public CompletableFuture<MissionResult> cancel(UUID player, Mission mission) {
        return this.control.cancel(player, mission);
    }
    // endregion
}
