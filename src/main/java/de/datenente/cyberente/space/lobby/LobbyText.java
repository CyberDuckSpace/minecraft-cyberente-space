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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.labels.WallText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

/**
 * Text flat on a wall of the lobby.
 *
 * @param key of its lines
 * @param middle on the wall, relative to the center of the lobby like {@link LobbyBlueprint}
 * @param facing to those who read it
 * @param width how much of the wall it may cover, in blocks
 * @param signs which were there up to Space 3.3
 */
record LobbyText(String key, Vector middle, BlockFace facing, double width, double height, List<OldSign> signs) {

    /** A little less than a block. */
    static final double ONE_BLOCK = 0.95;

    /** @param facing like the text that took its place */
    record OldSign(BlockPos pos, BlockFace facing) {}

    /**
     * On the wall behind a block, as high as this block.
     *
     * @param pos where the sign was
     */
    static LobbyText on(BlockPos pos, BlockFace facing, double width, String key) {
        Vector middle = new Vector(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5)
                .subtract(facing.getDirection().multiply(0.5));
        return new LobbyText(key, middle, facing, width, ONE_BLOCK, List.of(new OldSign(pos, facing)));
    }

    /** Somewhere else on the same wall. */
    LobbyText moved(double x, double y, double z) {
        return new LobbyText(
                this.key,
                this.middle.clone().add(new Vector(x, y, z)),
                this.facing,
                this.width,
                this.height,
                this.signs);
    }

    LobbyText withHeight(double height) {
        return new LobbyText(this.key, this.middle, this.facing, this.width, height, this.signs);
    }

    /** Of the display, just in front of the wall. */
    Location in(World lobby) {
        Vector front = this.facing.getDirection();
        return this.middle
                .toLocation(lobby)
                .add(0, LobbyGenerator.FLOOR_Y, 0)
                .add(front.clone().multiply(WallText.GAP))
                .setDirection(front);
    }
}
