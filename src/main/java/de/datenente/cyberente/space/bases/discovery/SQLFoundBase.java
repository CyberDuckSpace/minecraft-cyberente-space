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
package de.datenente.cyberente.space.bases.discovery;

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A base that a player has found, per server or group (ADR-074). */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = SQLFoundBase.TABLE)
@IdClass(SQLFoundBase.Key.class)
@DataOf(DataKind.SPACE)
public class SQLFoundBase implements Scoped {

    static final String TABLE = "space_found_bases";

    /** All columns but the time. */
    public record Key(String scope, String playerUuid, String baseId) implements Serializable {}

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Id
    @Column(length = Scoped.LENGTH)
    private String scope;

    @Id
    @Column(length = 36)
    private String playerUuid;

    /** {@link de.datenente.cyberente.space.bases.OfficialBase#id}. */
    @Id
    @Column(length = 64)
    private String baseId;

    @Column(nullable = false)
    private Instant foundAt;
}
