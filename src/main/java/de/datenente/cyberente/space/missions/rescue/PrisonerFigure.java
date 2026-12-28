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
package de.datenente.cyberente.space.missions.rescue;

import de.datenente.cyberente.messages.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.WanderingTrader;

/** What a prisoner looks like. The only place that knows it: the rescue only needs a mob that can walk. */
final class PrisonerFigure {

    private final Messages messages;

    PrisonerFigure(Messages messages) {
        this.messages = messages;
    }

    /** On the region of the place. */
    Mob spawn(Location place) {
        WanderingTrader prisoner = place.getWorld().spawn(place, WanderingTrader.class, false, figure -> {
            figure.setPersistent(false);
            // Never leaves on its own
            figure.setDespawnDelay(0);
            figure.setCanDrinkPotion(false);
            figure.setCanPickupItems(false);
            figure.setSilent(true);
            figure.setGlowing(true);
            figure.customName(this.messages.text("mission.prisoner.name"));
            figure.setCustomNameVisible(true);
        });
        calm(prisoner);
        return prisoner;
    }

    /** It neither trades nor strolls: it waits and follows. Not saved with the entity. */
    static void calm(Mob prisoner) {
        Bukkit.getMobGoals().removeAllGoals(prisoner);
    }
}
