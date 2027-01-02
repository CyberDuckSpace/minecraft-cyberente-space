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

import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.battery.Batteries;
import de.datenente.cyberente.space.battery.BatteryConfig;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.ChargeText;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.battery.charging.ChargingPadListener;
import de.datenente.cyberente.space.battery.charging.EnergyCell;
import de.datenente.cyberente.space.battery.charging.EnergyCellListener;
import de.datenente.cyberente.space.battery.charging.PadCharger;
import de.datenente.cyberente.space.battery.gear.BatteryRound;
import de.datenente.cyberente.space.battery.gear.DeviceGuard;
import de.datenente.cyberente.space.battery.gear.Devices;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.PlainAdminItem;
import de.datenente.cyberente.space.defense.LaserBattery;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.moon.station.MainStations;
import de.datenente.cyberente.space.moon.station.PadBuilder;
import de.datenente.cyberente.space.moon.station.StationPads;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.TownPad;
import de.datenente.cyberente.space.town.Towns;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Battery and wear of weapons, mining tools and jetpack, and what charges and repairs them. */
final class BatterySetup {

    private final SpaceContext context;
    private final BooleanSupplier enabled;
    private final BatteryConfig config;
    private final Devices devices;
    private final ChargeText text;
    private final ChargeLook look;
    private final Batteries batteries;

    BatterySetup(SpaceContext context) {
        this.context = context;
        Messages messages = context.messages();
        this.enabled = context.features().when(Feature.BATTERY);
        this.config = BatteryConfig.load(context.folder(), context.logger());
        this.text = new ChargeText(messages, this.config.warnBelow());
        this.look = new ChargeLook(this.text);
        this.devices = new Devices(messages);
        this.batteries = new Batteries(this.config, messages, this.text, this.look, this.enabled);
        context.listen(this.batteries);
        context.listen(new DeviceGuard(this.devices, messages, this.enabled));
        startRound();
        registerItems();
    }

    private void startRound() {
        PadCharger pads = new PadCharger(
                this.devices,
                this.look,
                this.text,
                this.context.messages(),
                this.context.cyberEnte().getVanish()::isVanished,
                this.config.padSeconds());
        BatteryRound round = new BatteryRound(this.context.scheduler(), this.devices, this.look, this.enabled, pads);
        this.context.listen(round);
        this.context.features().onChange(Feature.BATTERY, on -> round.lookAtAll());
        round.start();
    }

    /** Pad and cell. */
    private void registerItems() {
        Messages messages = this.context.messages();
        this.context.listen(new ChargingPadListener(messages));
        this.context.listen(new EnergyCellListener(
                this.devices,
                this.look,
                messages,
                this.context.core().getBedrockPlayers(),
                this.enabled,
                this.config.cellPercent()));
        // The game has recipes for what cells and paid repairs are made of
        this.context.listen(new CraftingGuard(
                List.of(EnergyCell::is, item -> Repairs.paid(item).isPresent())));
        EnergyCell.registerRecipes(
                this.context.plugin(),
                messages,
                this.context.ores().get(PlanetOre.MOON_CRYSTAL).create(1));
        this.context.listen(new SwitchedRecipe(
                recipe -> EnergyCell.is(recipe.getResult()) || ChargingPad.isItem(recipe.getResult()), this.enabled));
        this.context.core().getExtraItems().add(EnergyCell.ID, this.enabled, () -> EnergyCell.item(messages));
        this.context.core().getExtraItems().add(ChargingPad.ID, this.enabled, () -> ChargingPad.item(messages));
    }

    /** The pad for admins. */
    AdminItem adminItem() {
        return new PlainAdminItem(
                ChargingPad.ID,
                new AdminItem.Texts("build.item.charging-pad", "build.item.charging-pad.info"),
                BasesCommand.ADMIN_PERMISSION,
                this.enabled,
                () -> ChargingPad.item(this.context.messages()),
                block -> {});
    }

    /** A charging pad in each main station; the lobby has its own. */
    void stations(MainStations stations) {
        whenSwitchedOn(new StationPads(padBuilder(), stations, this.enabled)::buildMissing);
    }

    /** One in front of the workshop. The side bases have their own, see {@code BasePads}. */
    void town(TownModule town, Towns towns) {
        whenSwitchedOn(new TownPad(padBuilder(), towns, town::blueprint, this.enabled)::buildMissing);
    }

    private PadBuilder padBuilder() {
        return new PadBuilder(this.context.logger(), this.context.scheduler());
    }

    /** @param build runs on the global region */
    private void whenSwitchedOn(Runnable build) {
        this.context.features().onChange(Feature.BATTERY, on -> {
            if (on) this.context.scheduler().runGlobal(build);
        });
    }

    /** For the devices. */
    DevicePower power() {
        return this.batteries;
    }

    /** For the lasers of players. */
    LaserBattery lasers() {
        return new LaserBattery(this.enabled, this.config.laserShots(), this.config.cellPercent());
    }

    /** For the bench. */
    Repairs repairs() {
        return new Repairs(this.devices, this.config, this.look, this.context.messages(), this.enabled);
    }
}
