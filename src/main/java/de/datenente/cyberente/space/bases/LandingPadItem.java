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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Paints a pad for one ship into the floor around the block an admin clicks, like those of the side bases. */
final class LandingPadItem implements AdminItem {

    /** So much air a ship needs over it at least. */
    private static final int FREE = 3;

    private final Messages messages;
    private final StationZone zone;
    private final PlacedThings things;
    private final BooleanSupplier isOn;

    LandingPadItem(Messages messages, StationZone zone, PlacedThings things, BooleanSupplier isOn) {
        this.messages = messages;
        this.zone = zone;
        this.things = things;
        this.isOn = isOn;
    }

    @Override
    public String id() {
        return "landing_pad";
    }

    @Override
    public Texts texts() {
        return new Texts("build.item.landing-pad", "build.item.landing-pad.info");
    }

    @Override
    public String permission() {
        return BasesCommand.ADMIN_PERMISSION;
    }

    @Override
    public boolean isHandedOut() {
        return this.isOn.getAsBoolean();
    }

    @Override
    public ItemStack create() {
        return ItemStack.of(Material.YELLOW_CONCRETE);
    }

    @Override
    public boolean onClick(Player admin, Click click) {
        if (click.isLeft()) return true;
        this.messages.send(admin, place(click.block()));
        return true;
    }

    /** @return the key of the message for the admin */
    private String place(Block middle) {
        if (this.zone.stationAt(middle).isEmpty()) return "build.no-base";
        StationCanvas canvas = new StationCanvas();
        SmallPad.addTo(canvas, 0, 0);
        Map<BlockPos, String> floor = canvas.blocks();
        if (!floor.keySet().stream().allMatch(pos -> isFree(at(middle, pos)))) return "build.pad.no-room";
        floor.forEach((pos, block) -> at(middle, pos).setBlockData(Bukkit.createBlockData(block), false));
        this.things.add(PlacedThings.Kind.LANDING_PAD, middle);
        return "build.pad.placed";
    }

    private static Block at(Block middle, BlockPos pos) {
        return middle.getRelative(pos.x(), pos.y(), pos.z());
    }

    private static boolean isFree(Block floor) {
        if (floor.getState(false) instanceof TileState) return false;
        for (int height = 1; height <= FREE; height++) {
            if (!floor.getRelative(BlockFace.UP, height).isPassable()) return false;
        }
        return true;
    }
}
