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

import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.VehicleSound;
import de.datenente.cyberente.space.vehicles.car.CarTag;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Which horn a player has in which vehicles, the same on all servers. On the thread of the player. */
public final class Horns {

    private static final String SETTING = "vehicle_horn/";

    private final TaskScheduler scheduler;
    private final SettingStore store;
    private final Function<HornKind, HornTune> tunes;
    private final HornSpeaker speaker;
    private final Map<HornGroup, Setting<HornKind>> choices;

    /** @param tag knows the one horn for all vehicles that players had before: they keep it everywhere */
    public Horns(
            TaskScheduler scheduler,
            SettingStore store,
            Function<HornKind, HornTune> tunes,
            HornSpeaker speaker,
            CarTag tag) {
        this.scheduler = scheduler;
        this.store = store;
        this.tunes = tunes;
        this.speaker = speaker;
        this.choices = Arrays.stream(HornGroup.values())
                .collect(Collectors.toUnmodifiableMap(Function.identity(), group -> setting(group, tag)));
        this.choices.values().forEach(store::add);
    }

    private static Setting<HornKind> setting(HornGroup group, CarTag tag) {
        return Setting.of(SETTING + group.id(), group.usual(), HornKind::id, HornKind::parse)
                .takenFrom(player -> tag.horn(player.getPersistentDataContainer()));
    }

    /** @param own the special one of a single vehicle, null for none */
    HornKind of(Player player, HornGroup group, @Nullable HornKind own) {
        return own != null ? own : this.choices.get(group).of(player);
    }

    public HornTune tune(Player player, HornGroup group, @Nullable HornKind own) {
        return this.tunes.apply(of(player, group, own));
    }

    void choose(Player player, HornGroup group, HornKind horn) {
        this.store.choose(player, this.choices.get(group), horn);
    }

    public HornSpeaker speaker() {
        return this.speaker;
    }

    /** Plays it once, only for this player. */
    void preview(Player player, HornKind horn) {
        HornTune tune = this.tunes.apply(horn);
        for (int tick = 0; tick <= tune.length(); tick++) {
            List<HornTune.Note> notes = tune.notesAt(tick);
            if (notes.isEmpty()) continue;
            boolean first = tick == 0;
            // Delays start at 1 tick (0 throws on Folia)
            this.scheduler.runOnLater(
                    player,
                    () -> this.speaker.playTo(player, VehicleSound.Voice.of(player, player), tune, notes, first),
                    null,
                    tick + 1L);
        }
    }
}
