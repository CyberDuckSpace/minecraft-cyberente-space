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
package de.datenente.cyberente.space.storage;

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
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/** A {@link Compartment} with its items. There is one for each that is bought, and for the first one once it was used. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "space_storage",
        indexes = @Index(name = "ix_space_storage_server", columnList = "scope, lockServer"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_storage_compartment",
                        columnNames = {"scope", "playerUuid", "base", "compartment"}))
@DataOf(DataKind.SPACE)
public class SQLCompartment implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 100)
    private String base;

    @Column(nullable = false)
    private int compartment;

    /** See {@link StoredItems}; {@code null} while nothing was ever in it. */
    @Column(columnDefinition = "longblob")
    private byte @Nullable [] contents;

    @Column(nullable = false)
    private int stacks;

    /** How large it is; null for all from before they could grow and for crates: {@link Compartment#SLOTS}. */
    @Column
    private @Nullable Integer slots;

    /** Grows with every change, see {@link StorageChange}; not the version field of Hibernate. */
    @Column(nullable = false)
    private long version;

    /**
     * The server on which the player has it open. Only that one may change it, also after a crash: it may have changes the
     * database does not know yet.
     */
    @Column(length = 36)
    private @Nullable String lockServer;

    /** Who has it open; null for the owner. In a box of the owner the party can look as well. */
    @Column(length = 36)
    private @Nullable String lockPlayer;

    /** Only on the first one: the key for the payment of the next compartment, while it is not finished. */
    @Column(length = 100)
    private @Nullable String purchaseKey;

    SQLCompartment(String scope, Compartment compartment) {
        this.scope = scope;
        this.playerUuid = compartment.player().toString();
        this.base = compartment.base();
        this.compartment = compartment.number();
    }

    /** Who has it open, or had it when the server crashed. */
    String holder() {
        return this.lockPlayer == null ? this.playerUuid : this.lockPlayer;
    }

    void lock(String server, UUID holder) {
        this.lockServer = server;
        this.lockPlayer = holder.toString().equals(this.playerUuid) ? null : holder.toString();
    }

    void unlock() {
        this.lockServer = null;
        this.lockPlayer = null;
    }

    int size() {
        return size(this.slots);
    }

    static int size(@Nullable Integer slots) {
        return slots == null ? Compartment.SLOTS : slots;
    }
}
