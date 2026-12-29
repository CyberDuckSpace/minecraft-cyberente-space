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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionBoard;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GearKeeperTest {

    private static final String RUN = "run";

    private final MissionBoard board = mock(MissionBoard.class);
    private final Player player = mock(Player.class);
    private final GearKeeper keeper = new GearKeeper(mock(TaskScheduler.class), mock(Messages.class), this.board);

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
}
