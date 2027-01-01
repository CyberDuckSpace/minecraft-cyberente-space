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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.residents.ChickRow.Place;
import de.datenente.cyberente.space.town.residents.Footing.Level;
import de.datenente.cyberente.space.town.residents.Routes.Leg;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** Families on the real ways of Quakenburg, in its blueprint instead of a world. */
class ChicksInTownTest {

    private static final TownBlueprint TOWN = TownBlueprint.create();
    private static final TownLayout LAYOUT = TOWN.layout();
    private static final Pattern FREE = Pattern.compile("air|.*_door|.*carpet|short_grass|fern|poppy|dandelion"
            + "|oxeye_daisy|.*_tulip|azure_bluet|cornflower|.*pressure_plate|.*button|.*sign|.*torch");
    private static final double STEP = DuckWalk.STROLL * DuckWalk.STEP_TICKS;
    private static final double MAX_CLIMB = 0.3;

    /** As in {@link Footing}. */
    private static Optional<Level> ground(double x, double near, double z) {
        int start = (int) Math.floor(near + 0.5);
        for (int y = start; y >= start - 2; y--) {
            BlockPos pos = new BlockPos((int) Math.floor(x), y, (int) Math.floor(z));
            String block = TOWN.blocks().getOrDefault(pos, y <= 0 ? "grass_block" : "air");
            String type = block.split("\\[")[0];
            if (type.equals("water")) return Optional.of(new Level(y + Footing.FLOAT, true));
            if (FREE.matcher(type).matches()) continue;
            boolean isLow = type.endsWith("_slab") && !block.contains("type=top") && !block.contains("type=double");
            return Optional.of(new Level(y + (isLow ? 0.5 : 1), false));
        }
        return Optional.empty();
    }

    private static Vector feet(Spot spot) {
        BlockPos feet = spot.feet();
        return new Vector(feet.x() + 0.5, feet.y(), feet.z() + 0.5);
    }

    @Test
    void everyFamilyHasRoomInFrontOfItsHouse() {
        Map<Townsfolk, Spot> homes = Homes.of(LAYOUT);
        for (Townsfolk who : Townsfolk.values()) {
            if (who.chicks().isEmpty()) continue;
            int count = who.chicks().orElseThrow().count();
            Spot home = homes.get(who);
            Vector mother = feet(home);
            ChickRow row = new ChickRow(count, mother, false, home.yaw(), ChicksInTownTest::ground);
            for (Place place : row.places()) {
                assertEquals(ChickRow.BESIDE, place.position().distance(mother), 1e-6, who.id() + " at " + home);
            }
        }
    }

    @Test
    void onAllWaysTheyAreWhereOneCanBe() {
        Random random = new Random(7);
        Routes routes = new Routes(LAYOUT);
        List<Spot> spots = LAYOUT.spots().stream()
                .filter(spot -> routes.isReachable("door_10", spot.id(), Routes.EVERYWHERE))
                .toList();
        Spot here = routes.spot("door_10").orElseThrow();
        Vector mother = feet(here);
        ChickRow row = new ChickRow(4, mother, false, here.yaw(), ChicksInTownTest::ground);
        List<Vector> walked = new ArrayList<>();
        int close = 0;
        int steps = 0;
        for (int trip = 0; trip < 300; trip++) {
            Spot goal = spots.get(random.nextInt(spots.size()));
            for (Leg leg : routes.find(here.id(), goal.id(), Routes.EVERYWHERE).orElseThrow()) {
                Vector end = feet(leg.to());
                while (Math.hypot(end.getX() - mother.getX(), end.getZ() - mother.getZ()) > 1e-6) {
                    Vector way = end.clone().subtract(mother).setY(0);
                    mother.add(way.multiply(Math.min(1, STEP / way.length())));
                    Level level =
                            ground(mother.getX(), mother.getY(), mother.getZ()).orElseThrow();
                    mother.setY(mother.getY() + Math.clamp(level.height() - mother.getY(), -MAX_CLIMB, MAX_CLIMB));
                    walked.add(mother.clone());
                    row.follow(mother, level.isWater());
                    steps++;
                    for (Place place : row.places()) {
                        if (place.position().distance(mother) < 0.5) close++;
                        isSomewhere(place, walked);
                    }
                }
                if (walked.size() > 200) walked.subList(0, walked.size() - 200).clear();
            }
            here = goal;
        }
        assertTrue(close < steps / 100, "she walks through them in " + close + " of " + steps);
    }

    /** On the way of the mother, or beside it on the ground. */
    private static void isSomewhere(Place place, List<Vector> walked) {
        Vector at = place.position();
        double off = walked.stream().mapToDouble(at::distance).min().orElseThrow();
        if (off < STEP) return;
        double ground =
                ground(at.getX(), at.getY(), at.getZ()).map(Level::height).orElse(-9.0);
        assertTrue(Math.abs(ground - at.getY()) < 0.7, off + " off the way, ground " + ground + ": " + place);
    }
}
