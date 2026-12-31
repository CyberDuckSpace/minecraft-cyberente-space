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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/** Items that wait for a player in a base, until one of the compartments there is opened and has room. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = SQLDelivery.TABLE,
        indexes = @Index(name = "ix_space_storage_deliveries_player", columnList = "scope, playerUuid, base"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_storage_deliveries_key",
                        columnNames = {"scope", "deliveryKey"}))
@DataOf(DataKind.SPACE)
public class SQLDelivery implements Scoped {

    static final String TABLE = "space_storage_deliveries";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    @Column(nullable = false, length = StorageService.MAX_KEY)
    private String deliveryKey;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 100)
    private String base;

    /** What is left of it; {@code null} once everything has arrived. The row stays, so the key is never used twice. */
    @Column(columnDefinition = "longblob")
    private byte @Nullable [] items;
}
