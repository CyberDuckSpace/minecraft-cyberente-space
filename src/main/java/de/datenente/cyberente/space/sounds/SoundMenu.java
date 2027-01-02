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
package de.datenente.cyberente.space.sounds;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.settings.PlayerSettings;
import de.datenente.cyberente.settings.PlayerSettings.Option;
import de.datenente.cyberente.space.features.Features;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The sounds in {@code /settings}: one entry there, and behind it every {@link SoundGroup} there is something to hear of. */
public final class SoundMenu {

    private final CyberEnteCore core;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final List<PlayerSetting> entries = new ArrayList<>();

    /** @param more sounds with a setting of their own */
    public SoundMenu(
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            List<PlayerSetting> more) {
        this.core = core;
        this.scheduler = scheduler;
        this.messages = messages;
        PlayerSettings settings = core.getPlayerSettings();
        List<Option<Loudness>> options = Stream.of(Loudness.values())
                .map(loudness -> new Option<>(loudness, messages.text(loudness.nameKey()), loudness.icon()))
                .toList();
        for (SoundGroup group : SoundGroup.values()) {
            core.getSettingStore().add(group.setting());
            this.entries.add(settings.choice(messages.text(group.nameKey()), group.icon(), group.setting(), options)
                    .onlyFor(player -> group.features().stream().anyMatch(features::isOn)));
        }
        this.entries.addAll(more);
    }

    /** Puts the sounds into {@code /settings}. */
    public void add() {
        this.core
                .getPlayerSettings()
                .add(new PlayerSetting(
                        this.messages.text("sounds.title"),
                        Material.NOTE_BLOCK,
                        this::summary,
                        player -> !shown(player).isEmpty(),
                        this::open));
    }

    private List<PlayerSetting> shown(Player player) {
        return this.entries.stream().filter(entry -> entry.shown().test(player)).toList();
    }

    private Component summary(Player player) {
        long changed = Stream.of(SoundGroup.values())
                .filter(group -> group.setting().of(player) != Loudness.ON)
                .count();
        return changed == 0 ? this.messages.text("common.on") : this.messages.text("sounds.changed", changed);
    }

    /** @param back shows the settings, from any thread */
    private void open(Player player, Runnable back) {
        Menu.Builder menu = Menu.list(this.messages.text("sounds.title")).oneColumn();
        for (PlayerSetting entry : shown(player)) {
            Component label = this.messages.text(
                    "settings.entry", entry.label(), entry.value().apply(player));
            menu.button(MenuEntry.of(
                    label,
                    entry.icon(),
                    clicker -> entry.onClick()
                            .accept(clicker, () -> this.scheduler.runOn(clicker, () -> open(clicker, back), null))));
        }
        this.core.getMenus().show(player, menu.back(clicker -> back.run()).build());
    }
}
