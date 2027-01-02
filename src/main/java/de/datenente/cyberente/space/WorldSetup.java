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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.auction.AuctionModule;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.life.LifeConfig;
import de.datenente.cyberente.space.lobby.LobbyClerks;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.space.lobby.LobbySetup;
import de.datenente.cyberente.space.lobby.OldNames;
import de.datenente.cyberente.space.lucky.LuckyGenerator;
import de.datenente.cyberente.space.lucky.LuckyLook;
import de.datenente.cyberente.space.lucky.LuckyModule;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.MinigameBorder;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.MoonSides;
import de.datenente.cyberente.space.moon.laser.LaserConsole;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import de.datenente.cyberente.space.moon.laser.LaserListener;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.meteor.MeteorWeather;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.OuterRing;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.StationFittings;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.ZoneBorder;
import de.datenente.cyberente.space.moon.station.ZoneDecoration;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.recipes.RecipesModule;
import de.datenente.cyberente.space.rounds.RoundsModule;
import de.datenente.cyberente.space.stakes.Stakes;
import de.datenente.cyberente.space.vacuum.Vacuum;
import de.datenente.cyberente.space.worlds.FoliaRespawns;
import de.datenente.cyberente.space.worlds.WorldRules;
import de.datenente.cyberente.space.worlds.WorldsCommand;
import de.datenente.cyberente.space.worlds.WorldsMenu;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Material;
import org.bukkit.command.Command;

/** The worlds: moon, Mars, lobby, those with random recipes, and {@code /worlds}. */
final class WorldSetup {

    private final SpaceContext context;

    WorldSetup(SpaceContext context) {
        this.context = context;
    }

    /** The moon (survival, low gravity, cows with helmets, station, meteoroids, lasers) and Mars. */
    Moon moon() {
        CyberEnteCore core = this.context.core();
        TaskScheduler tasks = this.context.scheduler();
        Features features = this.context.features();
        addWorldType(new WorldType("MOON", new MoonGenerator(), true), Feature.MOON);
        addWorldType(new WorldType("MARS", new MarsGenerator(), true), Feature.MARS);

        MoonRules moonRules = new MoonRules(features.when(Feature.MOON));
        this.context.listen(moonRules);
        RoomAir air = new RoomAir(features.when(Feature.AIR_GENERATOR));
        this.context.listen(air);
        StationZone zone = new StationZone(tasks, this.context.messages(), this.context.buildMode());
        this.context.listen(zone);
        this.context.listen(new ZoneDecoration(zone));
        OuterRing ring = new OuterRing(
                this.context.messages(),
                this.context.buildMode(),
                zone,
                features.when(Feature.OUTER_RING),
                this.context.config().getRingWidth());
        this.context.listen(ring);
        ZoneBorder border = new ZoneBorder(
                tasks,
                this.context.messages(),
                this.context.buildMode(),
                zone,
                ring,
                features.when(Feature.ZONE_BORDER));
        this.context.listen(border);
        border.start();
        core.getPlayerSettings().add(border.setting());
        StationRooms rooms = this.context.rooms();
        Vacuum vacuum = new Vacuum(
                this.context.messages(),
                features.when(Feature.VACUUM),
                place -> zone.isProtected(place.getBlock()),
                new Vacuum.Settings(
                        this.context.config().getAirSeconds(),
                        this.context.config().getGraceSeconds()));
        vacuum.spare(player -> rooms.isInside(player.getEyeLocation()));
        this.context.listen(vacuum);
        WorldRules worldRules = new WorldRules(
                features,
                moonRules,
                air,
                vacuum,
                world -> {
                    this.context.rooms().refresh(world);
                    zone.refresh(world);
                },
                tasks,
                this.context.messages());
        this.context.listen(worldRules);
        worldRules.start();
        this.context
                .cyberEnte()
                .getDayNight()
                .addSky(
                        new MoonSides(
                                this.context.messages(),
                                features.when(Feature.MOON),
                                features.when(Feature.SPACE_STATION))::bar);
        MoonCows cows =
                new MoonCows(this.context.plugin(), tasks, core.getBedrockPlayers(), features.when(Feature.COWS));
        this.context.listen(cows);
        cows.start();

        LaserItem laserItem = new LaserItem(this.context.messages());
        laserItem.registerRecipe(this.context.plugin());
        this.context.listen(
                new SwitchedRecipe(recipe -> laserItem.isLaser(recipe.getResult()), features.when(Feature.LASERS)));
        core.getExtraItems().add("moon_laser", features.when(Feature.LASERS), laserItem::create);
        LaserConsole laserConsole = new LaserConsole(this.context.messages());
        MoonLasers lasers = new MoonLasers(
                this.context.plugin(),
                tasks,
                laserItem,
                laserConsole,
                core.getResourcePackPlayers(),
                core.getBedrockPlayers(),
                features.when(Feature.LASERS));
        this.context.listen(new LaserListener(lasers, laserItem, laserConsole, tasks, this.context.messages()));
        LifeConfig life = LifeConfig.load(this.context.folder(), this.context.logger());
        BooleanSupplier isStormy = features.when(Feature.METEOR_SHOWERS);
        Meteoroids meteoroids = new Meteoroids(
                tasks,
                lasers,
                features.when(Feature.METEOROIDS),
                () -> isStormy.getAsBoolean() ? life.weather() : MeteorWeather.CALM,
                (place, range) -> zone.isNear(place, range + ring.width()));
        meteoroids.start();
        core.getSummonables().add("moon_cow", features.when(Feature.COWS), cows::spawn);
        core.getSummonables().add("meteoroid", features.when(Feature.METEOROIDS), meteoroids::summon);

        MoonStation station = new MoonStation(
                this.context.logger(),
                tasks,
                new StationFittings(lasers, this.context.messages()),
                features.when(Feature.STATION));
        this.context.listen(station);
        station.addRooms(this.context.rooms());
        station.protect(zone);
        features.onChange(Feature.STATION, on -> {
            if (on) station.buildMissing();
        });
        return new Moon(station, zone, ring, air, vacuum, cows, meteoroids, lasers, laserItem, life);
    }

