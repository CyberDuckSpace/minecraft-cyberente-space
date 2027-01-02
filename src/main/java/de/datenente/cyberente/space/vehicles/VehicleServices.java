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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.vehicles.backup.VehicleBackups;
import de.datenente.cyberente.space.vehicles.controls.ControlChoice;
import de.datenente.cyberente.space.vehicles.controls.VehicleBar;
import de.datenente.cyberente.space.vehicles.engine.Engine;
import de.datenente.cyberente.space.vehicles.engine.EngineSpeaker;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.owners.Owners;

/**
 * What the actions of every {@link Vehicle} need from the plugin.
 *
 * @param viewers who plays Bedrock
 * @param words what {@code /vehicle} offers
 * @param engines plays the engines, see {@link Engine}
 * @param controls who wants what on which key
 * @param bar shows drivers what is on their slots
 * @param compass where drivers go
 * @param owners who may use whose vehicle
 */
public record VehicleServices(
        CarViewers viewers,
        Messages messages,
        VehicleWords words,
        Horns horns,
        EngineSpeaker engines,
        ControlChoice controls,
        VehicleBar bar,
        WayCompass compass,
        VehicleMenus menus,
        Owners owners,
        VehicleBackups backups) {}
