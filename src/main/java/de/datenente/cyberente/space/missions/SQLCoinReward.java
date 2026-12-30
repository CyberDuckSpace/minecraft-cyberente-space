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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.NoArgsConstructor;

/**
 * An item with money a player still gets. It is written together with the finished stage, and goes when the money has
 * arrived.
 */
@NoArgsConstructor
@Entity
@Table(
        name = "space_coin_rewards",
        indexes = @Index(name = "ix_space_coin_rewards_player", columnList = "scope, playerUuid"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_coin_rewards_key",
                        columnNames = {"scope", "rewardKey"}))
@DataOf(DataKind.MISSIONS)
public class SQLCoinReward implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code missions} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    @Column(nullable = false, length = 36)
    private String playerUuid;

    @Column(nullable = false, length = 64)
    private String mission;

    @Column(nullable = false)
    private int amount;

    /** Also the key of the booking, so a copy in another group never pays twice. */
    @Column(nullable = false, length = 64)
    private String rewardKey;

    /** Whether the player has fetched the other rewards of the stage. */
    @Column(nullable = false)
    private boolean fetched;

    SQLCoinReward(String scope, UUID player, String mission, int amount) {
        this.scope = scope;
        this.playerUuid = player.toString();
        this.mission = mission;
        this.amount = amount;
        this.rewardKey = "space:mission-item:" + UUID.randomUUID();
    }

    void fetch() {
        this.fetched = true;
    }

    CoinReward reward() {
        return new CoinReward(this.rewardKey, this.amount);
    }
}
