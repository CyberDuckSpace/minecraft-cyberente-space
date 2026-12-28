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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Parties;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyListener;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** What joining, leaving and the end of a party mean for the missions. */
public final class PartyWatch implements PartyListener, Listener {

    /** Until the parties are known, and for changes of other servers with the same database. */
    private static final Duration PERIOD = Duration.ofSeconds(5);

    private final Logger logger;
    private final Messages messages;
    private final MissionDatabase database;
    private final MissionBoard board;
    private final PartyRuns runs;
    private final PartyNews news;

    /** Who was told that joining ends this stage, see {@link Assignment#stageId}. */
    private final Map<UUID, Assignment> warned = new ConcurrentHashMap<>();

    private final AtomicBoolean reading = new AtomicBoolean();

    public PartyWatch(
            Logger logger,
            Messages messages,
            MissionDatabase database,
            MissionBoard board,
            PartyRuns runs,
            PartyNews news) {
        this.logger = logger;
        this.messages = messages;
        this.database = database;
        this.board = board;
        this.runs = runs;
        this.news = news;
    }

    public void start(Parties parties, TaskScheduler scheduler) {
        parties.addListener(this);
        parties.addJoinWarning(this::warning);
        scheduler.runAsyncTimer(task -> read(parties), Duration.ofSeconds(1), PERIOD);
    }

    /** One question at a time: a slow database must not pile them up. */
    private void read(Parties parties) {
        if (!this.board.isEnabled() || !parties.isReady() || !this.reading.compareAndSet(false, true)) return;
        this.runs.refresh(parties).whenComplete((done, error) -> {
            this.reading.set(false);
            if (error != null) this.logger.fine("The missions of the parties are read again later: " + error);
        });
    }

    // region Joining
    /** On the player's thread. */
    private Optional<Component> warning(Player player) {
        UUID uuid = player.getUniqueId();
        Assignment own = this.board
                .tracked(uuid)
                .filter(assignment -> !assignment.isParty())
                .orElse(null);
        if (own == null) {
            this.warned.remove(uuid);
            return Optional.empty();
        }
        this.warned.put(uuid, own);
        return Optional.of(
                this.messages.text("mission.party.join-warning", own.mission().name()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.warned.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void joined(Party party, PartyMember member) {
        UUID player = member.id();
        Assignment own = this.warned.remove(player);
        // Who opens a party has not joined anybody
        if (party.isLeader(player)) return;
        if (own != null && this.board.isEnabled()) {
            log(this.database.cancel(player, own).thenAccept(change -> {
                this.board.learn(player, change.progress());
                if (change.isDone()) this.news.ended(player, own.mission());
            }));
        }
        this.runs.changed(player);
        this.news.joined(player);
    }
    // endregion

    // region Leaving
    @Override
    public void left(Party party, PartyMember member) {
        this.runs.changed(member.id());
        PartyRun run = this.runs.runOf(party).orElse(null);
        if (run == null) return;
        this.news.lost(member.id(), run);
        log(this.runs.settle(party));
    }

    @Override
    public void dissolved(Party party) {
        PartyRun run = this.runs.runOf(party).orElse(null);
        log(this.runs.dissolve(party.id()));
        party.members().forEach(member -> {
            this.runs.changed(member.id());
            if (run != null) this.news.lost(member.id(), run);
        });
    }
    // endregion

    /** What did not work is made up for with the next look at the database. */
    private void log(CompletableFuture<?> work) {
        work.exceptionally(error -> {
            this.logger.warning("The mission of a party could not be saved: " + error.getMessage());
            return null;
        });
    }
}
