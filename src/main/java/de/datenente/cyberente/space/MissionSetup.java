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

import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.combat.gear.CombatGear;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.gravity.GravityModule;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.guards.GuardBodies;
import de.datenente.cyberente.space.guns.GunModule;
import de.datenente.cyberente.space.life.LifeModule;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPlaces;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.upgrades.gear.GearUpgrades;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The missions with their tools and weapons, and the life on the planets. */
final class MissionSetup {

    private final SpaceContext context;
    private final Moon moon;
    private final GearSetup gear;
    private final DevicePower battery;

    /** For what else is too heavy than the cargo of missions. */
    private @Nullable HeavyObjects heavyObjects;

    MissionSetup(SpaceContext context, Moon moon, GearSetup gear, DevicePower battery) {
        this.context = context;
        this.moon = moon;
        this.gear = gear;
        this.battery = battery;
    }

    MissionModule missions(
            LandingPads pads,
            List<PlanetStation> planets,
            BaseModule bases,
            WayCompass compass,
            ToolShop tools,
            CombatConfig combat,
            GearUpgrades upgrades,
            VehicleModule vehicles,
            TownGoods goods,
            NpcMarkers markers,
            NpcPlaces npcs,
            RewardStorage storage,
            GuardBodies guards) {
        Predicate<Block> isProtected = block -> this.moon.isProtected(block);
        HitRules rules = this.gear.hitRules();
        GravityModule gravity = new GravityModule(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                rules,
                upgrades.gravityLaser(),
                this.battery);
        this.heavyObjects = gravity.objects();
        ItemStack crystal = this.context.ores().get(PlanetOre.MOON_CRYSTAL).create(1);
        GunModule guns = new GunModule(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                rules,
                new GunModule.Tracks(upgrades.laserGun(), upgrades.laserSmg(), upgrades.laserRifle()),
                crystal,
                this.battery,
                this.gear.pack()::isAtLeast);
        CombatGear gear = new CombatGear(
                this.context.plugin(),
                this.context.core(),
                this.context.messages(),
                this.context.features(),
                combat,
                crystal,
                this.battery);
        return new MissionModule(
                new MissionModule.Services(
                        this.context.plugin(),
                        this.context.core(),
                        this.context.scheduler(),
                        this.context.messages(),
                        this.context.features(),
                        compass,
                        items(goods),
                        rules,
                        markers,
                        npcs,
                        guards),
                new MissionModule.Planets(
                        this.moon.station(),
                        pads,
                        planets,
                        bases.directory(),
                        this.context.rooms(),
                        this.moon.cows(),
                        this.moon.meteoroids()),
                new MissionModule.Heavy(gravity.laser(), gravity.objects(), vehicles.freighters(), isProtected),
                run -> Stream.of(guns.lend(run), gear.lend(run))
                        .flatMap(List::stream)
                        .toList(),
                tools,
                storage);
    }

    private Map<String, MissionItem> items(TownGoods goods) {
        Map<String, MissionItem> items = goods.forMissions();
        this.context.ores().forEach((ore, item) -> items.put(OreItem.keyOf(ore), item));
        return items;
    }

    /** Monsters and animals of Mars, monsters and showers of meteoroids on the this.moon. */
    void life(MissionBoard board) {
        LifeModule.Services services = new LifeModule.Services(
                this.context.plugin(),
                this.context.core(),
                this.context.scheduler(),
                this.context.messages(),
                this.context.features(),
                this.moon.zone(),
                this.gear.hitRules(),
                board);
        new LifeModule(services, this.moon.life(), this.moon.meteoroids());
    }

    HeavyObjects heavyObjects() {
        return Objects.requireNonNull(this.heavyObjects);
    }
}
