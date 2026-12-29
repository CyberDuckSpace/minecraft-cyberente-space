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
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.LevelUpgrade;
import de.datenente.cyberente.space.upgrades.LevelUpgrade.Label;
import de.datenente.cyberente.space.upgrades.Numbers;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.UpgradeConfig;
import de.datenente.cyberente.space.vehicles.ShipItems;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

/** The levels of laser gun, gravity laser and tractor beams: what they do, and what the suit bench offers for them. */
public final class GearUpgrades {

    private static final double DAMAGE_PER_HEART = 2;
    private static final double TICKS_PER_SECOND = 20;
    private static final double PERCENT = 100;

    // The ids are saved in kits
    private static final Label GUN = new Label("laser_gun", "upgrade.laser-gun.name", Material.BLAZE_POWDER);
    private static final Label GRAVITY = new Label("gravity_laser", "upgrade.gravity-laser.name", Material.WIND_CHARGE);
    private static final Label BEAM = new Label("tractor_beam", "upgrade.tractor-beam.name", Material.BEACON);

    private final Messages messages;
    private final Features features;
    private final Track<GunPower> laserGun;
    private final Track<GravityPower> gravityLaser;
    private final Track<BeamBoost> tractorBeam;

    public GearUpgrades(Path dataDirectory, Logger logger, Messages messages, Features features) {
        UpgradeConfig config = UpgradeConfig.load(dataDirectory, logger);
        BooleanSupplier enabled = features.when(Feature.UPGRADES);
        this.messages = messages;
        this.features = features;
        this.laserGun = new Track<>(config.laserGun(), enabled);
        this.gravityLaser = new Track<>(config.gravityLaser(), enabled);
        this.tractorBeam = new Track<>(config.tractorBeam(), enabled);
    }

    public Track<GunPower> laserGun() {
        return this.laserGun;
    }

    public Track<GravityPower> gravityLaser() {
        return this.gravityLaser;
    }

    public Track<BeamBoost> tractorBeam() {
        return this.tractorBeam;
    }

    /** For the bench. Ships look themselves which of them have a beam at the moment. */
    public List<Upgradable> upgradables() {
        return List.of(
                new LevelUpgrade<>(
                        GUN, new LaserGun(this.messages), this.laserGun, this.features.when(Feature.GUNS), this::text),
                new LevelUpgrade<>(
                        GRAVITY,
                        new GravityLaser(this.messages),
                        this.gravityLaser,
                        this.features.when(Feature.GRAVITY_LASER),
                        this::text),
                new LevelUpgrade<>(
                        BEAM,
                        new ShipItems(this.messages, this.features::isOn),
                        this.tractorBeam,
                        () -> true,
                        this::text));
    }

    // region Texts
    private Component text(GunPower power) {
        return this.messages.text(
                "upgrade.laser-gun.effect",
                Numbers.text(power.damage() / DAMAGE_PER_HEART),
                Numbers.text(power.range()),
                Numbers.text(power.pause() / TICKS_PER_SECOND));
    }

    private Component text(GravityPower power) {
        return this.messages.text(
                "upgrade.gravity-laser.effect",
                Numbers.text(power.reach()),
                Numbers.text((power.speed() - 1) * PERCENT),
                Numbers.text(power.size()),
                Numbers.text(power.lasers()));
    }

    private Component text(BeamBoost boost) {
        return this.messages.text(
                "upgrade.tractor-beam.effect",
                Numbers.text(boost.reach()),
                Numbers.text(boost.lift() * TICKS_PER_SECOND),
                boost.moreTargets());
    }
    // endregion
}
