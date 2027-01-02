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
package de.datenente.cyberente.space.bases.own;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.waiting.PlayerData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class OwnBaseTest {

    private static final BlockPos FLOOR = new BlockPos(0, 64, 0);

    private final Logger logger = Logger.getAnonymousLogger();
    private final TaskScheduler scheduler = mock();
    private final Messages messages = mock();
    private final StationZone zone = mock();
    private final World world = mock();
    private final Player admin = mock();
    private final Map<NamespacedKey, Object> data = new HashMap<>();
    private final OwnBases bases = new OwnBases(this.logger);
    private final OwnBaseChanges changes = new OwnBaseChanges(
            this.logger,
            this.scheduler,
            this.messages,
            this.bases,
            this.zone,
            mock(),
            word -> word.equals("aurora")
                    || this.bases.all().anyMatch(found -> found.base().word().equals(word)));
    private final MockedStatic<Planet> planets = mockStatic(Planet.class);
    private final MockedStatic<Bukkit> server = mockStatic(Bukkit.class);

    @BeforeEach
    void prepare() {
        PersistentDataContainer container = PlayerData.container(this.data);
        when(this.world.getPersistentDataContainer()).thenReturn(container);
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        when(this.world.getMinHeight()).thenReturn(-64);
        when(this.world.getMaxHeight()).thenReturn(320);
        when(this.zone.isFree(any(), any(), any())).thenReturn(true);
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return null;
        });
        this.planets.when(() -> Planet.of(this.world)).thenReturn(Optional.of(Planet.MOON));
        this.server.when(Bukkit::getWorlds).thenReturn(List.of(this.world));
    }

    @AfterEach
    void close() {
        this.planets.close();
        this.server.close();
    }

    private Selection area(int size) {
        return Selection.of(this.world, FLOOR, FLOOR.plus(new BlockPos(size - 1, 0, size - 1)));
    }

    private Location inside() {
        return new Location(this.world, 3.5, 65, 3.5, 90, 0);
    }

    private void create(String name) {
        this.changes.create(this.admin, name, area(20), inside());
    }

    private OwnBase only() {
        assertEquals(1, this.bases.of(this.world).size());
        return this.bases.of(this.world).getFirst();
    }

    private OwnBases.Found found() {
        return new OwnBases.Found(this.world, only());
    }

    private void isTold(String key) {
        verify(this.messages).send(this.admin, key);
    }

    @Test
    void namesAreTypedInSmallLettersWithoutUmlauts() {
        assertEquals("suedhafen_2", OwnBase.word(" Südhafen  2 "));
        assertTrue(OwnBase.isValid("Südhafen 2"));
        for (String bad : List.of("", "a", "Basis!", "_basis", "x".repeat(25))) assertFalse(OwnBase.isValid(bad), bad);
        assertEquals("Suedhafen 2", OwnBase.oldName(OwnBase.id("suedhafen_2")));
    }

    @Test
    void twoClicksOnTheFloorAreARoomWithHeight() {
        Selection area = Selection.of(this.world, new BlockPos(9, 64, -4), new BlockPos(0, 66, 5));
        assertEquals(new BlockPos(0, 54, -4), area.from());
        assertEquals(new BlockPos(9, 96, 5), area.to());
        assertEquals(10, area.width());
        assertEquals(10, area.depth());
        Selection top = Selection.of(this.world, new BlockPos(0, -64, 0), new BlockPos(0, 319, 0));
        assertEquals(384, top.height());
    }

    @Test
    void aNewOneIsProtectedAndSurvivesARestart() {
        create("Hafen Süd");
        verify(this.zone).refresh(this.world);
        OwnBase base = only();
        assertEquals("own_hafen_sued", base.id());
        assertFalse(base.hasWarp());
        OwnBases restarted = new OwnBases(this.logger);
        assertEquals(List.of(), restarted.of(this.world));
        assertEquals(List.of(base), restarted.load(this.world));
    }

    @Test
    void whatDoesNotFitIsRefused() {
        create("aurora");
        isTold("base.own.taken");
        create("!");
        isTold("base.own.bad-name");
        this.changes.create(this.admin, "Klein", area(4), inside());
        isTold("base.own.too-small");
        this.changes.create(this.admin, "Riese", area(201), inside());
        isTold("base.own.too-large");
        this.changes.create(this.admin, "Weit", area(20), inside().add(50, 0, 0));
        isTold("base.own.outside");
        when(this.zone.isFree(any(), any(), any())).thenReturn(false);
        create("Station");
        isTold("base.own.overlaps");
        this.planets.when(() -> Planet.of(this.world)).thenReturn(Optional.empty());
        create("Inseln");
        isTold("base.own.no-planet");
        assertEquals(List.of(), this.bases.of(this.world));
    }

    /** Warp and storage hang on the id. */
    @Test
    void anotherNameKeepsTheId() {
        create("Hafen");
        this.changes.rename(this.admin, found(), "Werft");
        assertEquals("own_hafen", only().id());
        assertEquals("Werft", only().name());
        create("Hafen");
        assertEquals(
                List.of("own_hafen", "own_hafen_2"),
                this.bases.of(this.world).stream().map(OwnBase::id).toList());
    }

    @Test
    void visitorsArriveInTheBaseAlsoInAnotherArea() {
        create("Hafen");
        this.changes.openWarp(this.admin, found(), inside().add(1, 0, 0));
        assertTrue(only().hasWarp());
        assertEquals(4.5, only().arrival().x());
        // The old place is still in it
        this.changes.resize(this.admin, found(), area(30), inside().add(90, 0, 0));
        assertEquals(30, new Selection(only().from(), only().to()).width());
        assertEquals(4.5, only().arrival().x());

        BlockPos far = new BlockPos(100, 64, 100);
        Selection other = Selection.of(this.world, far, far.plus(new BlockPos(9, 0, 9)));
        this.changes.resize(this.admin, found(), other, inside());
        isTold("base.own.outside");
        this.changes.resize(this.admin, found(), other, new Location(this.world, 105, 65, 105));
        assertEquals(105, only().arrival().x());
        verify(this.zone).isFree(eq(this.world), any(), eq(null));
        this.changes.closeWarp(this.admin, found());
        assertFalse(only().hasWarp());
    }

    @Test
    void aDeletedOneIsGone() {
        create("Hafen");
        OwnBases.Found base = found();
        this.changes.delete(this.admin, base);
        assertEquals(Stream.empty().toList(), this.bases.of(this.world));
        this.changes.openWarp(this.admin, base, inside());
        assertEquals(List.of(), this.bases.of(this.world), "another admin was faster");
    }
}
