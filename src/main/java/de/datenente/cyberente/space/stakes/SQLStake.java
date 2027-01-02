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

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/** A {@link Stake}. The row stays after the game. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = SQLStake.TABLE, indexes = @Index(name = "ix_space_race_stakes_open", columnList = "scope, server, state"))
@IdClass(SQLStake.Key.class)
@DataOf(DataKind.BANK)
public class SQLStake implements Scoped {

    /** From the time when there were only races, as the column with the game. */
    static final String TABLE = "space_race_stakes";

    /** Both columns together. */
    public record Key(String scope, String id) implements Serializable {}

    /** {@link Scoped}: key of the server or group of {@code bank} (ADR-074). */
    @Id
    @Column(length = Scoped.LENGTH)
    private String scope;

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String race;

    /** Missing in rows from before there were rounds: a race. */
    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private @Nullable StakeKind kind;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false)
    private long amount;

    /** The server where the game is: with a bank each has money of its own. */
    @Column(nullable = false, length = 36)
    private String server;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private StakeState state;

    @Column(nullable = false)
    private Instant created;

    Stake stake() {
        return new Stake(
                UUID.fromString(this.id),
                new GameId(this.kind == null ? StakeKind.RACE : this.kind, UUID.fromString(this.race)),
                UUID.fromString(this.playerUuid),
                this.amount);
    }
}
