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
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.NpcLook;
import org.bukkit.Color;
import org.bukkit.entity.Player;

/** An NPC that opens {@code /bases}; one is at the desk in the Space Station, admins place more with {@code /npc create bases}. */
final class BaseClerk implements NpcKind {

    /** Never change it: placed NPCs would lose what they do. */
    static final String KIND = "bases";

    private static final Color CLOTHES = Color.fromRGB(0x2F_7F_C9);

    private final Messages messages;
    private final BaseActions actions;

    BaseClerk(Messages messages, BaseActions actions) {
        this.messages = messages;
        this.actions = actions;
    }

    @Override
    public String id() {
        return KIND;
    }

    @Override
    public NpcLook look(String target) {
        return new NpcLook(this.messages.text("base.npc.name"), this.messages.text("base.npc.description"), CLOTHES);
    }

    @Override
    public void click(Player player, String target) {
        if (player.hasPermission(BasesCommand.PERMISSION)) this.actions.list(player);
        else this.messages.send(player, "common.no-permission");
    }
}
