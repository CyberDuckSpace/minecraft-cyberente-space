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
package de.datenente.cyberente.space.labels;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import java.util.Collection;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.World;
import org.bukkit.block.Block;

/** The upgrade benches. Those from before had a sign, which goes as soon as the text comes. */
public final class BenchLabels implements LabelSource {

    private static final int LINES = 2;

    private final Messages messages;
    private final Function<World, Collection<Block>> places;
    private final BooleanSupplier enabled;

    /** @param places of the benches that were built */
    public BenchLabels(Messages messages, Function<World, Collection<Block>> places, BooleanSupplier enabled) {
        this.messages = messages;
        this.places = places;
        this.enabled = enabled;
    }

    @Override
    public Collection<Block> places(World world) {
        return this.places.apply(world);
    }

    @Override
    public Optional<Label> label(Block block) {
        if (!this.enabled.getAsBoolean() || !BenchBlock.isBench(block)) return Optional.empty();
        BenchBlock.removeSign(block);
        return Optional.of(
                Label.over(block.getLocation(), this.messages.text("suit.bench.label"), LINES, NpcMarker.BENCH));
    }
}
