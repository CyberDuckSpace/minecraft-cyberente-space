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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.jspecify.annotations.Nullable;

/**
 * The {@link MissionProgress} of a player in one mission. Only what has changed is written: the party can finish a stage while
 * the player chooses something.
 */
@Getter
@NoArgsConstructor
@Entity
@DynamicUpdate
@Table(
        name = "space_missions",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_missions_player_mission",
                        columnNames = {"scope", "playerUuid", "mission"}))
@DataOf(DataKind.MISSIONS)
public class SQLMission implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code missions} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 64)
    private String mission;

    @Column(nullable = false)
    private int completed;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private int delivered;

    @Column(nullable = false)
    private int rewardDue;

    /** See {@link MissionProgress#dailyStage}; {@code null} for rows from before the daily missions. */
    @Column
    private @Nullable Integer dailyStage;

    /** In milliseconds; {@code null} for rows from before the break. */
    @Column
    private @Nullable Long finishedAt;

    /** {@code null} for rows from before several missions could be accepted: then the first accepted one is tracked. */
    @Column
    private @Nullable Boolean tracked;

    /** See {@link MissionProgress#usedMillis}; {@code null} for rows from before the time limits. */
    @Column
    private @Nullable Long usedMillis;

    /** {@code null} for rows from before admins could unlock missions. */
    @Column
    private @Nullable Boolean unlocked;

    /** The base whose storage gets the reward, see {@link PartyReward#base}: where the player has accepted the mission, or handed
     * something in. {@code null} for rows from before and for what admins give. */
    @Column(length = 100)
    private @Nullable String base;

    SQLMission(String scope, String playerUuid, String mission) {
        this.scope = scope;
        this.playerUuid = playerUuid;
        this.mission = mission;
    }

    MissionProgress progress() {
        return new MissionProgress(
                this.completed,
                this.active,
                this.delivered,
                this.rewardDue,
                this.dailyStage == null ? 0 : this.dailyStage,
                this.finishedAt == null ? 0 : this.finishedAt,
                Boolean.TRUE.equals(this.tracked),
                this.usedMillis == null ? 0 : this.usedMillis,
                Boolean.TRUE.equals(this.unlocked));
    }

    void setBase(@Nullable String base) {
        this.base = base;
    }

    void store(MissionProgress progress) {
        this.completed = progress.completed();
        this.active = progress.active();
        this.delivered = progress.delivered();
        this.rewardDue = progress.rewardDue();
        this.dailyStage = progress.dailyStage();
        this.finishedAt = progress.finishedAt();
        this.tracked = progress.tracked();
        this.usedMillis = progress.usedMillis();
        this.unlocked = progress.unlocked();
    }
}
