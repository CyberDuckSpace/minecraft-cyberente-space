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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.NpcLook;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.entity.Player;

/** An NPC that opens the auction house; admins place it with {@code /npc create auction}. */
final class Auctioneer implements NpcKind {

    /** Never change it: placed NPCs would lose what they do. */
    private static final String KIND = "auction";

    private static final Color CLOTHES = Color.fromRGB(0xC9_8A_2B);

    private final Messages messages;
    private final Consumer<Player> onClick;

    /** @param onClick opens the auction house, or says that it is closed */
    Auctioneer(Messages messages, Consumer<Player> onClick) {
        this.messages = messages;
        this.onClick = onClick;
    }

    @Override
    public String id() {
        return KIND;
    }

    @Override
    public NpcLook look(String target) {
        return new NpcLook(
                this.messages.text("auction.npc.name"), this.messages.text("auction.npc.description"), CLOTHES);
    }

    @Override
    public Optional<Component> greeting(Player player, String target) {
        return Optional.of(this.messages.text("auction.npc.greeting", player.getName()));
    }

    @Override
    public void click(Player player, String target) {
        this.onClick.accept(player);
    }
}
