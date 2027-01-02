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
package de.datenente.cyberente.space.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.waiting.PlayerData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StorageChestsTest {

    private static final StationBase MOON = new StationBase("minecraft:moon", Component.text("Mondstation"));
    private static final StationBase MARS = new StationBase("minecraft:mars", Component.text("Marsstation"));

    private final StationBases bases = mock();
    private final StorageChests chests = new StorageChests(this.bases);
    private final ChestGuard guard = new ChestGuard(this.bases, this.chests);
    private final ChestAdmin admin = new ChestAdmin(TestMessages.bundled(), this.bases, this.chests);
    private final Player player = mock();
    private final Inventory content = mock();
    private final Block chest = chest(Material.CHEST);
    private final List<String> told = new ArrayList<>();

    @BeforeEach
    void prepare() {
        when(this.content.isEmpty()).thenReturn(true);
        when(this.bases.at(any())).thenReturn(Optional.of(MOON));
        when(this.bases.find(MARS.id())).thenReturn(MARS);
        when(this.bases.named(any(), any())).thenReturn(Optional.empty());
        when(this.bases.named("mars", null)).thenReturn(Optional.of(MARS));
        when(this.bases.named("moon", null)).thenReturn(Optional.of(MOON));
        when(this.player.getTargetBlockExact(anyInt())).thenReturn(this.chest);
        doAnswer(call -> this.told.add(
                        PlainTextComponentSerializer.plainText().serialize(call.getArgument(0, Component.class))))
                .when(this.player)
                .sendMessage(any(Component.class));
    }

    private Block chest(Material type) {
        PersistentDataContainer data = PlayerData.container(new HashMap<>());
        Chest state = mock();
        when(state.getPersistentDataContainer()).thenReturn(data);
        when(state.getInventory()).thenReturn(this.content);
        Block block = mock();
        when(block.getType()).thenReturn(type);
        when(block.getState()).thenReturn(state);
        when(block.getState(false)).thenReturn(state);
        return block;
    }

    private void types(String... words) {
        this.admin.run(this.player, List.of(words));
    }

    private void isTold(String part) {
        assertTrue(this.told.getLast().contains(part), this.told.toString());
    }

    @Test
    void onlyAssignedChestsOpenAStorage() {
        assertTrue(this.chests.baseOf(this.chest).isEmpty());
        this.chests.assignHere(this.chest);
        assertEquals(Optional.of(MOON), this.chests.baseOf(this.chest));
        Block trapped = chest(Material.TRAPPED_CHEST);
        this.chests.assignHere(trapped);
        assertFalse(this.chests.isAssigned(trapped), "that one is for everybody");
    }

    /** Another base can be around it later, and its storage must not open then. */
    @Test
    void aChestInABaseThatCanBeDeletedNamesIt() {
        StationBase own = new StationBase("minecraft:moon/own_hafen", Component.text("Hafen"));
        when(this.bases.at(any())).thenReturn(Optional.of(own));
        when(this.bases.find(own.id())).thenReturn(own);
        when(this.bases.canBeDeleted(own)).thenReturn(true);
        this.chests.assign(this.chest, own);
        when(this.bases.at(any())).thenReturn(Optional.of(MOON));
        assertEquals(Optional.of(own), this.chests.baseOf(this.chest));
    }

    @Test
    void anAdminAssignsAndReleasesAChest() {
        types("chest", "assign", "mars");
        assertEquals(Optional.of(MARS), this.chests.baseOf(this.chest));
        isTold("Marsstation");
        types("chest", "release");
        assertTrue(this.chests.baseOf(this.chest).isEmpty());
        types("chest", "release");
        isTold("schon eine normale Kiste");
    }

    @Test
    void aFullChestAndAnUnknownBaseChangeNothing() {
        types("chest", "assign", "nowhere");
        isTold("nowhere");
        when(this.content.isEmpty()).thenReturn(false);
        types("chest", "assign", "moon");
        isTold("zuerst leer");
        when(this.player.getTargetBlockExact(anyInt())).thenReturn(null);
        types("chest", "assign", "moon");
        isTold("Schau dabei eine Kiste");
        types("chest");
        isTold("/bases admin chest assign <base>");
        assertFalse(this.chests.isAssigned(this.chest));
    }

    private boolean isBroken() {
        BlockBreakEvent event = new BlockBreakEvent(this.chest, this.player);
        this.guard.onBreak(event);
        return !event.isCancelled();
    }

    @Test
    void playersCannotBreakThemButAdminsCan() {
        assertTrue(isBroken(), "an ordinary chest");
        this.chests.assignHere(this.chest);
        assertFalse(isBroken());
        when(this.bases.mayBuild(this.player)).thenReturn(true);
        assertTrue(isBroken());
    }

    @Test
    void explosionsAndHoppersLeaveThemAlone() {
        this.chests.assignHere(this.chest);
        Block other = chest(Material.CHEST);
        EntityExplodeEvent explosion = mock();
        List<Block> blocks = new ArrayList<>(List.of(this.chest, other));
        when(explosion.blockList()).thenReturn(blocks);
        this.guard.onEntityExplode(explosion);
        assertEquals(List.of(other), blocks);

        Location place = mock();
        when(place.getBlock()).thenReturn(this.chest);
        when(this.content.getLocation()).thenReturn(place);
        InventoryMoveItemEvent event = new InventoryMoveItemEvent(mock(), mock(), this.content, true);
        this.guard.onMove(event);
        assertTrue(event.isCancelled());
    }
}
