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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** The sounds of the ducks: the quack of the resource pack, or a chicken without it. Chicks have the same, only much higher. */
final class DuckVoice {

    private static final String QUACK = "cyberente:duck.quack";
    private static final double HEARD = 20;

    private final NpcViewers viewers;

    DuckVoice(NpcViewers viewers) {
        this.viewers = viewers;
    }

    /** Everybody near hears it. On the region of the duck. */
    void quack(DuckBody body) {
        play(body, 0.7f, 0.9f, 1.15f);
    }

    void peep(DuckBody body) {
        play(body, 0.5f, 1.7f, 2);
    }

    /** Of a chick nobody has clicked. */
    void murmur(DuckBody body) {
        play(body, 0.2f, 1.7f, 2);
    }

    private void play(DuckBody body, float volume, float lowest, float highest) {
        Location place = body.place();
        float pitch = ThreadLocalRandom.current().nextFloat(lowest, highest);
        for (Player player : body.watchers()) {
            if (player.getLocation().distanceSquared(place) > HEARD * HEARD) continue;
            if (this.viewers.pack().test(player)) {
                SoundGroup.DUCKS.play(player, place, QUACK, SoundCategory.NEUTRAL, volume, pitch);
            } else {
                SoundGroup.DUCKS.play(
                        player, place, Sound.ENTITY_CHICKEN_AMBIENT, SoundCategory.NEUTRAL, volume, pitch);
            }
        }
    }
}
