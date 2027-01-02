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
import java.util.UUID;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * A {@link PartyReward} the player has not received yet. The row goes when it is handed out. Not copied to another group:
 * without a key of its own it could be copied twice.
 */
@NoArgsConstructor
@Entity
@Table(
        name = "space_party_rewards",
        indexes = @Index(name = "ix_space_party_rewards_player", columnList = "scope, playerUuid"))
@DataOf(value = DataKind.MISSIONS, copy = false)
public class SQLPartyReward implements Scoped {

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
    private int stage;

    /** See {@link PartyShare}. */
    @Column(nullable = false)
    private int sharePart;

    @Column(nullable = false)
    private int shareParts;

    @Column(nullable = false)
    private int coins;

    @Column(nullable = false)
    private boolean counted;

    /** See {@link PartyReward#base}. {@code null} for rows from before. */
    @Column(length = 100)
    private @Nullable String base;

    SQLPartyReward(String scope, UUID player, PartyReward reward) {
        this.scope = scope;
        this.playerUuid = player.toString();
        this.mission = reward.mission();
        this.stage = reward.stage();
        this.sharePart = reward.share().part();
        this.shareParts = reward.share().parts();
        this.coins = reward.coins();
        this.counted = reward.counted();
        this.base = reward.base();
    }

    PartyReward reward() {
        return new PartyReward(
                this.mission,
                this.stage,
                new PartyShare(this.sharePart, this.shareParts),
                this.coins,
                this.counted,
                this.base);
    }
}
