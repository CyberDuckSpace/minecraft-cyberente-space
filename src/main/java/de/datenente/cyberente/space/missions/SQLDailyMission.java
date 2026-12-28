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

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.NoArgsConstructor;

/** The {@link DailyMission} of a player at one leader. The next day overwrites it. */
@NoArgsConstructor
@Entity
@Table(
        name = "space_daily_missions",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_daily_missions_player_leader",
                        columnNames = {"playerUuid", "leader"}))
public class SQLDailyMission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 32)
    private String leader;

    /** As text, so no time zone of a driver changes it. */
    @Column(nullable = false, length = 10)
    private String missionDay;

    @Column(nullable = false, length = 64)
    private String mission;

    @Column(nullable = false)
    private boolean taken;

    SQLDailyMission(String playerUuid, String leader) {
        this.playerUuid = playerUuid;
        this.leader = leader;
    }

    DailyMission daily() {
        return new DailyMission(LocalDate.parse(this.missionDay), this.mission, this.taken);
    }

    void store(DailyMission daily) {
        this.missionDay = daily.day().toString();
        this.mission = daily.mission();
        this.taken = daily.taken();
    }
}
