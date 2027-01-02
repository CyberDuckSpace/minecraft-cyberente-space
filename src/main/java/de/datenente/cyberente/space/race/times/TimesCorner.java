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
package de.datenente.cyberente.space.race.times;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.lobby.GamesCorner;
import de.datenente.cyberente.space.race.track.Course;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import de.datenente.cyberente.space.worlds.TickingPlace;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.jspecify.annotations.Nullable;

/**
 * What stands in the {@link GamesCorner} of a lobby: a car that opens the menu of the races, and a board with the best times
 * for each course. None of it is saved; what is missing is put there again.
 */
public final class TimesCorner {

    private static final long CHECK_TICKS = 5 * 20L;

    /** Every so many checks the times are read again, for those of the other servers. */
    private static final int READ_EVERY = 6;

    private static final String CAR_COLOR = "red";

    /** Nobody drives it. */
    private static final LentCars.Kind CAR = new LentCars.Kind("sports", 1);

    private static final int LINE_WIDTH = 220;

    /** Dark blue of the logo, a little transparent: light letters stand out on it. */
    private static final Color BACKGROUND = Color.fromARGB(0xD0, 0x0E, 0x1A, 0x33);

    /** In one lobby. Only on the region of the corner. */
    private static final class Things {
        private final Map<Course, TextDisplay> boards = new EnumMap<>(Course.class);
        private @Nullable LentCar car;
    }

    private final TaskScheduler scheduler;
    private final GamesCorner corner;
    private final LentCars cars;
    private final TimesBoard board;
    private final BooleanSupplier enabled;
    private final Consumer<Player> onClick;
    private final Map<UUID, Things> lobbies = new ConcurrentHashMap<>();
    private int checks;

    /** @param onClick when somebody clicks the car */
    public TimesCorner(
            TaskScheduler scheduler,
            GamesCorner corner,
            LentCars cars,
            TimesBoard board,
            BooleanSupplier enabled,
            Consumer<Player> onClick) {
        this.scheduler = scheduler;
        this.corner = corner;
        this.cars = cars;
        this.board = board;
        this.enabled = enabled;
        this.onClick = onClick;
    }

    public void start() {
        this.scheduler.runGlobalTimer(timer -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** On the global region. */
    private void check() {
        boolean isOn = this.enabled.getAsBoolean();
        if (isOn && this.checks++ % READ_EVERY == 0) this.board.refresh();
        for (World world : Bukkit.getWorlds()) {
            if (!this.corner.hasRaces(world)) continue;
            Location place = GamesCorner.car(world);
            if (!world.isChunkLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4)) continue;
            Things things = this.lobbies.computeIfAbsent(world.getUID(), id -> new Things());
            this.scheduler.runAt(place, () -> {
                if (isOn) furnish(place, things);
                else clear(things);
            });
        }
    }

    private void furnish(Location place, Things things) {
        if (!TickingPlace.isOpen(place)) return;
        if (things.car == null || things.car.isGone()) {
            if (things.car != null) things.car.takeBack();
            things.car = this.cars.lend(place, CAR, CAR_COLOR, this.onClick).orElse(null);
            if (things.car != null) things.car.hold(true);
        }
        List<Location> places = GamesCorner.boards(place.getWorld());
        for (Course course : Course.values()) {
            Location spot = places.get(course.ordinal());
            if (!TickingPlace.isOpen(spot)) continue;
            TextDisplay display = things.boards.get(course);
            if (display == null || !display.isValid()) things.boards.put(course, spawn(spot, course));
            else display.text(this.board.text(course));
        }
    }

    private TextDisplay spawn(Location spot, Course course) {
        return spot.getWorld().spawn(spot, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setLineWidth(LINE_WIDTH);
            display.setBackgroundColor(BACKGROUND);
            display.text(this.board.text(course));
        });
    }

    private static void clear(Things things) {
        if (things.car != null) things.car.takeBack();
        things.car = null;
        things.boards.values().forEach(TextDisplay::remove);
        things.boards.clear();
    }
}
