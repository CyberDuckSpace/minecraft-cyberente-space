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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Only the signs that every bench had go. */
class BenchBlockTest {

    private final Block bench = mock();
    private final Block above = mock();
    private final SignSide side = mock();

    @BeforeEach
    void build() {
        Sign sign = mock();
        when(this.bench.getRelative(BlockFace.UP)).thenReturn(this.above);
        when(this.above.getType()).thenReturn(Material.OAK_SIGN);
        when(this.above.getState(false)).thenReturn(sign);
        when(sign.getSide(Side.FRONT)).thenReturn(this.side);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Anzugbank", "Upgrade-Bank"})
    void oursGoes(String name) {
        when(this.side.lines()).thenReturn(List.of(Component.empty(), Component.text(name)));
        BenchBlock.removeSign(this.bench);
        verify(this.above).setType(Material.AIR, false);
    }

    @Test
    void otherTextsStay() {
        when(this.side.lines()).thenReturn(List.of(Component.text("Meine Werkbank")));
        BenchBlock.removeSign(this.bench);
        verify(this.above, never()).setType(any(), anyBoolean());
    }
}
