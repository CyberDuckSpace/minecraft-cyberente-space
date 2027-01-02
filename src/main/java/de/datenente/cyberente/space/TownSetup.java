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
import de.datenente.cyberente.space.bases.BaseActions;
import de.datenente.cyberente.space.bases.BaseExtra;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.race.run.RaceServices;
import de.datenente.cyberente.space.race.times.RaceTimes;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.suit.SuitSetup;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.TownRefit;
import de.datenente.cyberente.space.town.TownSigns;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.town.cable.CableCars;
import de.datenente.cyberente.space.town.clicker.QuackClicker;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.town.guide.GuideModule;
import de.datenente.cyberente.space.town.guide.TownCommand;
import de.datenente.cyberente.space.town.inventions.InventionModule;
import de.datenente.cyberente.space.town.inventions.InventionRules;
import de.datenente.cyberente.space.town.missions.RaceWork;
import de.datenente.cyberente.space.town.missions.TownMissions;
import de.datenente.cyberente.space.town.pond.PondRaces;
import de.datenente.cyberente.space.town.pond.PondViews;
import de.datenente.cyberente.space.town.residents.BankCounter;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.town.residents.LostDuck;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.Residents;
import de.datenente.cyberente.space.town.residents.RoleActions;
import de.datenente.cyberente.space.town.times.PondBoard;
import de.datenente.cyberente.space.town.times.PondTimes;
import de.datenente.cyberente.space.town.workshop.WorkshopModule;
import de.datenente.cyberente.space.upgrades.QuackPower;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Quakenburg, the town of the ducks: its place in the world, its residents and what they offer. */
final class TownSetup {

    private final SpaceContext context;
    private final Towns towns = new Towns();
    private final RoleActions actions = new RoleActions();
    private final TownGoods goods;
    private final TownFixtures fixtures;
    private @Nullable InventionModule inventions;
    private @Nullable PondViews boatViews;

    private @Nullable Ducks ducks;

    TownSetup(SpaceContext context) {
        this.context = context;
        this.fixtures = new TownFixtures(context.scheduler());
        context.listen(this.fixtures);
        BooleanSupplier selling = context.features().when(Feature.SHOP);
        BooleanSupplier enabled = context.features().when(Feature.DUCK_TOWN);
        this.goods = new TownGoods(
                context.messages(), () -> enabled.getAsBoolean() && selling.getAsBoolean() && hasMarket());
        this.goods.addTo(context.core().getExtraItems(), enabled);
        this.goods.listeners().forEach(context::listen);
    }

    private boolean hasMarket() {
        return this.towns
                .first()
                .filter(town -> !town.layout().spots(TownLayout.Kind.STALL).isEmpty())
                .isPresent();
    }

    /** The missions of the mayor and the market. */
    void trade(MissionModule missions, ShopModule shop, PondTimes times, RaceModule races, LentCars cars) {
        TownMissions.Services services = new TownMissions.Services(
                this.context.plugin(), this.context.scheduler(), this.context.messages(), this.context.features());
        new TownMissions(
                        services,
                        missions.missions(),
                        new RaceWork.Boats(
                                cars,
                                Objects.requireNonNull(this.boatViews),
                                times,
                                races.shared().drivers()::isRacing))
                .register(this.towns, this.actions, missions.gear());
        this.actions.before(ResidentRole.SHOP, player -> {
            if (!this.context.features().isOn(Feature.SHOP)) return false;
            shop.openMarket(player);
            return true;
        });
    }

    /** The cable car over the pond, also in towns from before there was one. It stops with {@link CableCars#close}. */
    CableCars cableCars(NpcViewers viewers) {
        BooleanSupplier enabled = this.context.features().when(Feature.DUCK_TOWN);
        CableCars cars = new CableCars(new CableCars.Services(
                this.context.core().getPlatform().isFolia(),
                this.context.plugin(),
                this.context.scheduler(),
                this.context.messages(),
                this.fixtures,
                viewers.bedrock(),
                viewers.hidden(),
                enabled));
        TownRefit refit = new TownRefit(
                this.context.logger(),
                this.context.scheduler(),
                this.context.messages(),
                this.towns,
                enabled,
                cars::open);
        this.context.features().onChange(Feature.DUCK_TOWN, on -> {
            if (on) this.context.scheduler().runGlobal(refit::buildMissing);
        });
        cars.start();
        return cars;
    }

    /** The best times of the race on the pond, with their board. */
    PondTimes times(RaceTimes times) {
        PondTimes pond = new PondTimes(this.context.scheduler(), this.context.messages(), times);
        PondBoard board = new PondBoard(
                this.context.scheduler(),
                this.fixtures,
                pond,
                this.context.features().when(Feature.DUCK_TOWN));
        this.towns.onReady(board::putInto);
        board.start();
        return pond;
    }

