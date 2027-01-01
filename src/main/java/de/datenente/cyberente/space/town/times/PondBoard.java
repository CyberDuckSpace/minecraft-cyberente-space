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
package de.datenente.cyberente.space.town.times;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.worlds.TickingPlace;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.jspecify.annotations.Nullable;

/** The board with the best times, beside the jetty where the boats of the race are. It is only there while its chunk is loaded. */
public final class PondBoard {

    private static final long CHECK_TICKS = 5 * 20L;

    /** Every so many checks the times are read again, for those of the other servers. */
    private static final int READ_EVERY = 6;

    private static final int LINE_WIDTH = 220;

    // Its lower edge, relative to the middle of the town: over the water, with a view of the statue from the street
    private static final double X = -4.5;
    private static final double Y = 1.8;
    private static final double Z = 10;

    /** In one town. Only on the region of the board. */
    private static final class Board {
        private final TownPlace town;
        private @Nullable TextDisplay display;

        private Board(TownPlace town) {
            this.town = town;
        }
    }

    private final TaskScheduler scheduler;
    private final TownFixtures fixtures;
    private final PondTimes times;
    private final BooleanSupplier enabled;
    private final Map<UUID, Board> boards = new ConcurrentHashMap<>();
    private int checks;

    /** @param enabled whether it is there at the moment; asked again and again */
    public PondBoard(TaskScheduler scheduler, TownFixtures fixtures, PondTimes times, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.fixtures = fixtures;
        this.times = times;
        this.enabled = enabled;
    }

    /** Once. */
    public void start() {
        this.scheduler.runGlobalTimer(timer -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** A town is finished. On the global region. */
    public void putInto(TownPlace town) {
        Board before = this.boards.put(town.world(), new Board(town));
        World world = Bukkit.getWorld(town.world());
        if (before != null && world != null) this.scheduler.runAt(place(world, before), () -> clear(before));
    }

    private static Location place(World world, Board board) {
        return new Location(
                world,
                board.town.middle().x() + X,
                board.town.middle().y() + Y,
                board.town.middle().z() + Z);
    }

    /** On the global region. */
    private void check() {
        boolean isOn = this.enabled.getAsBoolean();
        boolean isShown = false;
        for (Board board : this.boards.values()) {
            World world = Bukkit.getWorld(board.town.world());
            if (world == null) continue;
            Location place = place(world, board);
            if (!world.isChunkLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4)) continue;
            isShown = isOn;
            this.scheduler.runAt(place, () -> {
                if (isOn) show(board, place);
                else clear(board);
            });
        }
        if (isShown && this.checks++ % READ_EVERY == 0) this.times.refresh();
    }

    private void show(Board board, Location place) {
        if (!TickingPlace.isOpen(place)) return;
        TextDisplay display = board.display;
        if (display != null && display.isValid()) {
            display.text(this.times.text());
            return;
        }
        board.display = place.getWorld().spawn(place, TextDisplay.class, made -> {
            this.fixtures.mark(made);
            made.setBillboard(Display.Billboard.VERTICAL);
            made.setBrightness(new Display.Brightness(15, 15));
            made.setLineWidth(LINE_WIDTH);
            made.text(this.times.text());
        });
    }

    private static void clear(Board board) {
        if (board.display != null) board.display.remove();
        board.display = null;
    }
}