    /** The Space Station with everything around it; in the code it is the lobby, as it was called before. */
    LobbySetup lobby() {
        LobbyGenerator generator = new LobbyGenerator();
        addWorldType(new WorldType(LobbyGenerator.TYPE, generator, false), Feature.SPACE_STATION);
        // Worlds from before have it in worlds.json and bukkit.yml
        WorldTypes types = this.context.core().getWorldTypes();
        WorldType old = new WorldType(LobbyGenerator.OLD_TYPE, generator, false);
        types.register(old);
        types.offerWhile(old, () -> false);
        this.context.listen(new OldNames(() -> this.context.features().isOn(Feature.SPACE_STATION)
                && LobbyHome.lobby().isPresent()));
        BooleanSupplier warps =
                this.context.cyberEnte().getFeatures().when(de.datenente.cyberente.features.Feature.WARPS);
        LobbySetup lobby = new LobbySetup(
                this.context.plugin(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                this.context.buildMode(),
                clerks(),
                SpaceMode.of(this.context.core()),
                warps,
                this.context.cyberEnte().getTravelFade());
        lobby.listeners().forEach(this.context::listen);
        if (this.context.core().getPlatform().isFolia())
            this.context.listen(new FoliaRespawns(this.context.scheduler(), lobby.revival()::follow));
        lobby.connect(
                this.context.cyberEnte().getMainSpawn(), this.context.core().getNetwork());
        return lobby;
    }

    private LobbyClerks clerks() {
        CyberEnteCore core = this.context.core();
        Features features = this.context.features();
        return new LobbyClerks(
                this.context.logger(),
                this.context.scheduler(),
                core.getNpcs(),
                () -> core.getMoney()
                        .filter(money -> money.getSettings().bank())
                        .isPresent(),
                AuctionModule.NPC_KIND,
                () -> features.isOn(Feature.AUCTION) || features.isOn(Feature.PICKUP_ORDERS),
                BaseModule.NPC_KIND);
    }

    /**
     * The games; the Lucky Block islands are there already.
     *
     * @param station gets the places for the games
     * @param isInPack whether the players get a pack with what belongs to the games
     * @param stakes for rounds, asked once somebody plays one
     */
    GamesModule games(LobbySetup station, StationNpcs npcs, BooleanSupplier isInPack, Supplier<Stakes> stakes) {
        this.context.listen(new MinigameBorder(this.context.messages(), SpaceMode.of(this.context.core())));
        RoundsModule rounds = new RoundsModule(new RoundsModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                stakes));
        GamesModule games = new GamesModule(new GamesModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.cyberEnte().getQuickMenu(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                station.expansion(),
                npcs,
                rounds));
        LuckyLook look = new LuckyLook(isInPack);
        addWorldType(new WorldType(LuckyGenerator.TYPE, new LuckyGenerator(look), false), Feature.LUCKY_ISLANDS);
        LuckyModule.start(new LuckyModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                this.context.buildMode(),
                this.context.cyberEnte().getTravelFade(),
                games,
                look,
                isInPack,
                this.context.cyberEnte().getMainSpawn()::location));
        return games;
    }

    private void addWorldType(WorldType type, Feature feature) {
        WorldTypes types = this.context.core().getWorldTypes();
        types.register(type);
        types.offerWhile(type, this.context.features().when(feature));
    }

    /** The worlds with random recipes; returns their command from before there was {@code /game}. */
    Command recipes(GamesModule games, BooleanSupplier isInPack) {
        return new RecipesModule(new RecipesModule.Services(
                        this.context.plugin(),
                        this.context.core(),
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        this.context.cyberEnte().getTravelFade(),
                        games,
                        isInPack,
                        this.context.cyberEnte().getMainSpawn()::location))
                .command();
    }

    /** {@code /worlds} and its button in the quick menu. */
    Command management(Consumer<String> onDeleted) {
        CyberEnteCore core = this.context.core();
        Messages messages = this.context.messages();
        BooleanSupplier enabled = this.context.features().when(Feature.WORLDS);
        QuickMenu quickMenu = this.context.cyberEnte().getQuickMenu();
        WorldsMenu menu = new WorldsMenu(SpaceMenus.travel(core, messages), messages, quickMenu::open);
        quickMenu.addButton(new MenuButton(
                messages.text("menu.worlds"), WorldsCommand.PERMISSION, enabled, Material.GRASS_BLOCK, menu::open));
        return new SwitchedCommand(
                new WorldsCommand(
                        this.context.logger(),
                        core.getWorldsConfig(),
                        core.getWorldTypes(),
                        core.getPlatform(),
                        this.context.scheduler(),
                        this.context.cyberEnte().getTravelFade(),
                        onDeleted,
                        core.getCriticalWork(),
                        messages),
                enabled);
    }
}
