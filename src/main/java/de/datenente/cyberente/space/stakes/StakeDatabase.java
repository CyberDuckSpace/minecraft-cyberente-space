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
package de.datenente.cyberente.space.stakes;

import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.utils.hibernate.HibernateConnection;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** The {@link StakeBook} in the database of the storage, where the {@link Payouts} are as well. */
public final class StakeDatabase implements HibernateDatabase, StakeBook {

    /** Tables it needs there. */
    public static final List<Class<?>> ENTITIES = List.of(SQLStake.class);

    private final PluginDatabase database;
    private final Payouts payouts;
    private final String server;

    /** Key of the bank of this server or group (ADR-074). */
    private final String scope;

    private final Clock clock;

    /** @param payouts in the same database; its server and key are those of the stakes */
    public StakeDatabase(PluginDatabase database, Payouts payouts, Clock clock) {
        this.database = database;
        this.payouts = payouts;
        this.server = payouts.server();
        this.scope = payouts.scope();
        this.clock = clock;
    }

    @Override
    public HibernateConnection getHibernateConnection() {
        return this.database.getHibernateConnection();
    }

    @Override
    public Executor getExecutor() {
        return this.database.getExecutor();
    }

    /** Whether the database was there at the last look. */
    public boolean isAvailable() {
        return getHibernateConnection().isConnected();
    }

    // region Pay
    @Override
    public CompletableFuture<Boolean> reserve(Stake stake) {
        return supplyAsync("note a stake of " + stake.player(), session -> {
            SQLStake row = new SQLStake();
            row.setScope(this.scope);
            row.setId(stake.id().toString());
            row.setRace(stake.game().id().toString());
            row.setKind(stake.game().kind());
            row.setPlayerUuid(stake.player().toString());
            row.setAmount(stake.amount());
            row.setServer(this.server);
            row.setState(StakeState.PAYING);
            row.setCreated(this.clock.instant());
            session.persist(row);
            return true;
        });
    }

    @Override
    public CompletableFuture<Boolean> isPaying(Stake stake) {
        return supplyAsync(
                "look for a stake",
                session -> lock(session, stake.id(), StakeState.PAYING).isPresent());
    }

    @Override
    public CompletableFuture<Void> paid(Stake stake) {
        return change(stake, StakeState.PAID);
    }

    @Override
    public CompletableFuture<Void> refused(Stake stake) {
        return change(stake, StakeState.REFUSED);
    }

    private CompletableFuture<Void> change(Stake stake, StakeState next) {
        return supplyAsync("note that a stake is " + next, session -> {
            lock(session, stake.id(), StakeState.PAYING).ifPresent(row -> row.setState(next));
            return null;
        });
    }

    private Optional<SQLStake> lock(Session session, UUID stake, StakeState expected) {
        return Optional.ofNullable(find(session, stake)).filter(row -> row.getState() == expected);
    }

    /** Locked until the end of the transaction. */
    private @Nullable SQLStake find(Session session, UUID stake) {
        return session.find(
                SQLStake.class, new SQLStake.Key(this.scope, stake.toString()), LockModeType.PESSIMISTIC_WRITE);
    }
    // endregion

    // region End
    @Override
    public CompletableFuture<Void> giveBack(Stake stake) {
        return supplyAsync("give a stake back to " + stake.player(), session -> {
            lock(session, stake.id(), StakeState.PAID).ifPresent(row -> {
                row.setState(StakeState.RETURNED);
                this.payouts.add(
                        session,
                        stake.player(),
                        stake.amount(),
                        stake.game().kind().back(),
                        stake.backKey());
            });
            return null;
        });
    }

    @Override
    public CompletableFuture<Map<UUID, Long>> settle(Settlement settlement) {
        return supplyAsync("pay out the game " + settlement.game().id(), session -> {
            long pot = 0;
            // Always in the same order: two tries at once must not wait for each other
            for (UUID stake : settlement.stakes().stream().sorted().toList()) {
                SQLStake row = find(session, stake);
                boolean isInPot =
                        row != null && (row.getState() == StakeState.PAID || row.getState() == StakeState.SPENT);
                if (!isInPot) continue;
                row.setState(StakeState.SPENT);
                pot += row.getAmount();
            }
            Map<UUID, Long> gains = settlement.gains(pot);
            gains.forEach((player, gain) -> this.payouts.add(
                    session, player, gain, settlement.game().kind().won(), settlement.key(player)));
            return gains;
        });
    }

    @Override
    public CompletableFuture<List<Open>> open() {
        return supplyAsync(
                "look for open stakes",
                session -> session
                        .createSelectionQuery(
                                "FROM SQLStake row WHERE row.scope = :scope AND row.server = :server"
                                        + " AND row.state IN (:states)",
                                SQLStake.class)
                        .setParameter("scope", this.scope)
                        .setParameter("server", this.server)
                        .setParameterList("states", List.of(StakeState.PAYING, StakeState.PAID))
                        .list()
                        .stream()
                        .map(row -> new Open(row.stake(), row.getState() == StakeState.PAYING))
                        .toList());
    }
    // endregion
}
