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
package de.datenente.cyberente.space.suit.bench;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Only signs with the old name of the bench get the new one. */
class BenchBlockTest {

    private static final List<Component> TEXT = List.of(Component.empty(), Component.text("Upgrade-Bank"));

    private final Block bench = mock();
    private final Sign sign = mock();
    private final SignSide side = mock();

    @BeforeEach
    void build() {
        MultipleFacing faces = mock();
        Block above = mock();
        when(faces.getFaces()).thenReturn(Set.of());
        when(this.bench.getType()).thenReturn(Material.BROWN_MUSHROOM_BLOCK);
        when(this.bench.getBlockData()).thenReturn(faces);
        when(this.bench.getRelative(BlockFace.UP)).thenReturn(above);
        when(above.getState(false)).thenReturn(this.sign);
        when(this.sign.getSide(Side.FRONT)).thenReturn(this.side);
    }

    @Test
    void theOldNameIsReplaced() {
        when(this.side.lines()).thenReturn(List.of(Component.empty(), Component.text("Anzugbank")));
        BenchBlock.renameSign(this.bench, TEXT);
        verify(this.side).line(1, Component.text("Upgrade-Bank"));
        verify(this.sign).update(true, false);
    }

    @Test
    void otherTextsStay() {
        when(this.side.lines()).thenReturn(List.of(Component.text("Meine Werkbank")));
        BenchBlock.renameSign(this.bench, TEXT);
        verify(this.side, never()).line(anyInt(), any());
    }
}
