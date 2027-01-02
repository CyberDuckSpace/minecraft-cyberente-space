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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.discovery.Discoveries;
import de.datenente.cyberente.space.bases.own.AreaTool;
import de.datenente.cyberente.space.bases.own.OwnBase;
import de.datenente.cyberente.space.bases.own.OwnBaseAdmin;
import de.datenente.cyberente.space.bases.own.OwnBaseChanges;
import de.datenente.cyberente.space.bases.own.OwnBaseWarps;
import de.datenente.cyberente.space.bases.own.OwnBases;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.compass.PlaceList;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.PadBuilder;
import de.datenente.cyberente.space.moon.station.Runways;
import de.datenente.cyberente.space.moon.station.StationWings;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.npc.KindMarker;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.warps.StationWarps;
import de.datenente.cyberente.warps.Warps;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * What the bases feature adds to moon and Mars: larger main stations with a runway, side bases and broken bases. While it is switched off nothing
 * new is built and the warps are hidden; what stands there stays, except for broken bases with its protection.
 */
public final class BaseModule implements PlaceList {

    /** Word of the NPC for {@code /npc create}. */
    public static final String NPC_KIND = BaseClerk.KIND;

    /** A world that was loaded later brings its warps. */
    private static final long WARP_TICKS = 20;

    private final Services services;
    private final StationZone zone;
    private final BaseDirectory directory;
    private final KnownBases known;
    private final BaseExplorer explorer;
    private final BaseGuide guide;
    private final List<BaseAdmin> admins;
    private final List<AdminItem> adminItems;

    /**
     * What the bases need.
     *
     * @param towns what else is a base for the players
     * @param discoveries who knows which base
     * @param canWarp whether players have {@code /warp}
     * @param airChanged told when there are new rooms
     * @param things what admins have added to bases
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            Warps warps,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            WayCompass compass,
            List<TownBase> towns,
            Discoveries discoveries,
            BooleanSupplier canWarp,
            Runnable airChanged,
            BuildMode buildMode,
            PlacedThings things) {}

    public BaseModule(
            Services services, MoonStation station, LandingPads pads, List<PlanetStation> planets, StationZone zone) {
        this.services = services;
        this.zone = zone;
        Logger logger = services.plugin().getLogger();
        TaskScheduler scheduler = services.scheduler();
        Features features = services.features();
        Predicate<Planet> enabled = planet -> features.isOn(Feature.BASES) && features.isOn(planet.feature());

        BaseRegistry registry = new BaseRegistry(logger);
        listen(services, registry);
        // Always: what stands there stays protected
        zone.add(world -> Planet.of(world).stream()
                .flatMap(planet ->
                        registry.load(world).stream().filter(SmallBase::isSide).map(base -> base.building(planet))));
        Runways runways = growStations(services, station, pads, zone);
        OwnBases own = new OwnBases(logger);
        listen(services, own);
        zone.add(world -> own.load(world).stream().map(OwnBase::building));
        this.directory = new BaseDirectory(
                services.messages(), registry, station, pads, planets, runways, own, zone, services.things());
        services.compass().setHome(this.directory::mainStation);

        BaseLoot loot = new BaseLoot(logger, scheduler, SpaceMode.of(services.core())::coins);
        listen(services, loot);
        BaseBuilder builder = new BaseBuilder(
                logger,
                scheduler,
                registry,
                loot,
                zone::refresh,
                services.airChanged(),
                features.when(Feature.AIR_GENERATOR));
        BaseSites sites = new BaseSites(logger, scheduler, registry, builder, zone, enabled);
        listen(services, sites);
        sites.start();
        BooleanSupplier hasPads = features.when(Feature.BATTERY);
        new BasePads(
                        scheduler,
                        registry,
                        new PadBuilder(logger, scheduler),
                        planet -> hasPads.getAsBoolean() && enabled.test(planet))
                .start();

        BaseWarps warps = new BaseWarps(
                services.messages(), services.warps(), this.directory, registry, services.discoveries(), enabled);
        this.known = new KnownBases(this.directory, enabled, this::others, services.discoveries());
        this.explorer = new BaseExplorer(this.directory, this.known, services.towns(), services.discoveries());
        OwnBaseWarps ownWarps =
                new OwnBaseWarps(services.messages(), services.warps(), own, services.discoveries(), enabled);
        scheduler.runGlobalTimer(task -> ownWarps.refresh(), WARP_TICKS, WARP_TICKS);
        AreaTool areas = new AreaTool(services.messages(), scheduler, services.buildMode());
        this.admins = List.of(new OwnBaseAdmin(
                services.messages(),
                own,
                new OwnBaseChanges(logger, scheduler, services.messages(), own, zone, ownWarps, this.known::isTaken),
                areas));
        this.adminItems = List.of(
                areas,
                new LandingPadItem(
                        services.messages(),
                        zone,
                        services.things(),
                        () -> Stream.of(Feature.SHIPS, Feature.UFO).anyMatch(features::isOn)));
        this.guide = new BaseGuide(
                services.messages(),
                SpaceMenus.travel(services.core(), services.messages()),
                this.known,
                services.compass(),
                new BaseGuide.Travel(ShipHint.of(services.messages(), features), services.canWarp()));
        new BaseVisits(
                        scheduler,
                        services.messages(),
                        registry,
                        warps,
                        this.explorer,
                        services.discoveries(),
                        enabled,
                        services.canWarp())
                .start();
    }

    /** The main stations get wings, and a runway after that. */
    private static Runways growStations(Services services, MoonStation station, LandingPads pads, StationZone zone) {
        Logger logger = services.plugin().getLogger();
        Features features = services.features();
        StationWings wings = new StationWings(
                logger, services.scheduler(), station, pads, features.when(Feature.BASES), services.airChanged());
        wings.protect(zone);
        features.onChange(Feature.BASES, on -> {
            if (on) wings.buildMissing();
        });
        Runways runways = new Runways(logger, services.scheduler(), station, pads, wings);
        runways.protect(zone);
        return runways;
    }

