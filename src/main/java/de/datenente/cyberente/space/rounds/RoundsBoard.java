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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.space.lobby.StationBoard;
import de.datenente.cyberente.space.rooms.Room;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

/** The rounds that wait for players, each with its goal, the stake and what is in the pot with those who wait. */
final class RoundsBoard implements StationBoard.Content {

    private static final int MAX_ROUNDS = 4;

    private final RoundServices services;
    private final Rounds rounds;

    RoundsBoard(RoundServices services, Rounds rounds) {
        this.services = services;
        this.rounds = rounds;
    }

    @Override
    public Component text() {
        List<Room<RoundSettings>> open = this.rounds.open();
        List<Component> lines = new ArrayList<>();
        lines.add(line("rounds.board.title"));
        if (open.isEmpty()) lines.add(line("rounds.board.empty"));
        open.stream().limit(MAX_ROUNDS).forEach(room -> add(room, lines));
        if (open.size() > MAX_ROUNDS) lines.add(line("rounds.board.more", open.size() - MAX_ROUNDS));
        lines.add(line("rounds.board.click"));
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    private void add(Room<RoundSettings> room, List<Component> lines) {
        RoundSettings settings = room.settings();
        int players = room.members().size();
        lines.add(line(
                "rounds.board.room",
                settings.mode().name(),
                line(settings.goal().about().nameKey()),
                players,
                settings.places()));
        Optional<Component> money = this.services
                .money()
                .get()
                .filter(service -> settings.stake() > 0)
                .map(service -> line(
                        "rounds.board.stake",
                        service.text(settings.stake()),
                        service.text(settings.stake() * players)));
        lines.add(money.orElseGet(() -> line("rounds.board.no-stake")));
    }

    private Component line(String key, Object... values) {
        return this.services.messages().text(key, values);
    }
}
