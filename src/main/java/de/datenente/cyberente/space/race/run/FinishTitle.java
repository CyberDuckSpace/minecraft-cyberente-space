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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.messages.Messages;
import java.time.Duration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

/** Large on the screen: how a race went. */
public final class FinishTitle {

    private static final Title.Times TIMES =
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofMillis(600));

    private FinishTitle() {}

    /**
     * On the player's thread.
     *
     * @param place from 1; 0 if nobody else was there
     */
    public static void show(Player player, Messages messages, int place, long millis) {
        Component head = switch (place) {
            case 0 -> messages.text("race.title.finished");
            case 1 -> messages.text("race.title.won");
            default -> messages.text("race.title.place", place);
        };
        player.showTitle(Title.title(head, messages.text("race.title.time", RaceClock.show(millis)), TIMES));
    }
}
