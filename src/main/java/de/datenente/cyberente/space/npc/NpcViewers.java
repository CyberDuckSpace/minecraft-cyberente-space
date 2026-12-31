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
package de.datenente.cyberente.space.npc;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.staff.Vanish;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * Who sees which figure of an NPC. The skins of the pack only exist for Java players who have it loaded: everybody else
 * would see a missing texture.
 *
 * @param bedrock whether somebody plays on Bedrock
 * @param pack whether somebody has the resource pack
 * @param hidden whether somebody is invisible: NPCs must not give them away
 */
public record NpcViewers(Predicate<Player> bedrock, Predicate<Player> pack, Predicate<Player> hidden) {

    public static NpcViewers of(CyberEnteCore core, Vanish vanish) {
        return new NpcViewers(
                core.getBedrockPlayers()::isBedrock, core.getResourcePackPlayers()::hasPack, vanish::isVanished);
    }

    /** Whether the models and skins of the pack are there for a player. */
    public boolean seesSkin(Player player) {
        return this.pack.test(player) && !this.bedrock.test(player);
    }
}
