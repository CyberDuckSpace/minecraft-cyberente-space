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
package de.datenente.cyberente.space.vehicles.engine;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.settings.PlayerSettings;
import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.vehicles.VehicleSound;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** Plays the engines of all vehicles to the players close to them. On the region of the vehicle. */
public final class EngineSpeaker {

    /** Minecraft plays quiet sounds up to here. So close, a listener is always on the region of the vehicle (Folia). */
    static final double RANGE = 16.0;

    /** Riders always hear their own engine. */
    private static final double OWN = -1;

    /** Saved for all servers, never changes. */
    static final Setting<Boolean> WANTED = Setting.flag("engine-sounds", true);

    private final Predicate<Player> hasPack;
    private final Predicate<Player> wants;
    private final LongSupplier clock;
    private final NearestEngines nearest = new NearestEngines();

    /** @param clock milliseconds */
    public EngineSpeaker(Predicate<Player> hasPack, Predicate<Player> wants, LongSupplier clock) {
        this.hasPack = hasPack;
        this.wants = wants;
        this.clock = clock;
    }

    public static EngineSpeaker of(SettingStore store, Predicate<Player> hasPack) {
        store.add(WANTED);
        return new EngineSpeaker(hasPack, WANTED::of, System::currentTimeMillis);
    }

    /** For {@code /settings}. */
    public static PlayerSetting setting(PlayerSettings settings, Messages messages) {
        return settings.onOff(messages.text("engine.sounds.title"), Material.NOTE_BLOCK, WANTED);
    }

    /**
     * @param driver of this vehicle
     * @param isPack whether the tone is in the resource pack; everybody hears either those or the others
     * @param speed 0 = standing, 1 = top speed
     */
    void play(Vehicle vehicle, Player driver, EngineTone tone, boolean isPack, float speed) {
        VehicleSound sound = new VehicleSound(vehicle);
        List<Player> riders = vehicle.riders();
        UUID id = driver.getUniqueId();
        long now = this.clock.getAsLong();
        for (Player listener : sound.listeners(RANGE)) {
            if (this.hasPack.test(listener) != isPack || !this.wants.test(listener)) continue;
            double distance = riders.contains(listener) ? OWN : sound.distance(listener);
            if (!this.nearest.isAmong(listener, id, distance, now)) continue;
            sound.to(listener).play(tone.sound(), SoundCategory.NEUTRAL, tone.volume(speed), tone.pitch(speed));
        }
    }
}
