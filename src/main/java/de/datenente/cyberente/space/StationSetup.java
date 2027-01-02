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

import de.datenente.cyberente.CyberEnteServices;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.bases.TownBase;
import de.datenente.cyberente.space.bases.discovery.Discoveries;
import de.datenente.cyberente.space.bases.discovery.FoundBases;
import de.datenente.cyberente.space.bases.discovery.SQLFoundBase;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.build.PlainAdminItem;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.air.AirInventoryListener;
import de.datenente.cyberente.space.moon.air.AirItem;
import de.datenente.cyberente.space.moon.air.AirItems;
import de.datenente.cyberente.space.moon.air.AirListener;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.StationAir;
import de.datenente.cyberente.space.moon.station.StationTunnel;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.warps.StationWarps;
import de.datenente.cyberente.space.warps.WorldWarps;
import de.datenente.cyberente.space.worlds.WorldRules;
import de.datenente.cyberente.warps.Warps;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The stations: landing pads, air, bases and warps. */
final class StationSetup {

    private final SpaceContext context;
    private final Moon moon;

    StationSetup(SpaceContext context, Moon moon) {
        this.context = context;
        this.moon = moon;
    }

    LandingPads pads() {
        Features features = this.context.features();
        LandingPads pads = new LandingPads(
                this.context.logger(),
                this.context.scheduler(),
                this.moon.station(),
                features.when(Feature.STATION),
                features.when(Feature.MARS));
        pads.addRooms(this.context.rooms());
        pads.protect(this.moon.zone());
        StationTunnel tunnel =
                new StationTunnel(this.context.logger(), this.context.scheduler(), this.moon.station(), pads);
        tunnel.protect(this.moon.zone());
        registerAirGenerators(pads, tunnel);
        this.context.listen(pads);
        features.onChange(Feature.MARS, on -> {
            if (on) pads.buildMissingOnMars();
        });
        return pads;
    }

    /** The devices that give rooms their air, as items and in the stations. */
    private void registerAirGenerators(LandingPads pads, StationTunnel tunnel) {
        BooleanSupplier enabled = this.context.features().when(Feature.AIR_GENERATOR);
        Runnable changed = this.moon.air()::changed;
        AirItems items = new AirItems(this.context.messages());
        items.registerRecipes(this.context.plugin());
        this.context.listen(new SwitchedRecipe(recipe -> items.isAny(recipe.getResult()), enabled));
        for (AirItem item : items.all()) {
            this.context.core().getExtraItems().add(item.id(), enabled, () -> item.create(1));
        }
        this.context.listen(new AirInventoryListener());
        this.context.listen(new AirListener(
                items, this.context.messages(), enabled, WorldRules::isSpaceWorld, RoomAir::isComplete, changed));
        new StationAir(
                        this.context.logger(),
                        this.context.scheduler(),
                        this.moon.station(),
                        pads,
                        tunnel,
                        enabled,
                        changed)
                .start();
    }

    /** The one players make, for admins. */
    AdminItem airGeneratorItem(PlacedThings things) {
        AirItem generator = new AirItems(this.context.messages()).generator();
        return new PlainAdminItem(
                generator.id(),
                new AdminItem.Texts("build.item.air-generator", "build.item.air-generator.info"),
                BasesCommand.ADMIN_PERMISSION,
                this.context.features().when(Feature.AIR_GENERATOR),
                () -> generator.create(1),
                block -> things.add(PlacedThings.Kind.AIR_GENERATOR, block));
    }

    /** Who knows which base. It is there before them: the town has to know it as well. */
    Discoveries discoveries() {
        CyberEnteCore core = this.context.core();
        Features features = this.context.features();
        FoundBases database = new FoundBases(
                core.getDatabases().openFor(this.context.plugin(), SQLFoundBase.class),
                core.getCoreConfig().getDataScopes().key(DataKind.SPACE));
        Discoveries discoveries = new Discoveries(
                this.context.scheduler(), this.context.messages(), features.when(Feature.BASE_DISCOVERY), database);
        CyberEnteServices cyberEnte = this.context.cyberEnte();
        BooleanSupplier canWarp = cyberEnte.getFeatures().when(de.datenente.cyberente.features.Feature.WARPS);
        discoveries.warpsBy(base ->
                canWarp.getAsBoolean() && cyberEnte.getWarps().find(base).isPresent());
        this.context.listen(discoveries);
        this.context.listen(discoveries.worlds());
        features.onChange(Feature.BASE_DISCOVERY, discoveries::switched);
        return discoveries;
    }

    /** Larger main stations, side bases and broken bases out in the worlds. */
    BaseModule bases(
            LandingPads pads,
            List<PlanetStation> planets,
            WayCompass compass,
            List<TownBase> towns,
            Discoveries discoveries,
            PlacedThings things) {
        CyberEnteServices cyberEnte = this.context.cyberEnte();
        BaseModule.Services services = new BaseModule.Services(
                this.context.plugin(),
                this.context.core(),
                cyberEnte.getWarps(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                compass,
                towns,
                discoveries,
                cyberEnte.getFeatures().when(de.datenente.cyberente.features.Feature.WARPS),
                this.moon.air()::changed,
                this.context.buildMode(),
                things);
        return new BaseModule(services, this.moon.station(), pads, planets, this.moon.zone());
    }

    void warps(LandingPads pads, List<PlanetStation> planets) {
        Warps warps = this.context.cyberEnte().getWarps();
        StationWarps stations = new StationWarps(this.context.messages(), warps, this.context.features());
        stations.add(this.moon.station(), pads);
        planets.forEach(stations::add);
        SpaceMode space = SpaceMode.of(this.context.core());
        WorldWarps worlds = new WorldWarps(
                this.context.messages(),
                warps,
                this.context.features(),
                // Nobody has anything to do there without a race
                world -> stations.leadInto(world)
                        || RaceGenerator.isRaceWorld(world)
                        // A minigame has its own way in
                        || !space.hasTrade(world));
        worlds.addAll();
        this.context.listen(worlds);
    }
}
