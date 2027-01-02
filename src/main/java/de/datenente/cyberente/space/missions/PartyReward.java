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

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What a finished mission of the party brings one of its players, or a mission of their own.
 *
 * @param coins already on their account of points
 * @param counted whether it counted for the levels: it does not for those who had not unlocked the mission
 * @param base whose storage gets the items; {@code null} or a base without one if the player gets them in their hands from a
 *     leader. In a {@link RewardGrant} they are in the storage already
 */
record PartyReward(
        String mission,
        int stage,
        PartyShare share,
        int coins,
        boolean counted,
        @Nullable String base) {

    PartyReward inHands() {
        return new PartyReward(this.mission, this.stage, this.share, this.coins, this.counted, null);
    }

    /** The stage with what this player gets for it; empty if the mission is not in the file at the moment. */
    Optional<MissionStage> stage(MissionRules rules) {
        return rules.byId(this.mission).map(found -> this.share.of(found.stageAfter(this.stage - 1)));
    }
}
