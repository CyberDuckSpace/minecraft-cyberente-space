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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.storage.StationBases;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;

/** How cargo boxes are described. */
final class BoxTexts {

    private final Messages messages;
    private final StationBases bases;

    BoxTexts(Messages messages, StationBases bases) {
        this.messages = messages;
        this.bases = bases;
    }

    /** The key of the message that says why something did not work. */
    static String refusal(Result result) {
        return switch (result) {
            case TOO_MANY -> "cargo.too-many";
            case NOT_EMPTY -> "cargo.not-empty";
            case IN_USE -> "cargo.in-use";
            case SEALED -> "cargo.sealed";
            case FULL -> "cargo.ship-full";
            default -> "cargo.gone";
        };
    }

    Component name(BoxSize size) {
        return this.messages.text(BoxItem.nameKey(size));
    }

    Component stacks(CargoBox box) {
        return this.messages.text("cargo.menu.stacks", box.stacks(), box.size().slots());
    }

    /** Size and content, and the station it goes to. */
    Component entry(CargoBox box) {
        String target = box.order() != null ? box.order().base() : box.target();
        if (target == null) {
            return this.messages.text(
                    "cargo.list.entry",
                    name(box.size()),
                    box.stacks(),
                    box.size().slots());
        }
        return this.messages.text(
                "cargo.list.entry-target",
                name(box.size()),
                box.stacks(),
                box.size().slots(),
                this.bases.find(target).name());
    }

    /** Where it is right now. */
    Component place(CargoBox box) {
        if (!box.isStanding()) return this.messages.text("cargo.list.aboard");
        BoxPlace place = box.place();
        Location found = place.find();
        String world = found == null ? place.world() : found.getWorld().getName();
        return this.messages.text("crate.place", world, place.blockX(), place.blockY(), place.blockZ());
    }
}
