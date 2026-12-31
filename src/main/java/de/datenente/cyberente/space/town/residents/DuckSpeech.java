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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** What the ducks say, only to the one they talk to. From any thread. */
public final class DuckSpeech {

    private final Messages messages;

    /** How often each has been asked: all sentences come before one comes again. */
    private final Map<Townsfolk, Integer> asked = new ConcurrentHashMap<>();

    public DuckSpeech(Messages messages) {
        this.messages = messages;
    }

    public Component name(Townsfolk who) {
        return this.messages.text(who.nameKey());
    }

    /** Over the head: those who do something for players stand out. */
    Component label(Townsfolk who) {
        return this.messages.text(
                who.hasPost() ? "town.resident.label.post" : "town.resident.label.citizen", name(who));
    }

    /** One of the sentences, another one each time. */
    void chat(Player player, Townsfolk who) {
        List<Component> lines = this.messages.lines(who.linesKey());
        int turn = this.asked.merge(who, 1, Integer::sum);
        say(player, who, lines.get(turn % lines.size()));
    }

    public void say(Player player, Townsfolk who, Component sentence) {
        this.messages.send(player, "town.resident.says", name(who), sentence);
    }
}
