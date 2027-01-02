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
package de.datenente.cyberente.space.bases.discovery;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.bases.OfficialBase;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class DiscoveriesTest {

    private static final UUID PLAYER = new UUID(3, 4);

    private final World world = mock();
    private final Player player = mock();
    private final FoundBases database = mock();
    private boolean isOn = true;
    private final Discoveries discoveries =
            new Discoveries(mock(TaskScheduler.class), mock(Messages.class), () -> this.isOn, this.database);
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void player() {
        when(this.world.getUID()).thenReturn(new UUID(1, 2));
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.database.add(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(this.player));
        this.bukkit.when(() -> Bukkit.getPlayer(PLAYER)).thenReturn(this.player);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
    }

    private OfficialBase base(String id, OfficialBase.Kind kind, boolean isFound) {
        return new OfficialBase(id, Component.text(id), kind, new Location(this.world, 0, 0, 0), isFound);
    }

    private boolean knows(OfficialBase base) {
        return this.discoveries.isKnown(this.player, base);
    }

    private final OfficialBase town = base("quakenburg", OfficialBase.Kind.TOWN, true);

    private void answers(CompletableFuture<Set<String>> found) {
        when(this.database.of(PLAYER)).thenReturn(found);
        this.discoveries.switched(true);
    }

    @Test
    void whatHeHasFoundIsSavedOnce() {
        answers(CompletableFuture.completedFuture(Set.of("base_aurora")));
        assertTrue(knows(base("base_aurora", OfficialBase.Kind.SIDE, true)));
        assertTrue(knows(base("moon_station", OfficialBase.Kind.MAIN, true)));
        assertFalse(knows(this.town));
        this.discoveries.find(PLAYER, this.town);
        this.discoveries.find(PLAYER, this.town);
        assertTrue(knows(this.town));
        verify(this.database, times(1)).add(PLAYER, "quakenburg");
    }

    @Test
    void nothingIsHiddenInCreativeModeAndForAdmins() {
        answers(CompletableFuture.completedFuture(Set.of()));
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        assertTrue(knows(this.town));
        assertFalse(this.discoveries.hasFound(this.player, this.town), "missions still lead there");
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.player.hasPermission(BasesCommand.ADMIN_PERMISSION)).thenReturn(true);
        assertTrue(knows(this.town));
        assertTrue(this.discoveries.isKnown(mock(CommandSender.class), this.town), "the console");
    }

    /** Nobody loses anything because of a database that does not answer. */
    @Test
    void withoutTheDatabaseNothingIsHidden() {
        answers(CompletableFuture.failedFuture(new IllegalStateException("gone")));
        assertTrue(knows(this.town));
    }

    @Test
    void switchedOffEverybodyKnowsWhatOneHasFound() {
        this.isOn = false;
        assertTrue(knows(this.town));
        assertFalse(knows(base("base_selene", OfficialBase.Kind.SIDE, false)));
        this.discoveries.find(PLAYER, this.town);
        verify(this.database, never()).add(any(), anyString());
    }
}
