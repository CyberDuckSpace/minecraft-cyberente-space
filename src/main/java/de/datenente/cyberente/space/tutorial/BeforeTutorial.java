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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.worlds.SavedPlace;
import java.util.List;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Where a player was before the tutorial and how he played. Saved on him, together with what the tutorial changes: after a crash
 * both are there or none. On the thread of the player.
 */
final class BeforeTutorial {

    private static final SavedPlace PLACE =
            new SavedPlace(SpaceKeys.of("tutorial_home_world"), SpaceKeys.of("tutorial_home_place"));

    /** Game mode, whether he may fly and whether he flies; only there while he is a spectator because of a flight. */
    private static final NamespacedKey MODE = SpaceKeys.of("tutorial_mode");

    private static final int MODE_SIZE = 3;

    private BeforeTutorial() {}

    static void rememberPlace(Player player) {
        PLACE.save(player, player.getLocation());
    }

    static Optional<Location> place(Player player) {
        return PLACE.read(player);
    }

    static void forgetPlace(Player player) {
        PLACE.forget(player);
    }

    /** Whether the tutorial has changed something that is not put right yet. */
    static boolean isAway(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        return data.has(PLACE.world()) || data.has(MODE);
    }

    /** Makes him a spectator; also if he is one for a flight already. */
    static void takeOff(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (!data.has(MODE)) {
            data.set(
                    MODE,
                    PersistentDataType.LIST.strings(),
                    List.of(
                            player.getGameMode().name(),
                            String.valueOf(player.getAllowFlight()),
                            String.valueOf(player.isFlying())));
        }
        player.setGameMode(GameMode.SPECTATOR);
    }

    /** Lets him play as before. If somebody has given him another game mode meanwhile, he keeps that. */
    static void land(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        List<String> saved = data.get(MODE, PersistentDataType.LIST.strings());
        data.remove(MODE);
        if (saved == null || saved.size() != MODE_SIZE || player.getGameMode() != GameMode.SPECTATOR) return;
        player.setSpectatorTarget(null);
        player.setGameMode(GameMode.valueOf(saved.get(0)));
        boolean mayFly = Boolean.parseBoolean(saved.get(1));
        player.setAllowFlight(mayFly);
        player.setFlying(mayFly && Boolean.parseBoolean(saved.get(2)));
        player.setFallDistance(0);
    }
}
