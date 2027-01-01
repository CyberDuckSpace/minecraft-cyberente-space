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
package de.datenente.cyberente.space.compass;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Tells players without a spaceship how they get to a {@link Destination} in another world. */
public final class ShipHint {

    private static final String COMMAND = "/vehicle fly ";

    private final Messages messages;
    private final BooleanSupplier enabled;

    /** @param enabled whether there are spaceships at the moment */
    public ShipHint(Messages messages, BooleanSupplier enabled) {
        this.messages = messages;
        this.enabled = enabled;
    }

    public static ShipHint of(Messages messages, Features features) {
        return new ShipHint(messages, () -> features.isOn(Feature.UFO) || features.isOn(Feature.SHIPS));
    }

    /** Nothing if no ship flies there. */
    public void tell(Player player, World target) {
        if (!this.enabled.getAsBoolean()) return;
        if (Planet.of(target).filter(Planet.NETHER::equals).isPresent()) {
            this.messages.send(player, "base.way-by-portal");
            return;
        }
        word(target).ifPresent(word -> this.messages.send(player, "base.way-by-ship", COMMAND + word));
    }

    private static Optional<String> word(World target) {
        if (target.getGenerator() instanceof LobbyGenerator) return Optional.of(Feature.SPACE_STATION.word());
        return Planet.of(target).map(Planet::id);
    }
}
