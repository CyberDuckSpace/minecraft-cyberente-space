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

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** What a player was paying for more room in the chest of a station, before it was free. See {@link ChestRefunds}. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "space_station_chest_payments",
        indexes = @Index(name = "ix_space_station_chest_payments_open", columnList = "server, state"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_station_chest_payments_key",
                        columnNames = {"payKey"}))
public class SQLChestPayment {

    enum State {
        /** Nobody knows yet whether the money was taken. */
        OPEN,
        PAID,
        /** The station did not get it: the player had too little, or has it back. */
        REFUSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Also the key of the booking. */
    @Column(nullable = false, length = 150)
    private String payKey;

    @Column(nullable = false, length = 100)
    private String base;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false)
    private long amount;

    /** Where it was paid: that one gives it back. */
    @Column(nullable = false, length = 36)
    private String server;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private State state;
}
