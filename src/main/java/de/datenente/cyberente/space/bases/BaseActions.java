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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** What {@code /bases} does, also for commands from before that mean a single base. On the thread of the sender. */
public final class BaseActions {

    private final Messages messages;
    private final KnownBases bases;
    private final BaseGuide guide;
    private final BaseMenu menu;

    BaseActions(Messages messages, KnownBases bases, BaseGuide guide, BaseMenu menu) {
        this.messages = messages;
        this.bases = bases;
        this.guide = guide;
        this.menu = menu;
    }

    /** Players choose one, the console only reads them. */
    void list(CommandSender sender) {
        if (sender instanceof Player player) openList(player);
        else this.guide.tell(sender);
    }

    private void openList(Player player) {
        this.guide.open(player, null, this.menu::open);
    }

    /**
     * Everything about one base.
     *
     * @param typed its name
     * @param words behind it: none for the menu
     */
    public void run(CommandSender sender, String typed, List<String> words) {
        // Who is asked to a race in a town he has never seen can come along
        boolean isForGuests = !words.isEmpty() && !words.equals(List.of(BaseGuide.COMPASS));
        OfficialBase base = this.bases
                .find(sender, typed)
                .or(() -> isForGuests
                        ? this.bases
                                .findAny(typed)
                                .filter(hidden -> this.menu.extraOf(hidden).isPresent())
                        : Optional.empty())
                .orElse(null);
        if (base == null) {
            this.guide.tellUnknown(sender, typed);
        } else if (words.isEmpty()) {
            if (sender instanceof Player player) this.menu.open(player, base, null);
            else this.menu.tell(sender, base);
        } else if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
        } else if (words.equals(List.of(BaseGuide.COMPASS))) {
            this.guide.show(player, base.id());
        } else if (!this.menu
                .extraOf(base)
                .filter(extra -> extra.run(player, words))
                .isPresent()) {
            this.menu.open(player, base, null);
        }
    }

    /**
     * What can be typed behind {@code /bases}: first the names, then the words of the one that is there.
     *
     * @param typed so far, the last one may not be complete
     */
    List<String> suggestions(CommandSender sender, String[] typed) {
        if (typed.length < 2)
            return this.bases.known(sender).stream().map(KnownBases::word).toList();
        Optional<OfficialBase> base = this.bases.find(sender, typed[0]);
        if (base.isEmpty()) return List.of();
        List<String> more =
                this.menu.extraOf(base.get()).map(extra -> extra.words(sender)).orElse(List.of());
        return Stream.concat(Stream.of(BaseGuide.COMPASS), more.stream())
                .map(words -> typed[0] + " " + words)
                .toList();
    }
}
