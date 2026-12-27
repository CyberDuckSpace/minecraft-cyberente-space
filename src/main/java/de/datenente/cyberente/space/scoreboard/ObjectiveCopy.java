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
package de.datenente.cyberente.space.scoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.jspecify.annotations.Nullable;

/**
 * What the main scoreboard shows in the player list and below the names at one moment, such as deaths and health. A
 * player with a sidebar sees only his own scoreboard, so it is copied like the teams in {@link TeamCopy}.
 */
record ObjectiveCopy(Map<DisplaySlot, State> objectives) {

    static final ObjectiveCopy NONE = new ObjectiveCopy(Map.of());

    private static final List<DisplaySlot> SLOTS = List.of(DisplaySlot.PLAYER_LIST, DisplaySlot.BELOW_NAME);
    /** One copy for each slot: the same objective can be shown in both. */
    private static final String PREFIX = "cyberente_copy_";

    record State(Look look, Map<String, Integer> scores) {}

    record Look(
            Component displayName,
            RenderType renderType,
            @Nullable NumberFormat numberFormat) {}

    /** @param players names of the players online, nobody sees the scores of others */
    static ObjectiveCopy of(Scoreboard board, Collection<String> players) {
        Map<DisplaySlot, State> objectives = new EnumMap<>(DisplaySlot.class);
        for (DisplaySlot slot : SLOTS) {
            Objective objective = board.getObjective(slot);
            if (objective == null) continue;
            Look look = new Look(objective.displayName(), objective.getRenderType(), objective.numberFormat());
            objectives.put(slot, new State(look, scores(objective, players)));
        }
        return new ObjectiveCopy(objectives);
    }

    private static Map<String, Integer> scores(Objective objective, Collection<String> players) {
        Map<String, Integer> scores = new HashMap<>();
        for (String player : players) {
            Score score = objective.getScore(player);
            if (score.isScoreSet()) scores.put(player, score.getScore());
        }
        return scores;
    }

    /**
     * Brings another scoreboard up to date.
     *
     * @param before what was copied there last
     */
    void applyTo(Scoreboard board, ObjectiveCopy before) {
        for (DisplaySlot slot : SLOTS) {
            State now = this.objectives.get(slot);
            State old = before.objectives.get(slot);
            if (now == null) {
                Objective copy = old == null ? null : board.getObjective(nameOf(slot));
                if (copy != null) copy.unregister();
            } else if (!now.equals(old)) {
                apply(board, slot, now, old);
            }
        }
    }

    private static void apply(Scoreboard board, DisplaySlot slot, State now, @Nullable State old) {
        Objective copy = board.getObjective(nameOf(slot));
        Look look = now.look();
        if (copy == null) {
            // A dummy: the criterion itself, such as health, could be read-only
            copy = board.registerNewObjective(nameOf(slot), Criteria.DUMMY, look.displayName(), look.renderType());
            copy.numberFormat(look.numberFormat());
            copy.setDisplaySlot(slot);
        } else if (old == null || !look.equals(old.look())) {
            copy.displayName(look.displayName());
            copy.setRenderType(look.renderType());
            copy.numberFormat(look.numberFormat());
        }
        Map<String, Integer> known = old == null ? Map.of() : old.scores();
        for (String player : known.keySet()) {
            if (!now.scores().containsKey(player)) copy.getScore(player).resetScore();
        }
        for (Map.Entry<String, Integer> score : now.scores().entrySet()) {
            if (!score.getValue().equals(known.get(score.getKey()))) {
                copy.getScore(score.getKey()).setScore(score.getValue());
            }
        }
    }

    static String nameOf(DisplaySlot slot) {
        return PREFIX + slot.getId();
    }
}
