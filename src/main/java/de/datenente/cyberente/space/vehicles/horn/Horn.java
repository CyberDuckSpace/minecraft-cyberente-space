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
import de.datenente.cyberente.space.vehicles.VehicleTools;
import java.util.List;

/** The horn in one vehicle, see {@link VehicleTools}. On its region. */
public final class Horn {

    private final HornSpeaker speaker;
    private final HornPlayer player = new HornPlayer();

    public Horn(HornSpeaker speaker) {
        this.speaker = speaker;
    }

    /** Starts the sequence; while it plays (and a short gap after it) this does nothing. */
    public void press(HornTune tune) {
        this.player.press(tune);
    }

    /** Every tick of the vehicle: plays the notes that are due. */
    public void tick(Vehicle vehicle) {
        HornTune tune = this.player.playing;
        boolean first = this.player.tick == 0;
        List<HornTune.Note> notes = this.player.next();
        if (tune != null && !notes.isEmpty()) this.speaker.play(vehicle, tune, notes, first);
    }
}
