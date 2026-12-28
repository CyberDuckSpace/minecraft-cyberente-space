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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;

class VehicleToolsTest {

    @Test
    void theFirstSlotsAreTheTools() {
        for (int slot = 0; slot < 3; slot++) assertEquals(slot, VehicleTools.choose(1, slot, 3));
    }

    @Test
    void theWheelGoesRoundWithinTheTools() {
        assertEquals(0, VehicleTools.choose(2, 3, 3));
        assertEquals(2, VehicleTools.choose(0, 8, 3));
    }

    @Test
    void otherSlotsChangeNothing() {
        assertEquals(1, VehicleTools.choose(1, 7, 3));
        assertEquals(0, VehicleTools.choose(0, 4, 3));
        assertEquals(2, VehicleTools.choose(2, 8, 3));
    }

    @Test
    void aShipWithOnlyAHornKeepsIt() {
        for (int slot = 0; slot < 9; slot++) assertEquals(0, VehicleTools.choose(0, slot, 1));
    }

    // region Vehicles
    static final HornTune TUNE = new HornTune("x", 1f, List.of(new HornTune.Note(12, 1)));

    private final CarViewers viewers = mock(CarViewers.class);
    private final VehicleWords words = new VehicleWords();
    private final Vehicle vehicle = mock(Vehicle.class);
    private final Player driver = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    /** What was done, one after the other. */
    private final List<String> done = new ArrayList<>();

    private VehicleTools tools(Function<VehicleTool, VehicleControls> controls) {
        when(this.vehicle.canUse(any())).thenReturn(true);
        when(this.vehicle.ticks()).thenReturn(0);
        when(this.driver.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.driver.getInventory()).thenReturn(this.inventory);
        VehicleServices services =
                new VehicleServices(this.viewers, TestMessages.bundled(), this.words, new HornSpeaker(viewer -> false));
        VehicleTools tools = new VehicleTools(
                this.vehicle,
                services,
                player -> {
                    this.done.add("horn");
                    return TUNE;
                },
                controls);
        tools.take(this.driver);
        when(this.vehicle.ticks()).thenReturn(VehicleTools.BOARDING_PAUSE);
        return tools;
    }

    private VehicleTool tool(VehicleAction action) {
        return VehicleTool.of(action, player -> this.done.add(action.word()));
    }

    private VehicleTools car() {
        return tools(horn -> VehicleControls.byKeys(Map.of(), horn));
    }

    private VehicleTools battleCar() {
        VehicleTool bite = tool(VehicleAction.BITE);
        return tools(horn -> VehicleControls.byKeys(Map.of(VehicleKey.JUMP, bite), horn));
    }

    private VehicleTools ship() {
        return tools(horn -> VehicleControls.byHotbar(
                Map.of(VehicleKey.LEFT_CLICK, tool(VehicleAction.LASER)), List.of(tool(VehicleAction.BEAM)), horn));
    }

    @Test
    void spaceHonksInEveryVehicleWithoutAnActionOnIt() {
        VehicleTools car = car();
        assertTrue(car.press(this.driver, VehicleKey.JUMP));
        assertEquals(List.of("horn"), this.done);
        for (VehicleKey key : List.of(VehicleKey.SWAP_HANDS, VehicleKey.LEFT_CLICK, VehicleKey.RIGHT_CLICK)) {
            assertFalse(car.press(this.driver, key), key + " does what it always does");
        }
        assertEquals(1, this.done.size());
    }

    @Test
    void bitingDoesNotHonk() {
        VehicleTools car = battleCar();
        car.press(this.driver, VehicleKey.JUMP);
        assertEquals(List.of("bite"), this.done);
        car.press(this.driver, VehicleKey.SWAP_HANDS);
        assertEquals(List.of("bite", "horn"), this.done);
    }

    @Test
    void driversOfCarsKeepTheirHotbar() {
        VehicleTools car = battleCar();
        assertEquals(4, car.turn(this.driver, 0, 4));
        car.letGo(this.driver);
        verify(this.inventory, never()).setHeldItemSlot(anyInt());
    }

    @Test
    void onBedrockOnlyThePlaceOfTheHornIsTakenInTheBattleCar() {
        when(this.viewers.isBedrock(this.driver)).thenReturn(true);
        VehicleTools car = battleCar();
        assertEquals(2, car.turn(this.driver, 1, 2), "biting is on the jump key");
        assertEquals(1, car.turn(this.driver, 1, VehicleSlot.HORN.ordinal()), "a second tap honks again");
        assertEquals(List.of("horn"), this.done);
        this.done.clear();
        assertEquals(4, car().turn(this.driver, 1, VehicleSlot.HORN.ordinal()), "a normal car honks with the jump key");
        assertEquals(List.of(), this.done);
    }

    @Test
    void aRightClickUsesTheToolInTheHand() {
        VehicleTools ship = ship();
        ship.press(this.driver, VehicleKey.RIGHT_CLICK);
        ship.press(this.driver, VehicleKey.LEFT_CLICK);
        assertEquals(List.of("beam", "laser"), this.done);
    }

    @Test
    void onATripTheKeysStillBelongToTheShip() {
        VehicleTools ship = ship();
        when(this.vehicle.canUse(any())).thenReturn(false);
        assertTrue(ship.press(this.driver, VehicleKey.RIGHT_CLICK));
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
        assertEquals(
                Set.of("bite", "honk"),
                Set.copyOf(
                        car.usable().stream().map(tool -> tool.action().word()).toList()));
    }

    @Test
    void aToolThatIsSwitchedOffIsNotThere() {
        boolean[] on = {true};
        VehicleTool beam = tool(VehicleAction.BEAM).when(() -> on[0]);
        VehicleTools ship = tools(horn -> VehicleControls.byHotbar(Map.of(), List.of(beam), horn));
        on[0] = false;
        ship.press(this.driver, VehicleKey.RIGHT_CLICK);
        assertEquals(List.of("horn"), this.done);
        assertTrue(ship.find("beam").isEmpty());
    }
    // endregion
}
