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
package de.datenente.cyberente.space.modes;

import de.datenente.cyberente.space.lucky.LuckyGenerator;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The game modes of a server with this plugin. Inventories and coins belong to a mode, everything else is common. Every
 * question which mode somebody is in is asked here: once Core separates the data of the modes, only this class has to ask it.
 */
public enum PlayMode {
    /** Lobby, planets, races and every world that is nothing else. */
    SPACE,
    /** The minigame on the Lucky Block islands. */
    LUCKY;

    /** No world is space as well. */
    public static PlayMode of(@Nullable World world) {
        return world != null && world.getGenerator() instanceof LuckyGenerator ? LUCKY : SPACE;
    }

    /** On the player's thread. */
    public static PlayMode of(Player player) {
        return of(player.getWorld());
    }

    /**
     * Whether coins are earned and spent here, and items go to shops, storages and vehicles. As long as there is only one
     * purse and one storage for all modes, they belong to space.
     */
    public boolean hasTrade() {
        return this == SPACE;
    }
}
