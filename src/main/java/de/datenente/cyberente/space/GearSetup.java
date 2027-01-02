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
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.SpawnProtection;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.labels.BenchLabels;
import de.datenente.cyberente.space.mining.MiningModule;
import de.datenente.cyberente.space.moon.station.BenchBuilder;
import de.datenente.cyberente.space.moon.station.MainStations;
import de.datenente.cyberente.space.moon.station.StationBench;
import de.datenente.cyberente.space.ores.OreListener;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.suit.SuitSetup;
import de.datenente.cyberente.space.suit.bench.BenchPack;
import de.datenente.cyberente.space.town.TownBench;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.upgrades.gear.GearUpgrades;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** What players wear and carry: suits, ores, mining tools, and whom weapons hit. */
final class GearSetup {

    private final SpaceContext context;
    private final Moon moon;
    private final GearUpgrades upgrades;
    private final BatterySetup battery;

    private @Nullable SuitSetup suits;
    private @Nullable BenchLabels benches;

    private final BenchPack pack = new BenchPack();

    GearSetup(SpaceContext context, Moon moon, GearUpgrades upgrades, BatterySetup battery) {
        this.context = context;
        this.moon = moon;
        this.upgrades = upgrades;
        this.battery = battery;
    }

    /** With a bench in each main station and in the workshop of Quakenburg. */
    SuitSetup suits(MainStations stations, TownModule town, Towns towns) {
        BooleanSupplier hasModules = this.context.features().when(Feature.SUIT_MODULES);
        StationBench bench =
                new StationBench(this.context.logger(), this.context.scheduler(), stations, this.pack, hasModules);
        TownBench townBench = new TownBench(
                this.context.logger(),
                this.context.scheduler(),
                new BenchBuilder(this.context.logger(), this.context.scheduler()),
                towns,
                town::blueprint,
                this.pack,
                hasModules);
        this.benches = new BenchLabels(
                this.context.messages(),
                world -> Stream.concat(bench.blocks(world).stream(), townBench.blocks(world).stream())
                        .toList(),
                hasModules);
        Runnable buildMissing = () -> {
            bench.buildMissing();
            townBench.buildMissing();
        };
        this.context.features().onChange(Feature.SUIT_MODULES, on -> {
            if (on) this.context.scheduler().runGlobal(buildMissing);
        });
        this.pack.ask(
                this.context.core().getUpdaterModule(),
                this.context.plugin().getServer().getConsoleSender(),
                buildMissing);
        this.suits = new SuitSetup(new SuitSetup.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.cyberEnte().getQuickMenu(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                this.context.ores(),
                this.pack::isAtLeast,
                this.context.cyberEnte().getVanish()::isVanished,
                this.moon.zone()::isProtected,
                this.upgrades.upgradables(),
                this.battery.power(),
                this.battery.repairs()));
        return this.suits;
    }

    /** After {@link #suits}. */
    BenchLabels benches() {
        return Objects.requireNonNull(this.benches);
    }

    /** What the resource pack of the server has. */
    BenchPack pack() {
        return this.pack;
    }

    /** The ores of the planets, and the tools that find more of them. */
    void ores() {
        registerOres(registerMining());
    }

    private MiningModule registerMining() {
        return new MiningModule(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                this.context.ores().get(PlanetOre.MOON_CRYSTAL).create(1),
                this.upgrades.miningDrill(),
                this.upgrades.miningLaser(),
                this.battery.power());
    }

    private void registerOres(MiningModule mining) {
        this.context.listen(new OreListener(this.context.ores(), mining::luck));
        this.context
                .ores()
                .forEach((ore, item) -> this.context
                        .core()
                        .getExtraItems()
                        .addPlain(ore.id(), this.context.features().when(ore.planet()), () -> item.create(1)));
    }

    /** Nobody is hit in the lobby, at the stations and within the spawn protection of the server. */
    HitRules hitRules() {
        CyberEnteCore core = this.context.core();
        return new HitRules(
                place -> this.moon.isProtected(place.getBlock()) || SpawnProtection.covers(place),
                player -> core.getParties().flatMap(parties -> parties.of(player)),
                this.context.features().when(Feature.COMBAT_GEAR),
                // Some are asked for before there are suits
                target -> this.suits == null ? 1 : this.suits.laserShare(target));
    }
}
