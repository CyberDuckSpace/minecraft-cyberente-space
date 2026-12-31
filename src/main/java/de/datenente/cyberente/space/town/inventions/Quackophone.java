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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.npc.NpcViewers;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Quacks for everybody around, with a pause in between. Of somebody invisible only they themselves hear it. */
final class Quackophone {

    /** In blocks. */
    static final double HEARD = 24;

    private static final int TICKS = 20;
    private static final String VOICE = "cyberente:duck.quack";
    private static final float VOLUME = 1.4f;

    private final Messages messages;
    private final InventionRules rules;
    private final NpcViewers viewers;

    Quackophone(Messages messages, InventionRules rules, NpcViewers viewers) {
        this.messages = messages;
        this.rules = rules;
        this.viewers = viewers;
    }

    /** On the player's thread. */
    void use(Player player, ItemStack item) {
        if (player.hasCooldown(item)) return;
        player.setCooldown(item, InventionItems.QUACK_PAUSE_SECONDS * TICKS);
        if (!this.rules.work(player)) {
            player.sendActionBar(this.messages.text("town.invention.not-here"));
            return;
        }
        Location place = player.getEyeLocation();
        float pitch = ThreadLocalRandom.current().nextFloat(0.7f, 1.3f);
        quack(player, place, pitch);
        if (this.rules.isHidden(player)) return;
        for (Player other : place.getNearbyPlayers(HEARD)) {
            if (!other.equals(player) && Bukkit.isOwnedByCurrentRegion(other) && other.canSee(player)) {
                quack(other, place, pitch);
            }
        }
    }

    private void quack(Player hearer, Location place, float pitch) {
        if (this.viewers.pack().test(hearer)) {
            hearer.playSound(place, VOICE, SoundCategory.PLAYERS, VOLUME, pitch);
        } else {
            hearer.playSound(place, Sound.ENTITY_CHICKEN_AMBIENT, SoundCategory.PLAYERS, VOLUME, pitch);
        }
    }
}
