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
package de.datenente.cyberente.space.freight;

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
import jakarta.persistence.UniqueConstraint;
import java.io.Serializable;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/** A pickup order. The wage of one that is not over belongs to nobody: it is only the number here. The row stays. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = SQLOrder.TABLE,
        indexes = {
            @Index(name = "ix_space_orders_state", columnList = "scope, server, state"),
            @Index(name = "ix_space_orders_unheard", columnList = "scope, unheardBy")
        },
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_space_orders_crate",
                    columnNames = {"scope", "activeCrate"}),
            @UniqueConstraint(
                    name = "uk_space_orders_carrier",
                    columnNames = {"scope", "activeCarrier"})
        })
@IdClass(SQLOrder.Key.class)
@DataOf(DataKind.SPACE)
public class SQLOrder implements Scoped {

    static final String TABLE = "space_orders";

    /** Both columns together. */
    public record Key(String scope, String id) implements Serializable {}

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Id
    @Column(length = Scoped.LENGTH)
    private String scope;

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String crate;

    /** The same as the crate until the order is over: a crate has one at a time. */
    @Column(length = 36)
    private @Nullable String activeCrate;

    @Column(nullable = false, length = 36)
    private String owner;

    @Column(nullable = false, length = 32)
    private String ownerName;

    /** The one with the crate. It also takes and pays the wage. */
    @Column(nullable = false, length = 36)
    private String server;

    /** The station where the goods go. */
    @Column(nullable = false, length = 100)
    private String base;

    @Column(nullable = false)
    private long wage;

    @Column(nullable = false)
    private int stacks;

    /** After this time the goods arrive by themselves; null in orders from before customers chose it. */
    @Column
    private @Nullable Integer hours;

    /** What the customer gets back then, as they were told; null in orders from before. */
    @Column
    private @Nullable Long refund;

    /** When the goods arrive by themselves. It counts from the payment; null before, and in open orders from before that. */
    @Column
    private @Nullable Instant deadline;

    /** The customer as long as they have not heard that the goods have arrived by themselves. */
    @Column(length = 36)
    private @Nullable String unheardBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16)")
    private OrderState state;

    @Column(nullable = false)
    private Instant created;

    // region Trip
    @Column(length = 36)
    private @Nullable String carrier;

    @Column(length = 32)
    private @Nullable String carrierName;

    /** The same as the carrier while on the way: everybody has one order at a time. */
    @Column(length = 36)
    private @Nullable String activeCarrier;

    /** The freighter with the goods; {@code null} before they are loaded. */
    @Column(length = 36)
    private @Nullable String ship;
    // endregion
}
