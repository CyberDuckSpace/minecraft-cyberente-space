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
package de.datenente.cyberente.space.payments;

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

/** Money a player gets, see {@link Payouts}. The row stays when it is paid. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = SQLPayout.TABLE,
        indexes = @Index(name = "ix_space_payouts_open", columnList = "scope, server, isPaid"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_payouts_key",
                        columnNames = {"scope", "payoutKey"}))
@DataOf(DataKind.BANK)
public class SQLPayout implements Scoped {

    static final String TABLE = "space_payouts";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code bank} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    /** Also the key of the booking, so a copy in another group is paid only once. */
    @Column(nullable = false, length = 150)
    private String payoutKey;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false)
    private long amount;

    /** For the log of the money. */
    @Column(nullable = false, length = 100)
    private String reason;

    /** The server that pays: with a bank each has money of its own. */
    @Column(nullable = false, length = 36)
    private String server;

    @Column(nullable = false)
    private boolean isPaid;
}
