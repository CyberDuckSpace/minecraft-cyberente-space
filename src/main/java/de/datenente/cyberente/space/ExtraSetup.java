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
package de.datenente.cyberente.space;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.space.chicken.ChickenPlantListener;
import de.datenente.cyberente.space.chicken.ChickenReward;
import de.datenente.cyberente.space.chicken.RandomChickenReward;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.flags.FlagModule;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.scoreboard.SidebarChoices;
import de.datenente.cyberente.space.scoreboard.SidebarCommand;
import de.datenente.cyberente.space.scoreboard.Sidebars;
import de.datenente.cyberente.space.snacks.SnackRecipes;
import de.datenente.cyberente.space.texts.TextModule;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.Keyed;
import org.bukkit.command.Command;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** What stands on its own: chickens, flags and the sidebar. */
final class ExtraSetup {

    private final SpaceContext context;
    private final Moon moon;
    private final CommandSetup commands;

    private @Nullable Sidebars sidebars;

    ExtraSetup(SpaceContext context, Moon moon, CommandSetup commands) {
        this.context = context;
        this.moon = moon;
        this.commands = commands;
    }

    void chickens() {
        BooleanSupplier rewarded = this.context.features().when(Feature.CHICKEN_REWARD);
        ChickenReward random = new RandomChickenReward(this.context.messages());
        ChickenReward reward = location -> {
            if (rewarded.getAsBoolean()) random.grant(location);
        };
        this.context.listen(new ChickenPlantListener(
                this.context.scheduler(),
                reward,
                this.context.messages(),
                this.context.features().when(Feature.CHICKEN)));
    }

    /** Breads and cola. */
    void snacks() {
        BooleanSupplier enabled = this.context.features().when(Feature.SNACKS);
        new SnackRecipes(this.context.messages())
                .register(JavaPlugin.getPlugin(CyberEnte.class))
                .forEach((id, item) -> this.context.core().getExtraItems().add(id, enabled, item::clone));
        this.context.listen(new SwitchedRecipe(
                recipe -> recipe instanceof Keyed keyed && SnackRecipes.isSnack(keyed.getKey()), enabled));
    }

    /** An item with a text that floats where it is put. */
    void texts() {
        TextModule module = new TextModule(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features().when(Feature.FLOATING_TEXT));
        module.listeners().forEach(this.context::listen);
        module.start();
    }

    FlagModule flags() {
        FlagModule module = new FlagModule(new FlagModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.cyberEnte().getQuickMenu(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                (player, block) ->
                        !this.moon.isProtected(block) || this.moon.zone().mayBuild(player)));
        this.commands.register(List.of(module.command()));
        return module;
    }

    /** The sidebar and {@code /sidebar}, which hides it for a player. */
    Command sidebars(MissionBoard missionBoard) {
        CyberEnteCore core = this.context.core();
        BooleanSupplier enabled = this.context.features().when(Feature.SCOREBOARD);
        SidebarChoices choices = new SidebarChoices(
                core.getSettingStore(), this.context.features(), core.getMenus(), this.context.messages());
        Sidebars bars = new Sidebars(
                this.context.logger(),
                this.context.scheduler(),
                core.getPlatform(),
                core.getBedrockPlayers(),
                core.getCoreConfig().getServerName(),
                List.of(
                        this.context.plugin().getPluginMeta().getVersion(),
                        core.getPluginMeta().getVersion()),
                this.context.messages(),
                core::getMoney,
                missionBoard,
                choices);
        this.sidebars = bars;
        this.context.features().onChange(Feature.SCOREBOARD, on -> {
            if (on) bars.start();
            else bars.stop();
        });
        if (enabled.getAsBoolean()) bars.start();
        BooleanSupplier usable =
                () -> enabled.getAsBoolean() && core.getPlatform().supportsScoreboards();
        core.getPlayerSettings().add(choices.setting(bars, usable));
        return new SwitchedCommand(new SidebarCommand(bars, this.context.messages()), usable);
    }

    void close() {
        if (this.sidebars != null) this.sidebars.stop();
    }
}
