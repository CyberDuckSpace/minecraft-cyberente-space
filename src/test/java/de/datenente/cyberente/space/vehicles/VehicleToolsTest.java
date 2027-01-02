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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.vehicles.backup.VehicleBackups;
import de.datenente.cyberente.space.vehicles.controls.ControlChoice;
import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.OwnControls;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleBar;
import de.datenente.cyberente.space.vehicles.controls.VehicleInput;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.engine.EngineSpeaker;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornSpeaker;
import de.datenente.cyberente.space.vehicles.horn.HornTune;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class VehicleToolsTest {

    private static final int OWN = VehicleTools.OWN_SLOT;

    @Test
    void theFirstSlotsAreTheToolsAndTheLastOneIsTheOwnItem() {
        for (int slot = 0; slot < 3; slot++) assertEquals(slot, VehicleTools.choose(1, slot, 3));
        assertEquals(OWN, VehicleTools.choose(1, OWN, 3));
    }

    @Test
    void theWheelGoesRoundWithinTheToolsAndTheOwnItem() {
        assertEquals(OWN, VehicleTools.choose(2, 3, 3));
        assertEquals(2, VehicleTools.choose(OWN, 7, 3));
        assertEquals(0, VehicleTools.choose(OWN, 0, 3));
        assertEquals(OWN, VehicleTools.choose(0, OWN, 3));
    }

    @Test
    void emptySlotsChangeNothing() {
        assertEquals(1, VehicleTools.choose(1, 7, 3));
        assertEquals(0, VehicleTools.choose(0, 4, 3));
    }

    @Test
    void theOwnItemIsAlwaysReachable() {
        for (int count = 1; count <= VehicleBar.SLOTS; count++) {
            int slot = 0;
            for (int step = 0; step < count; step++) slot = VehicleTools.choose(slot, slot + 1, count);
            assertEquals(OWN, slot, count + " tools");
        }
    }

    // region Vehicles
    static final HornTune TUNE = new HornTune("x", 1f, List.of(new HornTune.Note(12, 1)));

    private final CarViewers viewers = mock(CarViewers.class);
    private final VehicleWords words = new VehicleWords();
    private final Vehicle vehicle = mock(Vehicle.class);
    private final Pig seat = mock(Pig.class);
    private final World world = mock(World.class);
    private final Horns horns = mock(Horns.class);
    private final WayCompass compass = mock(WayCompass.class);
    private final VehicleMenus menus = mock(VehicleMenus.class);
    private final Player driver = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    /** What was done, one after the other. */
    private final List<String> done = new ArrayList<>();

    /** The names on the slots, "-" for an empty one. */
    private List<String> shown = List.of();

    /** Where the needle points, if there is one. */
    private @Nullable Location needle;

    private boolean hasBar = true;

    private final VehicleBar bar = new VehicleBar() {
        @Override
        public boolean show(Player driver, List<@Nullable Picture> pictures, boolean bedrock) {
            VehicleToolsTest.this.shown = pictures.stream()
                    .map(picture -> picture == null ? "-" : TestMessages.plain(picture.name()))
                    .toList();
            VehicleToolsTest.this.needle = pictures.stream()
                    .filter(Objects::nonNull)
                    .map(Picture::needle)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            return VehicleToolsTest.this.hasBar;
        }

        @Override
        public void click(Player driver) {}

        @Override
        public void hide(Player driver) {
            VehicleToolsTest.this.shown = List.of();
        }
    };

    private ControlChoice choice = ControlChoice.USUAL;

    private VehicleTools tools(ControlGroup group, VehicleTool... own) {
        when(this.vehicle.canUse(any())).thenReturn(true);
        when(this.vehicle.ticks()).thenReturn(0);
        when(this.vehicle.driver()).thenReturn(this.driver);
        when(this.driver.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.driver.getInventory()).thenReturn(this.inventory);
        when(this.inventory.getHeldItemSlot()).thenReturn(5);
        when(this.vehicle.seat()).thenReturn(this.seat);
        when(this.seat.getLocation()).thenReturn(new Location(this.world, 0, 64, 0));
        when(this.horns.speaker()).thenReturn(new HornSpeaker(viewer -> false));
        doAnswer(call -> {
                    this.done.add("horn");
                    return TUNE;
                })
                .when(this.horns)
                .tune(any(), any(), any());
        doAnswer(call -> this.done.add("menu")).when(this.menus).aboard(this.driver);
        VehicleServices services = new VehicleServices(
                this.viewers,
                TestMessages.bundled(),
                this.words,
                this.horns,
                new EngineSpeaker(viewer -> false, viewer -> false, () -> 0),
                (driver, kind) -> this.choice.of(driver, kind),
                this.bar,
                this.compass,
                this.menus,
                mock(Owners.class),
                mock(VehicleBackups.class));
        VehicleTools tools = new VehicleTools(this.vehicle, services, group, HornGroup.CAR, List.of(own));
        tools.take(this.driver);
        when(this.vehicle.ticks()).thenReturn(VehicleTools.BOARDING_PAUSE);
        return tools;
    }

    private VehicleTool tool(VehicleAction action) {
        return VehicleTool.of(action, player -> this.done.add(action.word()));
    }

    private VehicleTools car() {
        return tools(ControlGroup.CAR);
    }

    private VehicleTools battleCar() {
        return tools(ControlGroup.CAR, tool(VehicleAction.BITE));
    }

    private VehicleTools armoredCar() {
        return tools(ControlGroup.CAR, tool(VehicleAction.LASER), tool(VehicleAction.ROCKET));
    }

    /** Like the fighter; the horn stays on the jump key. */
    @Test
    void theArmoredCarShootsWithTheMouseButtons() {
        VehicleTools car = armoredCar();
        car.press(this.driver, VehicleInput.LEFT_CLICK);
        car.press(this.driver, VehicleInput.RIGHT_CLICK);
        car.press(this.driver, VehicleInput.JUMP);
        assertEquals(List.of("laser", "rocket", "horn"), this.done);
    }

    private VehicleTools ship() {
        return tools(ControlGroup.SHIP, tool(VehicleAction.LASER), tool(VehicleAction.BEAM), tool(VehicleAction.FLY));
    }

    @Test
    void spaceHonksInEveryCarWithoutAMouth() {
        car().press(this.driver, VehicleInput.JUMP);
        assertEquals(List.of("horn"), this.done);
        this.done.clear();
        battleCar().press(this.driver, VehicleInput.JUMP);
        assertEquals(List.of("bite"), this.done);
    }

    @Test
    void theKeyForTheOtherHandOpensTheMenuInEveryVehicle() {
        for (ControlGroup group : ControlGroup.values()) {
            this.done.clear();
            assertTrue(tools(group).press(this.driver, VehicleInput.SWAP_HANDS));
            assertEquals(List.of("menu"), this.done, group.name());
        }
    }

    @Test
    void theBarShowsWhatTheVehicleCanDo() {
        VehicleTools car = car();
        assertEquals(List.of("Hupe", "Bordmenü"), this.shown);
        car.letGo(this.driver);
        assertEquals(List.of(), this.shown);
        verify(this.inventory).setHeldItemSlot(5);
        ship();
        assertEquals(List.of("Strahl", "Hupe", "Reiseziel", "Bordmenü"), this.shown);
    }

    /** The pictures are only for the eyes of the driver. */
    @Test
    void theInventoryStaysAsItIs() {
        VehicleTools ship = ship();
        ship.turn(this.driver, 1);
        ship.press(this.driver, VehicleInput.RIGHT_CLICK);
        ship.letGo(this.driver);
        verify(this.inventory, never()).setItem(anyInt(), any());
        verify(this.inventory, never()).setContents(any());
    }

    @Test
    void aRightClickUsesTheChosenSlot() {
        VehicleTools ship = ship();
        ship.press(this.driver, VehicleInput.RIGHT_CLICK);
        ship.press(this.driver, VehicleInput.LEFT_CLICK);
        assertEquals(1, ship.turn(this.driver, 1));
        ship.press(this.driver, VehicleInput.RIGHT_CLICK);
        assertEquals(List.of("beam", "laser", "horn"), this.done);
    }

    // region Offer
    private boolean isOffered;

    private VehicleTools parkingShip() {
        return tools(
                ControlGroup.SHIP,
                tool(VehicleAction.BEAM),
                tool(VehicleAction.FLY),
                tool(VehicleAction.PARK).when(() -> this.isOffered));
    }

    @Test
    void anOfferHasTheLastPlaceOfTheBarAndItsKeyTakesItAtOnce() {
        VehicleTools ship = parkingShip();
        List<String> usual = List.of("Strahl", "Hupe", "Reiseziel", "Bordmenü");
        assertEquals(usual, this.shown);
        assertEquals(0, ship.turn(this.driver, 7));
        assertEquals(List.of(), this.done);
        this.isOffered = true;
        ship.refresh();
        assertEquals(List.of("Strahl", "Hupe", "Reiseziel", "Bordmenü", "-", "-", "-", "Landen"), this.shown);
        assertEquals(0, ship.turn(this.driver, 7), "the tool in the hand changes");
        assertEquals(List.of("park"), this.done);
        this.isOffered = false;
        ship.refresh();
        assertEquals(usual, this.shown);
    }

    /** From the last tool to the own item and back. */
    @Test
    void theMouseWheelNeverTakesAnOffer() {
        VehicleTools ship = parkingShip();
        this.isOffered = true;
        for (int slot : new int[] {1, 2, 3, 4}) ship.turn(this.driver, slot);
        assertTrue(ship.isOwnItemInHand());
        assertEquals(3, ship.turn(this.driver, 7));
        assertFalse(ship.isOwnItemInHand());
        assertEquals(List.of(), this.done);
    }

    @Test
    void onBedrockATapOnItIsEnough() {
        when(this.viewers.isBedrock(this.driver)).thenReturn(true);
        VehicleTools ship = parkingShip();
        this.isOffered = true;
        ship.refresh();
        assertEquals("Landen", this.shown.get(7));
        assertEquals(0, ship.turn(this.driver, 7));
        assertEquals(List.of("park"), this.done);
    }

    @Test
    void theMenuHasItAsLongAsItIsOffered() {
        VehicleTools ship = parkingShip();
        assertTrue(ship.listed(true).stream().noneMatch(tool -> tool.action() == VehicleAction.PARK));
        this.isOffered = true;
        assertTrue(ship.listed(false).stream().anyMatch(tool -> tool.action() == VehicleAction.PARK));
    }
    // endregion

    @Test
    void theOwnItemWorksAsUsual() {
        VehicleTools ship = ship();
        ship.turn(this.driver, OWN);
        assertTrue(ship.isOwnItemInHand());
        assertFalse(ship.press(this.driver, VehicleInput.RIGHT_CLICK));
        assertFalse(ship.press(this.driver, VehicleInput.LEFT_CLICK));
        assertEquals(List.of(), this.done);
    }

    @Test
    void aHeldButtonOpensAWindowOnlyOnce() {
        VehicleTools ship = ship();
        ship.turn(this.driver, 2);
        for (int tick = 20; tick < 40; tick += 4) {
            when(this.vehicle.ticks()).thenReturn(tick);
            ship.press(this.driver, VehicleInput.RIGHT_CLICK);
        }
        assertEquals(List.of("fly"), this.done);
    }

    @Test
    void onBedrockATapUsesTheSlotAtOnce() {
        when(this.viewers.isBedrock(this.driver)).thenReturn(true);
        VehicleTools ship = ship();
        assertEquals(List.of("-", "Strahl", "Laser", "Hupe", "Reiseziel", "Bordmenü"), this.shown);
        for (int slot = 1; slot < 7; slot++) assertEquals(0, ship.turn(this.driver, slot), "a second tap works, too");
        assertEquals(List.of("beam", "laser", "horn", "fly", "menu"), this.done);
        assertEquals(OWN, ship.turn(this.driver, OWN));
    }

    @Test
    void everyDriverCanHaveTheirOwnLayout() {
        this.choice = (driver, group) -> group.usual()
                .with(VehicleInput.SWAP_HANDS, VehicleAction.HORN)
                .with(VehicleInput.SLOT_1, VehicleAction.MENU)
                .with(VehicleInput.SLOT_2)
                .with(VehicleInput.JUMP, VehicleAction.BEAM);
        VehicleTools car = car();
        assertEquals(List.of("Bordmenü"), this.shown);
        car.press(this.driver, VehicleInput.SWAP_HANDS);
        assertFalse(car.press(this.driver, VehicleInput.JUMP), "a car has no beam");
        assertEquals(List.of("horn"), this.done);
    }

    @Test
    void aKeyCanTakeTheNextTool() {
        this.choice = (driver, group) -> group.usual().with(VehicleInput.JUMP, VehicleAction.NEXT);
        VehicleTools tools = tools(ControlGroup.CAR);
        assertTrue(tools.press(this.driver, VehicleInput.JUMP));
        // Still held
        tools.press(this.driver, VehicleInput.JUMP);
        verify(this.inventory).setHeldItemSlot(1);
        assertTrue(tools.press(this.driver, VehicleInput.RIGHT_CLICK));
    }

    @Test
    void newControlsCountWhileDriving() {
        VehicleTools tools = tools(ControlGroup.CAR);
        assertEquals(List.of("Hupe", "Bordmenü"), this.shown);
        this.choice = (driver, group) -> OwnControls.USUAL.of(group, true);
        tools.refresh();
        assertEquals(List.of("Bordmenü"), this.shown);
    }

    @Test
    void aCarOnlyHasACompassIfThereIsSomethingToShow() {
        Location base = new Location(this.world, 500, 0, 0);
        when(this.compass.needle(this.driver)).thenReturn(Optional.of(base));
        VehicleTools car = car();
        assertEquals(List.of("Hupe", "Bordmenü", "Reiseziel"), this.shown);
        assertEquals(base, this.needle);
        when(this.compass.needle(this.driver)).thenReturn(Optional.empty());
        car.refresh();
        assertEquals(List.of("Hupe", "Bordmenü"), this.shown);
    }

    /** It is the button for the trip as well. */
    @Test
    void aShipAlwaysHasACompass() {
        ship();
        assertEquals(List.of("Strahl", "Hupe", "Reiseziel", "Bordmenü"), this.shown);
        assertNull(this.needle);
    }

    @Test
    void theCompassKnowsWhoIsOnBoard() {
        VehicleTools car = car();
        verify(this.compass).board(this.driver);
        verify(this.compass, never()).leaveBoard(any());
        car.letGo(this.driver);
        verify(this.compass).leaveBoard(this.driver);
        assertEquals(this.driver.getUniqueId(), car.lastDriver());
    }

    @Test
    void theMenuOnlyListsWhatIsOnNoKey() {
        VehicleTools ship =
                tools(ControlGroup.SHIP, tool(VehicleAction.HOLD), tool(VehicleAction.LASER), tool(VehicleAction.FLY));
        assertEquals(List.of(VehicleAction.HOLD), actions(ship.listed(false)));
        assertEquals(
                Set.of(VehicleAction.HOLD, VehicleAction.LASER, VehicleAction.HORN),
                Set.copyOf(actions(ship.listed(true))));
        this.choice = (driver, group) -> group.usual().with(VehicleInput.SLOT_3);
        ship.refresh();
        assertEquals(Set.of(VehicleAction.HOLD, VehicleAction.HORN), Set.copyOf(actions(ship.listed(false))));
    }

    private static List<VehicleAction> actions(List<VehicleTool> tools) {
        return tools.stream().map(VehicleTool::action).toList();
    }

    @Test
    void withoutABarTheNamesAreText() {
        this.hasBar = false;
        VehicleTools ship = ship();
        assertTrue(ship.isShown());
        assertEquals(
                "[1] Strahl   [2] Hupe   [3] Reiseziel   [4] Bordmenü", TestMessages.plain(ship.line(this.driver)));
        this.hasBar = true;
        assertFalse(ship().isShown(), "only the speed is above the hotbar");
    }

    @Test
    void onATripTheKeysStillBelongToTheShip() {
        VehicleTools ship = ship();
        when(this.vehicle.canUse(any())).thenReturn(false);
        assertTrue(ship.press(this.driver, VehicleInput.RIGHT_CLICK));
        assertTrue(ship.usable().isEmpty());
        assertEquals(List.of(), this.done);
    }

    @Test
    void theCommandOffersWhatTheVehicleCanDo() {
        VehicleTools car = battleCar();
        assertTrue(car.find("bite").isPresent());
        assertTrue(car.find("beam").isEmpty());
        assertTrue(this.words.offers(this.driver, "honk"));
        assertFalse(this.words.offers(this.driver, "beam"));
        assertTrue(car.find("menu").isPresent());
        assertEquals(
                Set.of("bite", "honk"),
                Set.copyOf(
                        car.usable().stream().map(tool -> tool.action().word()).toList()));
    }

    @Test
    void aToolThatIsSwitchedOffIsNotThere() {
        boolean[] on = {true};
        VehicleTool beam = tool(VehicleAction.BEAM).when(() -> on[0]);
        VehicleTools ship = tools(ControlGroup.SHIP, beam);
        on[0] = false;
        ship.press(this.driver, VehicleInput.RIGHT_CLICK);
        assertEquals(List.of("horn"), this.done);
        assertTrue(ship.find("beam").isEmpty());
    }
    // endregion
}
