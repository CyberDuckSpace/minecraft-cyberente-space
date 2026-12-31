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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.TownSigns;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.town.missions.TownMissions;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.RoleActions;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Quakenburg, the town of the ducks: its place in the world, its residents and what they offer. */
final class TownSetup {

    private final SpaceContext context;
    private final Towns towns = new Towns();
    private final RoleActions actions = new RoleActions();
    private final TownGoods goods;

    TownSetup(SpaceContext context) {
        this.context = context;
        BooleanSupplier selling = context.features().when(Feature.SHOP);
        BooleanSupplier enabled = context.features().when(Feature.DUCK_TOWN);
        this.goods = new TownGoods(
                context.messages(), () -> enabled.getAsBoolean() && selling.getAsBoolean() && hasMarket());
        this.goods.addTo(context.core().getExtraItems(), enabled);
    }

    private boolean hasMarket() {
        return this.towns
                .first()
                .filter(town -> !town.layout().spots(TownLayout.Kind.STALL).isEmpty())
                .isPresent();
    }

    /** The missions of the mayor and the market. */
    void trade(MissionModule missions, ShopModule shop) {
        TownMissions.Services services = new TownMissions.Services(
                this.context.plugin(), this.context.scheduler(), this.context.messages(), this.context.features());
        new TownMissions(services, missions.missions()).register(this.towns, this.actions, missions.gear());
        this.actions.before(ResidentRole.SHOP, player -> {
            if (!this.context.features().isOn(Feature.SHOP)) return false;
            shop.openMarket(player);
            return true;
        });
    }

    /** What the ducks sell. */
    TownGoods goods() {
        return this.goods;
    }

    /** The town with its road, its protection and its warp. */
    void world(List<PlanetStation> planets, StationZone zone) {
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
