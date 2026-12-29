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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LobbyArrivalTest {

    /** One column of blocks, air where nothing is set. */
    private final Map<Integer, Material> column = new HashMap<>();

    private final World world = mock(World.class);

    @BeforeEach
    void setUp() {
        when(this.world.getMinHeight()).thenReturn(-64);
        when(this.world.getBlockAt(any(Location.class)))
                .thenAnswer(call -> block(call.<Location>getArgument(0).getBlockY()));
        when(this.world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(call -> block(call.getArgument(1)));
    }

    private Block block(int y) {
        Block block = mock(Block.class);
        Material type = this.column.getOrDefault(y, Material.AIR);
        when(block.getY()).thenReturn(y);
        when(block.getType()).thenReturn(type);
        when(block.isLiquid()).thenReturn(type == Material.WATER || type == Material.LAVA);
        when(block.isPassable()).thenReturn(type != Material.STONE);
        when(block.getRelative(BlockFace.DOWN)).thenAnswer(call -> block(y - 1));
        return block;
    }

    private Location place(double y) {
        return new Location(this.world, 0.5, y, 0.5, 90, 10);
    }

    @Test
    void whoStoodSomewhereGoesBackExactlyThere() {
        this.column.put(69, Material.STONE);
        assertEquals(place(70.5), LobbyArrival.ground(place(70.5)).orElseThrow());
    }

    @Test
    void whoWasFlyingGoesToTheGroundBelow() {
        this.column.put(63, Material.STONE);
        assertEquals(place(64), LobbyArrival.ground(place(120.3)).orElseThrow());
    }

    @Test
    void waterIsFineButLavaAndTheVoidAreNot() {
        this.column.put(62, Material.WATER);
        assertEquals(place(62), LobbyArrival.ground(place(80)).orElseThrow());
        this.column.put(62, Material.LAVA);
        assertTrue(LobbyArrival.ground(place(80)).isEmpty());
        this.column.clear();
        assertTrue(LobbyArrival.ground(place(80)).isEmpty());
    }

    @Test
    void theGreetingNamesTheCommandAndWhereItLeads() {
        when(this.world.getName()).thenReturn("farm");
        Location place = new Location(this.world, 120.7, 90, -44.2);
        assertEquals("/return bringt dich zurück: farm (X 120, Z -45)", secondLine(place, mock(World.class)));
        assertEquals("/return bringt dich zurück: Hauptwelt (X 120, Z -45)", secondLine(place, this.world));
        when(this.world.getGenerator()).thenReturn(new MoonGenerator());
        assertEquals("/return bringt dich zurück: Mond (X 120, Z -45)", secondLine(place, this.world));
    }

    private static String secondLine(Location place, World mainWorld) {
        Component text = LobbyArrival.wayBack(TestMessages.bundled(), place, mainWorld);
        return TestMessages.plain(text).split("\n")[1];
    }
}