    /**
     * The races with duck boats. The harbour master lets players in, too.
     *
     * @param races of the cars, which share their waiting rooms and stakes
     */
    PondRaces ponds(RaceServices races, PondTimes times, NpcViewers viewers) {
        CyberEnteCore core = this.context.core();
        this.boatViews = new PondViews(
                this.context.plugin(), this.context.scheduler(), this.context.messages(), viewers.bedrock());
        PondRaces ponds = new PondRaces(new PondRaces.Services(
                races,
                core.getMenus(),
                SpaceMode.of(core),
                player -> core.getParties().flatMap(parties -> parties.of(player)),
                this.towns,
                times,
                this.boatViews,
                this.context.features().when(Feature.DUCK_TOWN)));
        this.context.listen(ponds.listener());
        ponds.start();
        this.context.features().onChange(Feature.DUCK_TOWN, on -> {
            if (!on) ponds.close();
        });
        return ponds;
    }

    /** The large biscuit at the pond. */
    void clicker(NpcViewers viewers) {
        QuackClicker clicker = new QuackClicker(
                this.context.plugin(),
                this.context.scheduler(),
                this.context.messages(),
                this.fixtures,
                viewers,
                this.context.features().when(Feature.DUCK_TOWN));
        this.context.listen(clicker);
        this.towns.onReady(clicker::putInto);
        clicker.start();
    }

    /** {@code /town}, which means the same as {@code /bases quakenburg}. */
    Command command(BaseActions bases, BaseExtra extra) {
        return new SwitchedCommand(
                new TownCommand(this.context.messages(), bases, extra),
                this.context.features().when(Feature.DUCK_TOWN));
    }

    /** What the ducks sell. */
    TownGoods goods() {
        return this.goods;
    }

    /** The town with its road, its protection and its warp. */
    TownModule world(List<PlanetStation> planets, StationZone zone) {
        PlanetStation earth = planets.stream()
                .filter(station -> station.planet() == Planet.EARTH)
                .findFirst()
                .orElseThrow();
        TownModule town = new TownModule(
                this.context.logger(),
                this.context.scheduler(),
                this.context.features(),
                earth,
                zone,
                this.towns,
                new TownSigns(this.context.messages()));
        town.addWarp(this.context.cyberEnte().getWarps(), this.context.messages());
        this.context.listen(town);
        town.start();
        return town;
    }

    /**
     * The ducks and Fridolin's tour, and what the inventions do.
     *
     * @param cars in which ducklings have a place
     * @param hasModels whether the resource pack has the inventions
     * @param quackPower what the levels of the quackophone bring
     * @return what Fridolin adds to the menu of the town
     */
    BaseExtra residents(
            NpcViewers viewers,
            PondRaces ponds,
            CableCars cars,
            BooleanSupplier hasModels,
            Track<QuackPower> quackPower) {
        // After the parcels of the missions
        this.actions.before(ResidentRole.HARBOUR, player -> {
            ponds.open(player);
            return true;
        });
        this.actions.before(ResidentRole.BANK, new BankCounter(this.context.core())::open);
        BooleanSupplier enabled = this.context.features().when(Feature.DUCK_TOWN);
        Ducks ducks = new Ducks(
                this.context.plugin(),
                this.context.scheduler(),
                viewers,
                this.context.core().getBedrockPacks());
        DuckSpeech speech = new DuckSpeech(this.context.messages());
        Residents residents = new Residents(ducks, this.actions, speech, enabled);
        GuideModule guide = new GuideModule(
                new GuideModule.Services(
                        ducks,
                        residents,
                        this.actions,
                        this.context.messages(),
                        speech,
                        this.context.core().getMenus(),
                        this.context.core().getSettingStore(),
                        viewers,
                        this.towns::in,
                        ponds),
                enabled);
        this.context.listen(ducks);
        this.ducks = ducks;
        this.inventions = inventions(ducks, viewers, hasModels, cars::companionPlace, quackPower);
        this.context.listen(residents);
        this.context.listen(guide.visitors());
        this.towns.onReady(residents::moveInto);
        residents.start();
        guide.start();
        return guide.extra();
    }

    /** One that only this player sees, after {@link #residents}. On the region of the place. */
    Runnable hideDuck(Player seeker, Location place, Runnable onFound) {
        return LostDuck.hide(Objects.requireNonNull(this.ducks), seeker, place, player -> onFound.run());
    }

    private InventionModule inventions(
            Ducks ducks,
            NpcViewers viewers,
            BooleanSupplier hasModels,
            Function<Player, Optional<Location>> rides,
            Track<QuackPower> quackPower) {
        InventionModule module = new InventionModule(
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                ducks,
                new InventionRules(this.context.features().when(Feature.DUCK_TOWN), viewers.hidden()),
                hasModels,
                rides,
                quackPower);
        module.listeners().forEach(this.context::listen);
        return module;
    }

    /** What Professor Zahnrad does for players. After {@link #trade}: his parcels come first. */
    void workshop(SuitSetup suits, VehicleModule vehicles) {
        WorkshopModule workshop = new WorkshopModule(
                new WorkshopModule.Services(
                        this.context.core(),
                        this.context.logger(),
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features()),
                new WorkshopModule.Offers(
                        suits::openBench,
                        suits::openRepairs,
                        vehicles.paint(),
                        this.goods,
                        Objects.requireNonNull(this.inventions).items()));
        workshop.listeners().forEach(this.context::listen);
        this.actions.before(ResidentRole.WORKSHOP, workshop::visit);
    }

    /** Where the town is, for everything that happens there. */
    Towns towns() {
        return this.towns;
    }

    /** What the ducks do for players. */
    RoleActions actions() {
        return this.actions;
    }
}
