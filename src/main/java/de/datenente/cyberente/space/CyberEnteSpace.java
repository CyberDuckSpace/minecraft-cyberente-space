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
import de.datenente.cyberente.commands.brigadier.BrigadierCommands;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.CarMenu;
import de.datenente.cyberente.space.vehicles.CarModels;
import de.datenente.cyberente.space.vehicles.CarSettings;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.space.vehicles.VehicleConfig;
import de.datenente.cyberente.space.vehicles.VehicleListener;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Composition root of the space plugin: creates all services in {@link #onEnable()} and hands them on via constructors.
 * The shared services come from {@link CyberEnte}, which the server enables first (see {@code paper-plugin.yml}).
 */
public final class CyberEnteSpace extends JavaPlugin {

    /** Own scheduler, so the tasks of this plugin stop with it. */
    private @Nullable TaskScheduler scheduler;

    private @Nullable VehicleListener vehicleListener;

    // region Lifecycle
    @Override
    public void onEnable() {
        CyberEnte core = JavaPlugin.getPlugin(CyberEnte.class);
        getLogger()
                .info("Using CyberEnte " + core.getPluginMeta().getVersion() + " on "
                        + core.getPlatform().getName());

        TaskScheduler taskScheduler = new PaperFoliaTaskScheduler(this);
        this.scheduler = taskScheduler;
        Messages messages =
                new Messages(CyberEnteSpace.class, getLogger(), getDataFolder().toPath());
        messages.load();
        MenuDialogs dialogs = new MenuDialogs(taskScheduler, messages);

        registerCommands(core, List.of(registerCar(core, taskScheduler, messages, dialogs)));
        core.getHelpTopics().add(CyberEnteSpace.class, getLogger());
    }

    @Override
    public void onDisable() {
        // Tasks first, so none touches a car that is being removed
        if (this.scheduler != null) this.scheduler.shutdown();
        if (this.vehicleListener != null) this.vehicleListener.clean();
    }
    // endregion

    // region Registration
    /** Sets up the car and its button in the quick menu; returns its command. */
    private Command registerCar(CyberEnte core, TaskScheduler taskScheduler, Messages messages, MenuDialogs dialogs) {
        Path dataDirectory = getDataFolder().toPath();
        VehicleConfig.takeOver(getLogger(), core.getDataFolder().toPath(), dataDirectory);
        VehicleListener listener = new VehicleListener(
                this,
                core.getPlatform(),
                taskScheduler,
                core.getBedrockPlayers(),
                messages,
                CarSettings.of(new VehicleConfig(getLogger(), dataDirectory)),
                CarModels.bundled(getLogger()),
                core.getWorldsConfig(),
                core.getResourcePackPlayers());
        this.vehicleListener = listener;
        getServer().getPluginManager().registerEvents(listener, this);

        CarMenu carMenu = new CarMenu(dialogs, messages, listener, core.getQuickMenu()::open);
        core.getQuickMenu()
                .addButton(new MenuButton(messages.text("menu.car"), VehicleCommand.PERMISSION, carMenu::carMenu));
        return new VehicleCommand(listener, carMenu, core.getBedrockPlayers(), messages);
    }

    private void registerCommands(CyberEnte core, List<Command> commands) {
        core.getCyberEnteCommand().addCommands(commands);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS, event -> BrigadierCommands.register(event.registrar(), commands));
    }
    // endregion
}
