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

import de.datenente.cyberente.npc.NpcLook;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Who a {@link StationNpc} is.
 *
 * @param marker above the name: what it does for players
 * @param name above the head
 * @param description the line below the name
 * @param greeting what it says to a player who comes close, at most every five minutes
 * @param isInPack whether the pack of the server has the skin, asked again and again; until then everybody sees the figure of the game
 */
public record NpcPerson(
        NpcSkin skin,
        NpcMarker marker,
        Component name,
        Component description,
        Function<Player, Component> greeting,
        BooleanSupplier isInPack) {

    /** Somebody whose skin has been in the pack for long. */
    public NpcPerson(
            NpcSkin skin,
            NpcMarker marker,
            Component name,
            Component description,
            Function<Player, Component> greeting) {
        this(skin, marker, name, description, greeting, () -> true);
    }

    /** For players without the pack. */
    NpcLook look() {
        return new NpcLook(this.name, this.description, this.skin.clothes());
    }
}
