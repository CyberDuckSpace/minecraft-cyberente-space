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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Optional;
import java.util.UUID;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * What a player has earned with missions and how much of it is paid out as money. The points only grow. The money is in
 * another database, so a payment is written down here with its key before it is made: repeating it is safe.
 */
@NoArgsConstructor
@Entity
@Table(name = "space_points")
@IdClass(SQLPoints.Key.class)
@DataOf(DataKind.MISSIONS)
public class SQLPoints implements Scoped {

    /** Money to pay out; the same key never pays twice. */
    record Payment(String key, long amount) {}

    /** Both columns together. */
    public record Key(String scope, String playerUuid) implements Serializable {}

    /** {@link Scoped}: key of the server or group of {@code missions} (ADR-074). */
    @Id
    @Column(length = Scoped.LENGTH)
    private String scope;

    @Id
    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false)
    private long points;

    /** Points that are paid out; {@code null} for players from the time before the money. */
    @Column
    private @Nullable Long paidPoints;

    /** The payment that is on its way: its key and the points that are paid out afterwards. */
    @Column(length = 64)
    private @Nullable String paymentKey;

    @Column
    private @Nullable Long paymentPoints;

    SQLPoints(String scope, String playerUuid) {
        this.scope = scope;
        this.playerUuid = playerUuid;
    }

    void add(int amount) {
        this.points += amount;
    }

    /** The payment on its way, or a new one for everything that is not paid yet. */
    Optional<Payment> duePayment() {
        if (this.paymentKey == null || this.paymentPoints == null) {
            if (this.points <= paid()) return Optional.empty();
            this.paymentKey = "space:missions:" + UUID.randomUUID();
            this.paymentPoints = this.points;
        }
        return Optional.of(new Payment(this.paymentKey, this.paymentPoints - paid()));
    }

    /** Ends the payment with this key; any other key changes nothing. */
    void finishPayment(String key) {
        if (!key.equals(this.paymentKey)) return;
        this.paidPoints = this.paymentPoints;
        this.paymentKey = null;
        this.paymentPoints = null;
    }

    private long paid() {
        return this.paidPoints == null ? 0 : this.paidPoints;
    }
}
