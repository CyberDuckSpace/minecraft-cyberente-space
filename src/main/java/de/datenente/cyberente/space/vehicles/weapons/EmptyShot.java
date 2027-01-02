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
package de.datenente.cyberente.space.vehicles.weapons;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

/** Nothing comes out of the weapon: a click, and for a moment a red cross where the pilot looks. */
final class EmptyShot implements Consumer<TaskHandle> {

    static final int VISIBLE_TICKS = 15;

    /** In front of the eyes, beyond the nose of the ship. */
    private static final double DISTANCE = 6;

    private static final Component CROSS = Component.text("\u2716", NamedTextColor.RED);

    private final Player pilot;
    private final TextDisplay cross;
    private int left = VISIBLE_TICKS;

    private EmptyShot(Player pilot, TextDisplay cross) {
        this.pilot = pilot;
        this.cross = cross;
    }

    /** On the region of the pilot. */
    static void show(Player pilot, TaskScheduler scheduler) {
        Location place = place(pilot);
        SoundGroup.WEAPONS.around(pilot.getEyeLocation(), Sound.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 1, 1.4f);
        if (!isHere(place)) return;
        TextDisplay cross = place.getWorld().spawn(place, TextDisplay.class, display -> {
            display.text(CROSS);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBackgroundColor(Color.fromARGB(0));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setSeeThrough(true);
            display.setTeleportDuration(1);
            display.setPersistent(false);
        });
        scheduler.runOnTimer(cross, new EmptyShot(pilot, cross), null, 1, 1);
    }

    /** It stays in front of the pilot while the ship flies on. */
    @Override
    public void accept(TaskHandle task) {
        boolean goesOn = --this.left > 0 && this.pilot.isConnected() && Bukkit.isOwnedByCurrentRegion(this.pilot);
        Location place = goesOn ? place(this.pilot) : null;
        if (place != null && place.getWorld() == this.cross.getWorld() && isHere(place)) {
            this.cross.teleportAsync(place);
            return;
        }
        task.cancel();
        this.cross.remove();
    }

    private static Location place(Player pilot) {
        Location eye = pilot.getEyeLocation();
        return eye.add(eye.getDirection().multiply(DISTANCE));
    }

    private static boolean isHere(Location place) {
        return place.isChunkLoaded() && Bukkit.isOwnedByCurrentRegion(place);
    }
}
