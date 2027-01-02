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
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.AuctionModule;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.cargo.CargoModule;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.freight.FreightModule;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.labels.ChestLabels;
import de.datenente.cyberente.space.labels.LabelSource;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.StationStorage;
import de.datenente.cyberente.space.npc.KindMarker;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPlaces;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.payments.SQLPayout;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.shop.SalesDatabase;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.stakes.StakeDatabase;
import de.datenente.cyberente.space.stakes.Stakes;
import de.datenente.cyberente.space.stationchest.StationChestModule;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageConfig;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.jspecify.annotations.Nullable;

/** Everything with coins and storages: shops, station storages, auction house, orders, races. */
final class TradeSetup {

    /** Unfinished payments of stakes are looked for this often. */
    private static final Duration STAKES_PERIOD = Duration.ofSeconds(30);

    private final SpaceContext context;
    private final Moon moon;
    private final NpcMarkers markers;
    private final PackPictures pictures;

    private @Nullable StorageModule storage;
    private @Nullable StationBases bases;
    private @Nullable Function<World, List<Block>> enderChests;
    private @Nullable LabelSource chestLabels;
    private @Nullable StationChestModule stationChest;
    private @Nullable AuctionModule auction;
    private @Nullable Stakes stakes;

    TradeSetup(SpaceContext context, Moon moon, NpcMarkers markers, PackPictures pictures) {
        this.context = context;
        this.moon = moon;
        this.markers = markers;
        this.pictures = pictures;
    }

    /** The bank and its NPCs are those of Core. */
    void bank() {
        CyberEnteCore core = this.context.core();
        this.context.listen(new KindMarker(
                core.getNpcs(),
                this.markers,
                Npcs.BANK_KIND,
                NpcMarker.BANK,
                () -> core.getMoney()
                        .filter(money -> money.getSettings().bank())
                        .isPresent()));
    }

    ShopModule shop(
            StationNpcs npcs,
            NpcPlaces places,
            LandingPads pads,
            List<PlanetStation> planets,
            BaseModule bases,
            SuitRules suits) {
        ShopModule.Services services = new ShopModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.cyberEnte().getQuickMenu(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                npcs,
                this.pictures,
                places,
                suits,
                this.context.cyberEnte().getMenuHandout());
        return new ShopModule(
                services,
                this.moon.station(),
                pads,
                planets,
                bases.directory(),
                () -> Objects.requireNonNull(this.storage).connection());
    }

    /** The storages of the stations. */
    StorageModule storage(LandingPads pads, BaseModule smallBases, PlacedThings things, StorageConfig limits) {
        Features features = this.context.features();
        StationStorage chests = new StationStorage(
                this.context.logger(),
                this.context.scheduler(),
                this.moon.station(),
                pads,
                features.when(Feature.STORAGE));
        features.onChange(Feature.STORAGE, on -> {
            if (on) chests.buildMissing();
        });
        StationBases stations =
                new StationBases(this.moon.zone(), this.context.messages(), smallBases.directory(), things);
        this.bases = stations;
        this.enderChests = chests::enderChests;
        List<Class<?>> tables = Stream.of(
                        List.<Class<?>>of(SQLPayout.class),
                        AuctionModule.ENTITIES,
                        StationChestModule.ENTITIES,
                        FreightModule.ENTITIES,
                        StakeDatabase.ENTITIES,
                        SalesDatabase.ENTITIES)
                .flatMap(List::stream)
                .toList();
        StorageModule module = new StorageModule(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                features,
                stations,
                limits,
                chests::enderChests,
                things,
                tables,
                this.pictures);
        this.storage = module;
        this.stakes = openStakes(module);
        return module;
    }

    /** After {@link #auction}. */
    LabelSource chestLabels() {
        return Objects.requireNonNull(this.chestLabels);
    }

