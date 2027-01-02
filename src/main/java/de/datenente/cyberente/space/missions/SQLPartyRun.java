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

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * The last {@link PartyRun} of a party, one row for each: whoever changes something locks it first. Not copied to another
 * group: the party may not be there.
 */
@Getter
@NoArgsConstructor
@Entity
@Table(name = "space_party_missions")
@IdClass(SQLPartyRun.Key.class)
@DataOf(value = DataKind.MISSIONS, copy = false)
public class SQLPartyRun implements Scoped {

    /** Both columns together. */
    public record Key(String scope, String partyUuid) implements Serializable {}

    /** {@link Scoped}: key of the server or group of {@code missions} (ADR-074). */
    @Id
    @Column(length = Scoped.LENGTH)
    private String scope;

    @Id
    @Column(nullable = false, length = 36)
    private String partyUuid;

    /** The id of the {@link PartyRun}. */
    @Column(nullable = false, length = 36)
    private String runUuid;

    @Column(nullable = false, length = 64)
    private String mission;

    @Column(nullable = false)
    private int stage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16)")
    private PartyMode mode;

    @Column(nullable = false)
    private int delivered;

    /** Whose daily mission it is. */
    @Column(length = 36)
    private @Nullable String dailyUuid;

    @Column(nullable = false)
    private boolean active;

    /** {@code null} for rows from before missions could fail, as well. */
    @Enumerated(EnumType.STRING)
    @Column(length = 32, columnDefinition = "varchar(32)")
    private @Nullable FailReason failed;

    /** {@code null} for rows from before the time limits. */
    @Column
    private @Nullable Long usedMillis;

    /** See {@link PartyRun.Origin}; {@code null} if nobody has shared it. */
    @Column(length = 128)
    private @Nullable String originSeed;

    @Column(length = 36)
    private @Nullable String ownerUuid;

    /** See {@link SQLMission#getBase}. {@code null} for rows from before. */
    @Column(length = 100)
    private @Nullable String base;

    @Column(nullable = false)
    private int version;

    SQLPartyRun(String scope, UUID party) {
        this.scope = scope;
        this.partyUuid = party.toString();
    }

    /** Takes the place of the one before. */
    void start(String newMission, int newStage, PartyMode newMode, @Nullable UUID daily, @Nullable String newBase) {
        this.runUuid = UUID.randomUUID().toString();
        this.mission = newMission;
        this.stage = newStage;
        this.mode = newMode;
        this.delivered = 0;
        this.dailyUuid = daily == null ? null : daily.toString();
        this.active = true;
        this.failed = null;
        this.usedMillis = 0L;
        this.originSeed = null;
        this.ownerUuid = null;
        this.base = newBase;
        this.version++;
    }

    /** Right after the start: it goes on where the player was alone. */
    void takeOver(Assignment own, long used) {
        this.originSeed = own.seed();
        this.ownerUuid = own.player().toString();
        this.usedMillis = Math.max(own.progress().usedMillis(), used);
        if (this.mode == PartyMode.TOGETHER) this.delivered = own.progress().delivered();
    }

    void loseOwner() {
        this.ownerUuid = null;
        this.version++;
    }

    void deliver(int total) {
        this.delivered = total;
        this.version++;
    }

    /** Something changed for one of the players. */
    void touch() {
        this.version++;
    }

    void loseDaily() {
        this.dailyUuid = null;
        this.version++;
    }

    /** The rest stays to be looked at until the next one starts. */
    void end() {
        this.active = false;
        this.version++;
    }

    void fail(FailReason reason) {
        this.failed = reason;
        end();
    }

    /** Never less than before: another server can count it as well. */
    void use(long millis) {
        if (this.usedMillis != null && this.usedMillis >= millis) return;
        this.usedMillis = millis;
        this.version++;
    }

    PartyRun run(List<SQLPartyWorker> workers) {
        return new PartyRun(
                UUID.fromString(this.partyUuid),
                this.runUuid,
                this.mission,
                this.stage,
                this.mode,
                this.delivered,
                this.dailyUuid == null ? null : UUID.fromString(this.dailyUuid),
                workers.stream().collect(Collectors.toMap(SQLPartyWorker::player, SQLPartyWorker::worker)),
                this.active,
                this.failed,
                this.usedMillis == null ? 0 : this.usedMillis,
                origin(),
                this.version);
    }

    private PartyRun.@Nullable Origin origin() {
        if (this.originSeed == null) return null;
        return new PartyRun.Origin(this.originSeed, this.ownerUuid == null ? null : UUID.fromString(this.ownerUuid));
    }
}
