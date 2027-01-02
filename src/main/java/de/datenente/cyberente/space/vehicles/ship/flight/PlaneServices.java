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
package de.datenente.cyberente.space.vehicles.ship.flight;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.settings.PlayerSettings;
import de.datenente.cyberente.settings.PlayerSettings.Option;
import de.datenente.cyberente.space.moon.station.Runway;
import de.datenente.cyberente.space.vehicles.ship.ShipServices;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * What planes need besides the {@link ShipServices}.
 *
 * @param start how each player wants to start
 * @param runways where the runway of a world is
 */
public record PlaneServices(Setting<PlaneStart> start, Function<World, Optional<Runway>> runways) {

    /** Saved for all servers, never changes. */
    private static final String SETTING = "plane-start";

    public static PlaneServices of(SettingStore store, Function<World, Optional<Runway>> runways) {
        Setting<PlaneStart> start = Setting.oneOf(SETTING, PlaneStart.HOVER);
        store.add(start);
        return new PlaneServices(start, runways);
    }

    public boolean needsRunUp(Player pilot) {
        return this.start.of(pilot) == PlaneStart.RUN_UP;
    }

    /** For {@code /settings}. */
    public PlayerSetting setting(PlayerSettings settings, Messages messages) {
        List<Option<PlaneStart>> options = Arrays.stream(PlaneStart.values())
                .map(way -> new Option<>(way, messages.text(way.nameKey()), icon(way)))
                .toList();
        return settings.choice(messages.text("plane.start.title"), Material.ELYTRA, this.start, options);
    }

    private static Material icon(PlaneStart way) {
        return switch (way) {
            case HOVER -> Material.FEATHER;
            case RUN_UP -> Material.RAIL;
        };
    }
}