    /** What brings items into the storages: the auction house and the pickup orders; returns {@code /auction}. */
    Command auction(VehicleModule vehicles, HeavyObjects heavyObjects) {
        StorageModule storage = Objects.requireNonNull(this.storage);
        StationBases bases = Objects.requireNonNull(this.bases);
        CyberEnteCore core = this.context.core();
        AuctionConfig config = AuctionConfig.load(this.context.folder(), this.context.logger());
        Cashier cashier = new Cashier(payouts(storage), SpaceMode.of(core)::money);
        this.stationChest = new StationChestModule(
                new StationChestModule.Services(
                        this.context.plugin(),
                        core,
                        this.context.scheduler(),
                        this.context.messages(),
                        bases,
                        this.pictures),
                storage,
                cashier,
                this.context.features().when(Feature.STATION_CHEST));
        FreightModule freight = new FreightModule(
                new FreightModule.Services(
                        this.context.plugin(),
                        core,
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        bases,
                        vehicles.freighters(),
                        this.pictures),
                storage,
                cashier,
                config.orders(),
                CargoModule.itemBytes(this.context.messages()));
        this.chestLabels = new ChestLabels(
                this.context.messages(),
                bases,
                new ChestLabels.Kinds(
                        this.context.features().when(Feature.STATION_CHEST),
                        this.context.features().when(Feature.STORAGE),
                        storage::opensStorage,
                        freight::crateOwner),
                Objects.requireNonNull(this.enderChests));
        CargoModule cargo = new CargoModule(
                new CargoModule.Services(
                        this.context.plugin(),
                        core,
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        bases,
                        vehicles.cargoShips(),
                        heavyObjects),
                storage,
                freight,
                config.maxBoxes());
        vehicles.connect(cargo.ships());
        this.auction = new AuctionModule(
                new AuctionModule.Services(
                        this.context.plugin(),
                        core,
                        this.context.cyberEnte().getQuickMenu(),
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        bases,
                        this.markers),
                storage,
                cashier,
                config.offers(),
                freight::open);
        return this.auction.command();
    }

    /** In the database of the storage. It always runs, so no stake stays in a pot while the games are switched off. */
    private Stakes openStakes(StorageModule database) {
        Cashier cashier = new Cashier(payouts(database), SpaceMode.of(this.context.core())::money);
        StakeDatabase book = new StakeDatabase(database.connection(), cashier.payouts(), Clock.systemUTC());
        Stakes all = new Stakes(book, cashier);
        this.context
                .scheduler()
                .runAsyncTimer(
                        timer -> {
                            if (book.isAvailable()) all.goOn();
                        },
                        Duration.ofSeconds(1),
                        STAKES_PERIOD);
        return all;
    }

    /** The only ones of the server, for races and rounds; there once the {@link #storage} is. */
    Stakes stakes() {
        return Objects.requireNonNull(this.stakes);
    }

    RaceModule races(VehicleModule cars, GamesModule games, BooleanSupplier isInPack) {
        CyberEnteCore core = this.context.core();
        CyberEnteServices cyberEnte = this.context.cyberEnte();
        StorageModule database = Objects.requireNonNull(this.storage);
        return new RaceModule(
                new RaceModule.Services(
                        this.context.plugin(),
                        core,
                        games,
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        this.context.buildMode(),
                        cyberEnte.getTravelFade(),
                        isInPack,
                        cyberEnte.getMainSpawn()::location),
                stakes(),
                new Cashier(payouts(database), SpaceMode.of(core)::money),
                cars.lentCars());
    }

    /** In the database of the storage, under the key of the bank. */
    private Payouts payouts(StorageModule storage) {
        return new Payouts(
                storage.connection(),
                storage.server(),
                this.context.core().getCoreConfig().getDataScopes().key(DataKind.BANK));
    }

    void closeStationChest() {
        if (this.stationChest != null) this.stationChest.close();
    }

    void closeAuction() {
        if (this.auction != null) this.auction.close();
    }

    void closeStorage() {
        if (this.storage != null) this.storage.close();
    }
}
