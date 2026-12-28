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
package de.datenente.cyberente.space.moon.laser;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.TileState;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.persistence.PersistentDataType;

/** Blocks at the foot of a tower that stand for the laser on top of it: a click on them counts as one on the laser. */
public final class LaserConsole {

    private final Messages messages;

    /** How far away the laser is: x, y and z. */
    private final NamespacedKey key = SpaceKeys.of("laser_console");

    public LaserConsole(Messages messages) {
        this.messages = messages;
    }

    /** On the region of the block; signs also get their text. */
    void link(Block block, LaserPos laser) {
        if (!(block.getState() instanceof TileState state)) return;
        int[] way = {laser.x() - block.getX(), laser.y() - block.getY(), laser.z() - block.getZ()};
        state.getPersistentDataContainer().set(this.key, PersistentDataType.INTEGER_ARRAY, way);
        if (state instanceof Sign sign) write(sign);
        state.update();
    }

    private void write(Sign sign) {
        SignSide front = sign.getSide(Side.FRONT);
        List<Component> lines = this.messages.lines("laser.sign");
        for (int line = 0; line < lines.size(); line++) front.line(line, lines.get(line));
        front.setGlowingText(true);
        front.setColor(DyeColor.RED);
        sign.setWaxed(true);
    }

    /** The laser this block stands for. On the region of the block. */
    Optional<Block> laser(Block block) {
        if (!(block.getState(false) instanceof TileState state)) return Optional.empty();
        int[] way = state.getPersistentDataContainer().get(this.key, PersistentDataType.INTEGER_ARRAY);
        if (way == null) return Optional.empty();
        Block laser = block.getRelative(way[0], way[1], way[2]);
        return Bukkit.isOwnedByCurrentRegion(laser) ? Optional.of(laser) : Optional.empty();
    }
}
