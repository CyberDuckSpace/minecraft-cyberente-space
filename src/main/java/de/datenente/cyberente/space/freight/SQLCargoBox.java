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

/**
 * A cargo box, always in exactly one {@link BoxState}. While it is not gone it has a {@link SQLCrate} with the same id. What
 * is in it is a compartment of the storage. The row stays for good.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "space_cargo_boxes",
        indexes = {
            @Index(name = "ix_space_cargo_boxes_owner", columnList = "scope, owner"),
            @Index(name = "ix_space_cargo_boxes_server", columnList = "scope, server, state"),
            @Index(name = "ix_space_cargo_boxes_ship", columnList = "scope, ship")
        },
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_cargo_boxes_berth",
                        columnNames = {"scope", "berth"}))
@IdClass(SQLCargoBox.Key.class)
@DataOf(DataKind.SPACE)
public class SQLCargoBox implements Scoped {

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
    private String owner;

    @Column(nullable = false, length = 32)
    private String ownerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16)")
    private BoxSize size;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16)")
    private BoxState state;

    /** Where it stands, or stood when it was loaded. */
    @Column(nullable = false, length = 36)
    private String server;

    /** See {@link BoxPlace}. */
    @Column(nullable = false, length = 250)
    private String place;

    /** Where it stood before a carrier took it: there it is again if the order fails. */
    @Column(length = 250)
    private @Nullable String home;

    // region Aboard
    @Column(length = 36)
    private @Nullable String ship;

    /** The ship and a number: two boxes never have the same place, so never more are in a ship than fit. */
    @Column(length = 64)
    private @Nullable String berth;

    /** The station where its owner wants the content. */
    @Column(length = 100)
    private @Nullable String target;
    // endregion

    /** The trade that has made it an item, see {@code BoxTrades}. */
    @Column(length = 36)
    private @Nullable String packedBy;

    /** When it last was loaded, unloaded or moved. */
    @Column(nullable = false)
    private Instant moved;

    /** Grows with every change: a server that hears two answers in the wrong order knows the newer one. */
    @Column(nullable = false)
    private long version;

    BoxPlace where() {
        return BoxPlace.parse(this.place);
    }
}
