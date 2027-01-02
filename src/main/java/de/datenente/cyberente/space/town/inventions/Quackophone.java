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
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.upgrades.QuackPower;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Quacks for everybody around, with a pause in between. Of somebody invisible only they themselves hear it. */
final class Quackophone {

    /** In blocks, at least. */
    static final double HEARD = 24;

    /** In blocks, for each volume of one. */
    private static final double HEARD_PER_VOLUME = 16;

    private static final int TICKS = 20;
    private static final String VOICE = "cyberente:duck.quack";

    private final Messages messages;
    private final InventionRules rules;
    private final NpcViewers viewers;
    private final Track<QuackPower> power;

    Quackophone(Messages messages, InventionRules rules, NpcViewers viewers, Track<QuackPower> power) {
        this.messages = messages;
        this.rules = rules;
        this.viewers = viewers;
        this.power = power;
    }

    /** On the player's thread. */
    void use(Player player, ItemStack item) {
        if (player.hasCooldown(item)) return;
        QuackPower strength = this.power.at(QuackophoneLevels.of(item));
        player.setCooldown(item, strength.pauseSeconds() * TICKS);
        if (!this.rules.work(player)) {
            player.sendActionBar(this.messages.text("town.invention.not-here"));
            return;
        }
        Location place = player.getEyeLocation();
        Quack quack = new Quack(
                place,
                (float) strength.volume(),
                (float) strength.pitch() * ThreadLocalRandom.current().nextFloat(0.7f, 1.3f));
        play(player, quack, true);
        if (this.rules.isHidden(player)) return;
        double heard = Math.max(HEARD, strength.volume() * HEARD_PER_VOLUME);
        for (Player other : place.getNearbyPlayers(heard)) {
            if (!other.equals(player) && Bukkit.isOwnedByCurrentRegion(other) && other.canSee(player)) {
                play(other, quack, false);
            }
        }
    }

    private record Quack(Location place, float volume, float pitch) {}

    /** How loud somebody else is, everybody chooses himself. */
    private void play(Player hearer, Quack quack, boolean isOwn) {
        boolean hasPack = this.viewers.pack().test(hearer);
        float volume = isOwn ? quack.volume() : SoundGroup.QUACKS.volume(hearer, quack.volume());
        if (volume == 0) return;
        if (hasPack) {
            hearer.playSound(quack.place(), VOICE, SoundCategory.PLAYERS, volume, quack.pitch());
        } else {
            hearer.playSound(quack.place(), Sound.ENTITY_CHICKEN_AMBIENT, SoundCategory.PLAYERS, volume, quack.pitch());
        }
    }
}
