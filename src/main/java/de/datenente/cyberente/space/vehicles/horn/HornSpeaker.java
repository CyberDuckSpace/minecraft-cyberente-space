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
package de.datenente.cyberente.space.vehicles.horn;

import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.vehicles.VehicleSound;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Plays horns to the players around: players with the resource pack hear the horn's own sound once (at the first
 * tick), the others the note block sequence. On the region thread of the car (or the player for a preview).
 */
public final class HornSpeaker {

    /** Minecraft plays a sound up to 16 blocks per volume, at least 16. */
    static final double BLOCKS_PER_VOLUME = 16.0;

    private final Predicate<Player> hasPack;

    /** @param hasPack whether a player has the CyberEnte resource pack */
    public HornSpeaker(Predicate<Player> hasPack) {
        this.hasPack = hasPack;
    }

    /** Distance at which the horn can be heard. */
    static double range(HornTune tune) {
        return BLOCKS_PER_VOLUME * Math.max(1f, tune.volume());
    }

    /** True if this player hears the pack sound instead of the notes. */
    static boolean usesPackSound(HornTune tune, boolean hasPack) {
        return hasPack && tune.hasPackSound();
    }

    /**
     * One tick of a horn to every player in hearing range. On the region of the vehicle.
     *
     * @param first true on the first tick of the sequence (the pack sound starts there)
     */
    public void play(Vehicle vehicle, HornTune tune, List<HornTune.Note> notes, boolean first) {
        VehicleSound sound = new VehicleSound(vehicle);
        for (Player listener : sound.listeners(range(tune))) playTo(listener, sound.to(listener), tune, notes, first);
    }

    /** One tick of a horn to one player. */
    void playTo(Player player, VehicleSound.Voice voice, HornTune tune, List<HornTune.Note> notes, boolean first) {
        if (usesPackSound(tune, this.hasPack.test(player))) {
            if (first) voice.play(tune.packSound(), SoundCategory.MASTER, tune.volume(), 1f);
            return;
        }
        for (HornTune.Note note : notes) {
            voice.play(tune.sound(), SoundCategory.MASTER, tune.volume(), note.pitch());
        }
    }
}
