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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.Residents;
import de.datenente.cyberente.space.town.residents.RoleActions;
import de.datenente.cyberente.space.town.times.PondTimes;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;

/** Fridolin: greets visitors, shows the town and can be told to be quiet. */
public final class GuideModule {

    /**
     * What it needs.
     *
     * @param towns the finished town of a world, from any thread
     */
    public record Services(
            Ducks ducks,
            Residents residents,
            RoleActions actions,
            Messages messages,
            DuckSpeech speech,
            Menus menus,
            SettingStore settings,
            NpcViewers viewers,
            Function<World, Optional<TownPlace>> towns,
            PondTimes times) {}

    private final TownVisitors visitors;
    private final Command command;

    /** While the plugin is being enabled. */
    public GuideModule(Services services, BooleanSupplier enabled) {
        Messages messages = services.messages();
        DuckSpeech speech = services.speech();
        TourGuide tours =
                new TourGuide(services.ducks(), services.residents(), messages, speech, services.towns(), enabled);
        services.settings().add(GuideMenu.GREETS);
        GuideMenu menu = new GuideMenu(
                services.menus(), messages, services.settings(), services.viewers(), speech, tours, services.times());
        services.actions().set(ResidentRole.GUIDE, menu::open);
        this.visitors =
                new TownVisitors(services.ducks().scheduler(), services.towns(), enabled, menu::greet, tours::forget);
        this.command = new SwitchedCommand(new TownCommand(messages, menu, tours), enabled);
    }

    public void start() {
        this.visitors.start();
    }

    public Listener visitors() {
        return this.visitors;
    }

    /** {@code /town}, only known while the feature is on. */
    public Command command() {
        return this.command;
    }
}
