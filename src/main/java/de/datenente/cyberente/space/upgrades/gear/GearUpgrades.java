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
package de.datenente.cyberente.space.upgrades.gear;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.combat.gear.EnergyBlade;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.guns.LaserSmg;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.mining.MiningLaser;
import de.datenente.cyberente.space.town.inventions.QuackophoneLevels;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.BladePower;
import de.datenente.cyberente.space.upgrades.Device;
import de.datenente.cyberente.space.upgrades.DeviceUpgrades;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.MiningPower;
import de.datenente.cyberente.space.upgrades.QuackPower;
import de.datenente.cyberente.space.upgrades.RiflePower;
import de.datenente.cyberente.space.upgrades.SmgPower;
import de.datenente.cyberente.space.upgrades.Strength;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.UpgradeConfig;
import de.datenente.cyberente.space.vehicles.ship.ShipItems;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.logging.Logger;

/** The levels of all {@link Device}s: what they do, and what the suit bench offers for them. */
public final class GearUpgrades {

    private final Messages messages;
    private final Features features;
    private final UpgradeConfig config;
    private final Track<GunPower> laserGun;
    private final Track<GunPower> laserSmg;
    private final Track<GunPower> laserRifle;
    private final Track<GravityPower> gravityLaser;
    private final Track<BeamBoost> tractorBeam;
    private final Track<MiningPower> miningDrill;
    private final Track<MiningPower> miningLaser;
    private final Track<BladePower> energyBlade;
    private final Track<QuackPower> quackophone;
    private final CombatConfig combat;

    /** @param combat how strong the energy blade is without levels */
    public GearUpgrades(Path dataDirectory, Logger logger, Messages messages, Features features, CombatConfig combat) {
        this.messages = messages;
        this.features = features;
        this.config = UpgradeConfig.load(dataDirectory, logger);
        this.laserGun = track(GunPower.DEVICE, GunPower::of);
        this.laserSmg = track(SmgPower.DEVICE, SmgPower::of);
        this.laserRifle = track(RiflePower.DEVICE, RiflePower::of);
        this.gravityLaser = track(GravityPower.DEVICE, GravityPower::of);
        this.tractorBeam = track(BeamBoost.DEVICE, BeamBoost::of);
        this.miningDrill = track(MiningPower.DRILL, MiningPower::of);
        this.miningLaser = track(MiningPower.LASER, MiningPower::of);
        this.energyBlade = track(BladePower.DEVICE, BladePower::of);
        this.quackophone = track(QuackPower.DEVICE, QuackPower::of);
        this.combat = combat;
    }

    private <T> Track<T> track(Device device, Function<Strength, T> strength) {
        return new Track<>(device, this.config.steps(device), this.features.when(Feature.UPGRADES), strength);
    }

    public Track<GunPower> laserGun() {
        return this.laserGun;
    }

    public Track<GunPower> laserSmg() {
        return this.laserSmg;
    }

    public Track<GunPower> laserRifle() {
        return this.laserRifle;
    }

    public Track<GravityPower> gravityLaser() {
        return this.gravityLaser;
    }

    public Track<BeamBoost> tractorBeam() {
        return this.tractorBeam;
    }

    public Track<MiningPower> miningDrill() {
        return this.miningDrill;
    }

    public Track<MiningPower> miningLaser() {
        return this.miningLaser;
    }

    public Track<QuackPower> quackophone() {
        return this.quackophone;
    }

    /** For the bench. Ships look themselves which of them have a beam at the moment. */
    public List<Upgradable> upgradables() {
        return List.of(
                upgrades(new LaserGun(this.messages), this.laserGun, this.features.when(Feature.GUNS)),
                upgrades(new LaserSmg(this.messages), this.laserSmg, this.features.when(Feature.GUNS)),
                upgrades(new LaserRifle(this.messages), this.laserRifle, this.features.when(Feature.GUNS)),
                upgrades(
                        new EnergyBlade(this.messages, this.combat, this.energyBlade),
                        this.energyBlade,
                        this.features.when(Feature.COMBAT_GEAR)),
                upgrades(new GravityLaser(this.messages), this.gravityLaser, this.features.when(Feature.GRAVITY_LASER)),
                upgrades(new ShipItems(this.messages, this.features::isOn), this.tractorBeam, () -> true),
                upgrades(new MiningDrill(this.messages), this.miningDrill, this.features.when(Feature.MINING_TOOLS)),
                upgrades(new MiningLaser(this.messages), this.miningLaser, this.features.when(Feature.MINING_TOOLS)),
                upgrades(
                        new QuackophoneLevels(this.messages), this.quackophone, this.features.when(Feature.DUCK_TOWN)));
    }

    private Upgradable upgrades(LeveledItem items, Track<?> track, BooleanSupplier usable) {
        return new DeviceUpgrades(this.messages, items, track, usable);
    }
}
