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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.platform.BedrockPlayers;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** Knows how each player sees cars. */
public final class CarViewers {

    /** A client whose mod draws cars registers this plugin channel, see docs/concepts/cars.md. */
    public static final String MOD_CHANNEL = "cyberente:cars";

    private final BedrockPlayers bedrockPlayers;
    private final Predicate<Player> hasPack;

    public CarViewers(BedrockPlayers bedrockPlayers, Predicate<Player> hasPack) {
        this.bedrockPlayers = bedrockPlayers;
        this.hasPack = hasPack;
    }

    public boolean isBedrock(Player player) {
        return this.bedrockPlayers.isBedrock(player);
    }

    public CarView viewOf(Player player) {
        if (isBedrock(player)) return CarView.BEDROCK;
        if (player.getListeningPluginChannels().contains(MOD_CHANNEL)) return CarView.MOD;
        return shipViewOf(player);
    }

    /** The mod does not draw spaceships and heavy objects. */
    public CarView shipViewOf(Player player) {
        if (isBedrock(player)) return CarView.BEDROCK;
        return this.hasPack.test(player) ? CarView.PACK : CarView.BLOCKS;
    }
}