    private static void listen(Services services, Listener listener) {
        services.plugin().getServer().getPluginManager().registerEvents(listener, services.plugin());
    }

    /** What is none of the {@link BaseDirectory}. */
    private List<OfficialBase> others() {
        return Stream.concat(
                        spaceStation().stream(),
                        this.services.towns().stream().flatMap(town -> town.base().get().stream()))
                .toList();
    }

    /** As long as it is switched on and its world is there. From any thread. */
    private Optional<OfficialBase> spaceStation() {
        if (!this.services.features().isOn(Feature.SPACE_STATION)) return Optional.empty();
        return LobbyHome.lobby()
                .map(world -> new OfficialBase(
                        StationWarps.SPACE_STATION,
                        this.services.messages().text("warp.space-station"),
                        OfficialBase.Kind.SPACE_STATION,
                        LobbyHome.spawn(world),
                        true));
    }

    /** The Space Station and the town are among them, so one of their switches is enough. */
    @Override
    public boolean isOn() {
        Features features = this.services.features();
        return Stream.of(Feature.BASES, Feature.SPACE_STATION, Feature.DUCK_TOWN)
                .anyMatch(features::isOn);
    }

    /** For somebody who chooses where to go: a click on a base sets the compass. */
    @Override
    public void open(Player player, Consumer<Player> back) {
        this.guide.open(player, back, (clicker, base, again) -> this.guide.show(clicker, base.id()));
    }

    /**
     * What players can do with the bases, once everything that is in them is there.
     *
     * @param extra what one of them has beyond the others
     */
    public BaseActions actions(BaseOffers offers, BaseExtra extra) {
        Messages messages = this.services.messages();
        BaseMenu menu = new BaseMenu(
                messages,
                SpaceMenus.travel(this.services.core(), messages),
                this.guide,
                new BaseFacilities(
                        messages, this.services.features(), this.zone, this.directory, offers, this.services.things()),
                new BaseMenu.Travel(this.services.warps(), this.services.canWarp()),
                extra);
        return new BaseActions(messages, this.known, this.guide, menu);
    }

    /** From now on there are NPCs that open the list. */
    public void clerk(BaseActions actions, NpcMarkers markers) {
        Npcs npcs = this.services.core().getNpcs();
        npcs.register(new BaseClerk(this.services.messages(), actions));
        listen(this.services, new KindMarker(npcs, markers, BaseClerk.KIND, NpcMarker.GUIDE, this::isOn));
    }

    /** The corners of a base and what stands on its floor. */
    public List<AdminItem> adminItems() {
        return this.adminItems;
    }

    /**
     * {@code /bases}.
     *
     * @param chests what admins do with the storages
     */
    public Command command(BaseActions actions, BaseAdmin chests) {
        List<BaseAdmin> all =
                Stream.concat(this.admins.stream(), Stream.of(chests)).toList();
        return new SwitchedCommand(new BasesCommand(actions, all, this.services.messages()), this::isOn);
    }

    /** Who knows which base. */
    public BaseSight sight() {
        return this.services.discoveries();
    }

    /** For missions that lead to bases. */
    public BaseExplorer explorer() {
        return this.explorer;
    }

    /** All protected bases, with the main stations. */
    public BaseDirectory directory() {
        return this.directory;
    }
}
