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

import java.util.List;

/**
 * The share of one player in a reward. All shares together are exactly the whole: what is left over goes to the first ones.
 *
 * @param part from 0
 * @param parts how many share it, at least one
 */
record PartyShare(int part, int parts) {

    static final PartyShare WHOLE = new PartyShare(0, 1);

    PartyShare {
        if (part < 0 || part >= parts) throw new IllegalArgumentException("part " + part + " of " + parts);
    }

    int of(int amount) {
        return amount / this.parts + (this.part < amount % this.parts ? 1 : 0);
    }

    /** The stage with what this player gets for it. */
    MissionStage of(MissionStage stage) {
        List<MissionStage.Reward> items = stage.rewards().stream()
                .map(kind -> new MissionStage.Reward(kind.item(), of(kind.amount())))
                .filter(kind -> kind.amount() > 0)
                .toList();
        return new MissionStage(
                stage.number(),
                stage.goal(),
                of(stage.coins()),
                of(stage.experience()),
                items,
                stage.distance(),
                of(stage.coinItem()));
    }
}
