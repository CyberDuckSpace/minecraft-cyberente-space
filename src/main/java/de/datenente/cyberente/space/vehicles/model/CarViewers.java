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
package de.datenente.cyberente.space.vehicles.model;

import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.updater.Version;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** Knows how each player sees cars. */
public final class CarViewers {

    /** A client whose mod draws cars registers this plugin channel, see docs/vehicles.md. */
    public static final String MOD_CHANNEL = "cyberente:cars";

    private final BedrockPlayers bedrockPlayers;
    private final Predicate<Player> hasPack;
    private final Predicate<Version> isInPack;

    /** @param isInPack whether the pack of the server is at least this version */
    public CarViewers(BedrockPlayers bedrockPlayers, Predicate<Player> hasPack, Predicate<Version> isInPack) {
        this.bedrockPlayers = bedrockPlayers;
        this.hasPack = hasPack;
        this.isInPack = isInPack;
    }

    /** For vehicles that every pack has. */
    public CarViewers(BedrockPlayers bedrockPlayers, Predicate<Player> hasPack) {
        this(bedrockPlayers, hasPack, since -> false);
    }

    /** Whether the pack of the server has this model. */
    public boolean isInPack(CarModel model) {
        return model.since() == null || this.isInPack.test(model.since());
    }

    /** How somebody sees this model: with an older pack as blocks. */
    public CarView viewOf(Player player, CarModel model) {
        CarView view = viewOf(player);
        return view == CarView.BEDROCK || isInPack(model) ? view : CarView.BLOCKS;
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
