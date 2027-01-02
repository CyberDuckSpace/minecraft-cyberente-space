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

import de.datenente.cyberente.space.town.residents.DuckLook.Outfit;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A duck that hides and that only one player sees, until he clicks it. */
public final class LostDuck {

    private static final int KERCHIEF = 0x35D6FF;

    private LostDuck() {}

    /**
     * On the region of the place.
     *
     * @param onFound for every click, on the thread of the player
     * @return takes it away, from any thread
     */
    public static Runnable hide(Ducks ducks, Player seeker, Location place, Consumer<Player> onFound) {
        UUID id = seeker.getUniqueId();
        DuckBody.Person person = new DuckBody.Person(
                Optional.empty(),
                DuckLook.dressed(Plumage.CREAM, Outfit.KERCHIEF, KERCHIEF),
                Optional.empty(),
                DuckSize.DUCK,
                onFound,
                onFound);
        DuckBody body = DuckBody.spawn(
                ducks, person, place, viewer -> viewer.getUniqueId().equals(id), true);
        body.appearTo(seeker);
        Vector feet = place.toVector();
        body.live(
                task -> {
                    body.follow(feet, false, place.getYaw());
                    body.updateViewers();
                },
                () -> {});
        return body::remove;
    }
}
