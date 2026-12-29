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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.freight.CargoBox;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.entity.Player;

/** Who may do what with a cargo box: its owner and their party, and while it is sealed only the carrier of its order. */
final class BoxAccess {

    private final Function<UUID, Optional<Party>> partyOf;

    /** @param partyOf the party of a player */
    BoxAccess(Function<UUID, Optional<Party>> partyOf) {
        this.partyOf = partyOf;
    }

    /** Whether it belongs to the player or somebody of their party. */
    boolean isTheirs(UUID player, CargoBox box) {
        return box.owner().equals(player)
                || this.partyOf
                        .apply(player)
                        .filter(party -> party.contains(box.owner()))
                        .isPresent();
    }

    boolean mayOpen(UUID player, CargoBox box) {
        return !box.isSealed() && isTheirs(player, box);
    }

    boolean mayMove(UUID player, CargoBox box) {
        return box.isSealed() ? box.isCarriedBy(player) : isTheirs(player, box);
    }

    static boolean isAdmin(Player player) {
        return player.hasPermission(AuctionAccess.ADMIN);
    }
}
