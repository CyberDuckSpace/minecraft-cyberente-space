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

import de.datenente.cyberente.camera.CameraFlights;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.tour.TourMemory;
import de.datenente.cyberente.space.tour.TourQuestions;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** The tutorial of the Space Station: new players see it on their first join, all others with {@code /tutorial}. */
public final class TutorialModule {

    /** Luna hands it out, and everybody can do it. */
    private static final String FIRST_MISSION = "moon_crystal";

    /**
     * What it needs.
     *
     * @param menus for its questions
     * @param ducks for what the player has to find
     */
    public record Services(
            JavaPlugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Menus menus,
            QuickMenu quickMenu,
            TravelFade fade,
            CameraFlights flights,
            Predicate<Player> isBedrock,
            SpaceMode mode,
            SuitItems suits,
            LentCars cars,
            MissionModule missions,
            Ducks ducks) {}

    /** Hides a duck from everybody but one player, on the region of the place. What comes back takes it away. */
    @FunctionalInterface
    public interface Ducks {
        Runnable hide(Player seeker, Location place, Runnable onFound);
    }

    private final Services services;
    private final StarterPack pack;
    private final Tutorials tutorials;
    private final TourQuestions<TutorialStop> questions;
    private final Command command;

    /** While the plugin is being enabled. */
    public TutorialModule(Services services) {
        this.services = services;
        Messages messages = services.messages();
        Features features = services.features();
        BooleanSupplier enabled = features.when(Feature.TUTORIAL);
        this.pack = new StarterPack(
                services.plugin().getLogger(),
                services.scheduler(),
                messages,
                services.mode(),
                services.suits(),
                features.when(Feature.SUIT));
        TutorialRun.Services runs = new TutorialRun.Services(
                services.plugin(),
                services.scheduler(),
                messages,
                services.fade(),
                services.flights(),
                new Guides(
                        services.plugin(),
                        services.scheduler(),
                        messages,
                        services.missions().posts()),
                new TutorialTasks(
                        services.plugin(),
                        services.scheduler(),
                        messages,
                        services.suits(),
                        services.cars(),
                        services.ducks()::hide),
                new TourMemory<>("tutorial", List.of(TutorialStop.values())),
                new SeenStops(),
                enabled);
        this.tutorials = new Tutorials(runs, services.mode(), features::isOn, services.isBedrock(), this::reward);
        this.questions = new TourQuestions<>(
                services.menus(),
                messages,
                services.isBedrock(),
                () -> Leader.ORION.name(messages),
                "tutorial.cancel",
                this.tutorials,
                this.tutorials.memory());
        services.plugin()
                .getServer()
                .getPluginManager()
                .registerEvents(
                        new TutorialListener(
                                services.scheduler(), messages, enabled, this.tutorials, this.questions, this.pack),
                        services.plugin());
        services.quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.tutorial"),
                        TutorialCommand.PERMISSION,
                        enabled,
                        Material.BOOK,
                        this::clickButton));
        this.command = new SwitchedCommand(new TutorialCommand(messages, this::open, this::cancel), enabled);
    }

    /** {@code /tutorial}. */
    public Command command() {
        return this.command;
    }

    private void cancel(Player player) {
        if (this.tutorials.isGuiding(player)) this.tutorials.stop(player);
        else this.services.messages().send(player, "tutorial.none-running");
    }

    private void clickButton(Player player) {
        boolean isFound =
                this.tutorials.of(player).filter(TutorialRun::hasFoundMenu).isPresent();
        if (!isFound) open(player);
    }

    /** The first time it begins at once, later ones where the player wants. */
    private void open(Player player) {
        if (this.tutorials.isGuiding(player)) this.questions.askWhatNow(player);
        else if (this.tutorials.memory().knowsTour(player)) {
            this.tutorials.findStops(
                    player, (lobby, stops) -> this.questions.chooseStop(player, Tutorials.mainFirst(stops)));
        } else this.tutorials.start(player, null);
    }

    // region At the end
    /** @param missing the stops he has not been at yet: first he has to make up for them */
    private void reward(Player player, List<TutorialStop> missing) {
        if (!missing.isEmpty() && !this.pack.wasGiven(player)) {
            Messages messages = this.services.messages();
            List<Component> names =
                    missing.stream().map(stop -> messages.text(stop.nameKey())).toList();
            messages.send(player, "tutorial.pack.missing", Component.join(JoinConfiguration.commas(true), names));
            return;
        }
        if (!this.pack.give(player) || !this.services.features().isOn(Feature.MISSIONS)) return;
        UUID id = player.getUniqueId();
        Mission mission =
                this.services.missions().missions().find(FIRST_MISSION).orElse(null);
        // Who has done it before does not need it again
        if (mission == null || this.services.missions().board().progress(id).containsKey(FIRST_MISSION)) return;
        this.services.missions().missions().give(id, mission).exceptionally(error -> {
            this.services
                    .plugin()
                    .getLogger()
                    .log(Level.WARNING, player.getName() + " did not get the first mission", error);
            return null;
        });
    }
    // endregion

    /** @param isFolia whether nobody can be moved any more when the server stops */
    public void close(boolean isFolia) {
        this.tutorials.close(isFolia);
    }
}
