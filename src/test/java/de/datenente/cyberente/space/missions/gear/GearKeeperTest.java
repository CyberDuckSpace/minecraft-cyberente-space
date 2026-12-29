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
package de.datenente.cyberente.space.missions.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionTask;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GearKeeperTest {

    private static final String RUN = "run";

    private final Messages messages = mock(Messages.class);
    private final MissionBoard board = mock(MissionBoard.class);
    private Optional<Component> offer = Optional.empty();
    private final Player player = mock(Player.class);
    private final GearKeeper keeper =
            new GearKeeper(mock(TaskScheduler.class), this.messages, this.board, (who, item) -> this.offer);

    @BeforeEach
    void player() {
        when(this.player.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.board.runs(any())).thenReturn(Optional.of(Set.of(RUN)));
    }

    private static ItemStack item(@Nullable String run) {
        PersistentDataContainerView data = mock(PersistentDataContainerView.class);
        when(data.get(eq(SpaceKeys.of("mission_gear")), eq(PersistentDataType.STRING)))
                .thenReturn(run);
        ItemStack item = mock(ItemStack.class);
        when(item.getPersistentDataContainer()).thenReturn(data);
        return item;
    }

    @Test
    void whatTheMissionNeedsCannotBeThrownAway() {
        assertTrue(this.keeper.keeps(this.player, item(RUN)));
        when(this.board.runs(any())).thenReturn(Optional.empty());
        assertTrue(this.keeper.keeps(this.player, item(RUN)), "nobody knows yet");
    }

    @Test
    void everythingElseCan() {
        assertFalse(this.keeper.keeps(this.player, item(null)), "an own item");
        assertFalse(this.keeper.keeps(this.player, item("another")), "of somebody else or over");
        assertFalse(this.keeper.keeps(this.player, item(Gear.outsideRun("base_compass"))), "the compass");
    }

    // region Tools
    private final ItemStack lent = item(RUN);
    private final ItemStack own = item(null);
    private final PlayerInventory inventory = mock(PlayerInventory.class);

    /** A mission for which a tool is needed that the player can have himself. */
    private Assignment assignment(ItemStack... carried) {
        when(this.lent.getAmount()).thenReturn(1);
        when(this.lent.effectiveName()).thenReturn(Component.text("Tool"));
        when(this.messages.text(any(), any(Object[].class))).thenReturn(Component.text("needed"));
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.inventory.getContents()).thenReturn(carried);
        when(this.inventory.getStorageContents()).thenReturn(carried);
        Tool tool = new Tool("tool", Component.text("Tool"), item -> item == this.own, () -> this.lent);
        MissionTask task = mock(MissionTask.class);
        when(task.supplies(any())).thenReturn(List.of());
        when(task.tools(any())).thenReturn(List.of(tool));
        Mission mission = mock(Mission.class);
        when(mission.task()).thenReturn(task);
        Assignment assignment = mock(Assignment.class);
        when(assignment.mission()).thenReturn(mission);
        when(assignment.stageId()).thenReturn(RUN);
        return assignment;
    }

    @Test
    void whatNobodySellsIsLent() {
        Assignment assignment = assignment(new ItemStack[] {null});
        this.keeper.supply(this.player, assignment);
        verify(this.player).give(this.lent);
        assertEquals(List.of(), this.keeper.toBuy(this.player, assignment));
    }

    @Test
    void whatIsForSaleIsNotLentAndNamedOnlyWhileItIsMissing() {
        this.offer = Optional.of(Component.text("Shop"));
        Assignment assignment = assignment(new ItemStack[] {null});
        this.keeper.supply(this.player, assignment);
        verify(this.player, never()).give(any(ItemStack[].class));
        assertEquals(1, this.keeper.toBuy(this.player, assignment).size());
        assertEquals(List.of(), this.keeper.toBuy(this.player, assignment(null, this.own)));
    }
    // endregion
}
