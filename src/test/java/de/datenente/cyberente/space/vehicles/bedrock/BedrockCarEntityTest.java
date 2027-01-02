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
package de.datenente.cyberente.space.vehicles.bedrock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.geyser.SpaceExtension;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.updater.Version;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BedrockCarEntityTest {

    /** Geyser without a server. */
    private static final class FakeEntities implements BedrockEntities {
        private boolean available = true;
        private final Set<UUID> known = new HashSet<>();
        private final List<BedrockCar> sent = new ArrayList<>();
        private Supplier<BedrockCar> look;
        private Consumer<UUID> replaced;

        @Override
        public boolean isAvailable() {
            return this.available;
        }

        @Override
        public void replace(UUID entity, Supplier<BedrockCar> newLook, Consumer<UUID> onReplaced) {
            this.known.add(entity);
            this.look = newLook;
            this.replaced = onReplaced;
        }

        @Override
        public void update(UUID entity, BedrockCar newLook, Set<UUID> viewers) {
            this.sent.add(newLook);
        }

        @Override
        public void forget(UUID entity) {
            this.known.remove(entity);
        }
    }

    private final FakeEntities geyser = new FakeEntities();
    private final Plugin plugin = mock(Plugin.class);
    private final Player viewer = mock(Player.class);
    private final Entity seat = mock(Entity.class);
    private final TextDisplay carrier = mock(TextDisplay.class);
    private final List<UUID> seen = new ArrayList<>();
    private final UUID player = UUID.randomUUID();
    private BedrockCarEntity car;

    @BeforeEach
    void setUp() {
        World world = mock(World.class);
        when(this.seat.getWorld()).thenReturn(world);
        when(world.spawn(any(), any(Class.class), any(Consumer.class))).thenReturn(this.carrier);
        when(this.seat.getLocation()).thenReturn(new Location(world, 0, 0, 0));
        when(this.carrier.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.carrier.isValid()).thenReturn(true);
        when(this.viewer.getUniqueId()).thenReturn(this.player);
        this.car = new BedrockCarEntity(this.plugin, () -> this.geyser, "red", this.seen::add);
    }

    @Test
    void theNamesAreThoseOfTheExtension() {
        assertEquals(SpaceExtension.BATTLE_CAR, BedrockCar.ID);
        assertEquals(SpaceExtension.NAMESPACE, BedrockCar.NAMESPACE);
        assertEquals(SpaceExtension.MAX_SPEED, BedrockCar.MAX_SPEED);
        assertEquals(SpaceExtension.LAST_COLOR, CarColors.NAMES.size() - 1);
    }

    @Test
    void withoutGeyserThereIsNoSecondEntity() {
        this.geyser.available = false;

        this.car.showTo(this.viewer, this.seat, 0f);

        verify(this.seat, never()).addPassenger(any());
        assertFalse(this.car.isSeenBy(this.player));
    }

    @Test
    void theArmorStandStaysUntilGeyserHasReplacedTheEntity() {
        this.car.showTo(this.viewer, this.seat, 0f);
        verify(this.viewer).showEntity(this.plugin, this.carrier);
        assertFalse(this.car.isSeenBy(this.player));

        this.geyser.replaced.accept(this.player);

        assertTrue(this.car.isSeenBy(this.player));
        assertEquals(List.of(this.player), this.seen);
    }

    @Test
    void whoComesBackStartsWithTheArmorStand() {
        this.car.showTo(this.viewer, this.seat, 0f);
        this.geyser.replaced.accept(this.player);
        when(this.viewer.canSee(this.carrier)).thenReturn(true);
        this.car.showTo(this.viewer, this.seat, 0f);
        assertTrue(this.car.isSeenBy(this.player));

        when(this.viewer.canSee(this.carrier)).thenReturn(false);
        this.car.showTo(this.viewer, this.seat, 0f);

        assertFalse(this.car.isSeenBy(this.player));
    }

    @Test
    void switchedOffOrBrokenEverybodyNeedsTheArmorStand() {
        this.car.showTo(this.viewer, this.seat, 0f);
        this.geyser.replaced.accept(this.player);

        this.geyser.available = false;

        assertFalse(this.car.isSeenBy(this.player));
        this.car.showTo(this.viewer, this.seat, 0f);
        verify(this.viewer).hideEntity(this.plugin, this.carrier);
    }

    @Test
    void onlyChangesAreSentAndOnlyIfSomebodySeesThem() {
        this.car.showTo(this.viewer, this.seat, 0f);
        this.car.signal(BedrockSignal.DRIVEN | BedrockSignal.DARK);
        assertTrue(this.geyser.sent.isEmpty());
        assertTrue(this.geyser.look.get().has(BedrockSignal.DARK), "whoever sees it later gets it with the car");

        this.geyser.replaced.accept(this.player);
        this.car.move(10f, 0.6, false);
        this.car.move(20f, 0.601, false);
        this.car.move(20f, -0.1, true);
        this.car.paint("blue");

        int driving = BedrockSignal.DRIVEN | BedrockSignal.DARK;
        int red = CarColors.NAMES.indexOf("red");
        assertEquals(
                List.of(
                        new BedrockCar(red, driving, 24, false),
                        new BedrockCar(red, driving, -4, true),
                        new BedrockCar(CarColors.NAMES.indexOf("blue"), driving, -4, true)),
                this.geyser.sent);
    }

    @Test
    void withoutItsPackTheCarWouldBeInvisible() {
        assertFalse(BedrockCar.isIn(Optional.empty()));
        assertFalse(BedrockCar.isIn(Optional.of(Version.of(4, 1, 2))));
        assertTrue(BedrockCar.isIn(Optional.of(BedrockCar.FIRST_PACK)));
        assertTrue(BedrockCar.isIn(Optional.of(Version.of(4, 3, 0))));
    }

    @Test
    void theSpeedStaysInItsLimits() {
        assertEquals(BedrockCar.MAX_SPEED, BedrockCar.of("red").moving(9, false).speed());
        assertEquals(
                -BedrockCar.MAX_SPEED, BedrockCar.of("red").moving(-9, false).speed());
    }

    @Test
    void theEntityIsForgottenWithTheCar() {
        this.car.showTo(this.viewer, this.seat, 0f);
        assertSame(this.carrier, this.car.close());
        assertTrue(this.geyser.known.isEmpty());
    }
}
