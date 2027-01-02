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
package de.datenente.cyberente.space.trash;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.labels.Label;
import de.datenente.cyberente.space.labels.LabelSource;
import de.datenente.cyberente.space.npc.PackPictures.Picture;
import de.datenente.cyberente.updater.Version;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/** What is over a trash can, and its model. */
final class TrashLabels implements LabelSource {

    private static final Picture LOOK = new Picture("town/trash_can", Version.of(7, 2, 0), TrashCan.MATERIAL);

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.SOUTH, BlockFace.NORTH, BlockFace.EAST, BlockFace.WEST);

    /** Above the lid of the model. */
    private static final double HEIGHT = 1.45;

    private static final int LINES = 2;

    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Function<World, Collection<Block>> built;

    /** @param built where the plugin can have put some: nobody has placed them */
    TrashLabels(Messages messages, BooleanSupplier enabled, Function<World, Collection<Block>> built) {
        this.messages = messages;
        this.enabled = enabled;
        this.built = built;
    }

    @Override
    public Collection<Block> places(World world) {
        return this.built.apply(world);
    }

    @Override
    public Collection<Block> in(Chunk chunk) {
        return TrashCan.in(chunk);
    }

    @Override
    public Optional<Label> label(Block block) {
        if (!this.enabled.getAsBoolean() || !TrashCan.isCan(block)) return Optional.empty();
        Location spot = block.getLocation().add(0.5, HEIGHT, 0.5);
        return Optional.of(new Label(
                this.messages.text("trash-can.label"), LINES, null, new Label.Model(LOOK, front(block)), spot));
    }

    /** With its back to a wall. */
    private static BlockFace front(Block block) {
        return SIDES.stream()
                .filter(side -> block.getRelative(side.getOppositeFace()).isSolid())
                .findFirst()
                .orElse(BlockFace.SOUTH);
    }
}
