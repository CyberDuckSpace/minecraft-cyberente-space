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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/**
 * Something that was put into the chest of a station or taken out: the history, and the answer for {@link ChestTrades}. Not
 * copied to another group: the history belongs to the chest it was written with.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "space_station_chest_log",
        indexes = {
            @Index(name = "ix_space_station_chest_log_base", columnList = "scope, base, id"),
            @Index(name = "ix_space_station_chest_log_player", columnList = "scope, playerUuid, server")
        },
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_station_chest_log_trade",
                        columnNames = {"scope", "tradeId"}))
@DataOf(value = DataKind.SPACE, copy = false)
public class SQLChestTrade implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    /** See {@link ChestOrder#id}. */
    @Column(nullable = false, length = 36)
    private String tradeId;

    @Column(nullable = false, length = 36)
    private String server;

    @Column(nullable = false, length = 100)
    private String base;

    @Column(nullable = false)
    private int pageNumber;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 32)
    private String playerName;

    /** Milliseconds since 1970. */
    @Column(nullable = false)
    private long tradeTime;

    /** Else it was put in. */
    @Column(nullable = false)
    private boolean isTaken;

    /** For example {@code minecraft:stone}. */
    @Column(nullable = false, length = 100)
    private String itemType;

    /** The own name as JSON; null if it has none or a very long one. */
    @Column(length = ChestDatabase.MAX_NAME)
    private @Nullable String itemName;

    @Column(nullable = false)
    private int amount;

    /** What the player gets, until his next trade on this server; null if that is nothing. */
    @Column(columnDefinition = "longblob")
    private byte @Nullable [] items;
}
