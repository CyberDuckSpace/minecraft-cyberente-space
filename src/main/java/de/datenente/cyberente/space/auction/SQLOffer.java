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
package de.datenente.cyberente.space.auction;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/**
 * An offer of the auction house. The row stays when it is over, so nothing is ever put up twice. Not copied to another
 * group: an open offer holds items and a reserved one money on its way.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "space_auction",
        indexes = {
            @Index(name = "ix_space_auction_state", columnList = "scope, state, expires"),
            @Index(name = "ix_space_auction_seller", columnList = "scope, seller, state")
        })
@IdClass(SQLOffer.Key.class)
@DataOf(value = DataKind.BANK, copy = false)
public class SQLOffer implements Scoped {

    static final int NAME_LENGTH = 32;
    static final int SEARCH_LENGTH = 250;
    private static final int KIND_LENGTH = 100;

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
    private String seller;

    @Column(nullable = false, length = NAME_LENGTH)
    private String sellerName;

    /** The station where the items go if nobody buys them. */
    @Column(nullable = false, length = 100)
    private String base;

    /** All stacks of it; {@code null} once they are in a storage. */
    @Column(columnDefinition = "longblob")
    private byte @Nullable [] item;

    /** The type of the first item, e.g. {@code minecraft:diamond}. */
    @Column(nullable = false, length = KIND_LENGTH)
    private String kind;

    /** All types, each {@link Goods#edged}; {@code null} if there is only {@code kind}. */
    @Column(length = Goods.MAX_STACKS * (KIND_LENGTH + 1) + 1)
    private @Nullable String kinds;

    /** The names of the first item in small letters. */
    @Column(nullable = false, length = SEARCH_LENGTH)
    private String search;

    /** The names of all items, one line for each; {@code null} if there is only {@code search}. */
    @Column(length = Goods.MAX_STACKS * (SEARCH_LENGTH + 1))
    private @Nullable String names;

    /** Of all items together. */
    @Column(nullable = false)
    private int amount;

    /** Counts the changes of the seller; {@code null} if there was none. */
    private @Nullable Integer version;

    @Column(nullable = false)
    private long price;

    /** What the seller does not get of it. */
    @Column(nullable = false)
    private long fee;

    @Column(nullable = false)
    private Instant created;

    @Column(nullable = false)
    private Instant expires;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16)")
    private OfferState state;

    /** The server it comes from: it pays the seller. */
    @Column(nullable = false, length = 36)
    private String server;

    // region Purchase
    @Column(length = 36)
    private @Nullable String buyer;

    @Column(length = NAME_LENGTH)
    private @Nullable String buyerName;

    /** The station where the items go. */
    @Column(length = 100)
    private @Nullable String buyerBase;

    /** Identifies this try of this buyer. */
    @Column(length = 36)
    private @Nullable String purchase;

    /** The server on which the buyer pays; only that one goes on with it. */
    @Column(length = 36)
    private @Nullable String buyerServer;
    // endregion

    boolean isForSale(Instant now) {
        return this.state.isForSale() && this.expires.isAfter(now);
    }

    /** From 0. */
    int versionNumber() {
        return this.version == null ? 0 : this.version;
    }
}
