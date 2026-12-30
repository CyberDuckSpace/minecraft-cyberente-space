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
import java.util.UUID;
import lombok.NoArgsConstructor;

/** How far one player is in a {@link PartyRun} everybody does for themselves. Not copied, like the run. */
@NoArgsConstructor
@Entity
@Table(
        name = "space_party_workers",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_party_workers_run_player",
                        columnNames = {"scope", "runUuid", "playerUuid"}))
@DataOf(value = DataKind.MISSIONS, copy = false)
public class SQLPartyWorker implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code missions} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    @Column(nullable = false, length = 36)
    private String runUuid;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false)
    private int delivered;

    /** Stays after leaving the party: nobody gets the reward again by coming back. */
    @Column(nullable = false)
    private boolean done;

    SQLPartyWorker(String scope, String run, UUID player) {
        this.scope = scope;
        this.runUuid = run;
        this.playerUuid = player.toString();
    }

    UUID player() {
        return UUID.fromString(this.playerUuid);
    }

    PartyRun.Worker worker() {
        return new PartyRun.Worker(this.delivered, this.done);
    }

    void store(PartyRun.Worker worker) {
        this.delivered = worker.delivered();
        this.done = worker.done();
    }
}
