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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.discovery.Discoveries;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.warps.WarpGroups;
import de.datenente.cyberente.warps.FixedWarp;
import de.datenente.cyberente.warps.Warps;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * A warp to every side base that a player has found, or to all if each player has to find them: then it is only there for who
 * has. CyberEnte cannot take a warp away again, so without its base one has no
 * place and is hidden.
 */
final class BaseWarps {

    private final Messages messages;
    private final Warps warps;
    private final BaseDirectory directory;
    private final BaseRegistry registry;
    private final Discoveries discoveries;
    private final Predicate<Planet> enabled;

    /** The ids of those that are there already. */
    private final Set<String> added = ConcurrentHashMap.newKeySet();

    /** @param enabled whether the warps of a planet are open */
    BaseWarps(
            Messages messages,
            Warps warps,
            BaseDirectory directory,
            BaseRegistry registry,
            Discoveries discoveries,
            Predicate<Planet> enabled) {
        this.messages = messages;
        this.warps = warps;
        this.directory = directory;
        this.registry = registry;
        this.discoveries = discoveries;
        this.enabled = enabled;
    }

    /** Adds what is missing. */
    void refresh(World world, Planet planet) {
        this.registry
                .sideBases(world)
                .filter(this::isOpen)
                .filter(base -> this.added.add(base.id()))
                .forEach(base -> this.warps.add(new FixedWarp(
                                BaseDirectory.warpId(base),
                                this.directory.name(base.name()),
                                icon(planet),
                                () -> place(planet, base.id()),
                                WarpGroups.of(this.messages, planet))
                        .onlyFor(player -> isKnown(player, planet, base.id()))));
    }

    private static Material icon(Planet planet) {
        return switch (planet) {
            case MOON -> Material.QUARTZ_BLOCK;
            default -> Material.ORANGE_CONCRETE;
        };
    }

    private boolean isOpen(SmallBase base) {
        return base.isFound() || base.isDone() && this.discoveries.isOn();
    }

    /** From any thread. */
    private boolean isKnown(Player player, Planet planet, String id) {
        return places(planet, id).anyMatch(base -> this.discoveries.isKnown(player, base));
    }

    /** In the first world with this base. From any thread. */
    private Optional<Location> place(Planet planet, String id) {
        if (!this.enabled.test(planet)) return Optional.empty();
        return places(planet, id).map(OfficialBase::place).findFirst();
    }

    private Stream<OfficialBase> places(Planet planet, String id) {
        return Bukkit.getWorlds().stream()
                .filter(world -> Planet.of(world).filter(planet::equals).isPresent())
                .flatMap(world -> this.registry
                        .sideBases(world)
                        .filter(base -> isOpen(base) && base.id().equals(id))
                        .map(base -> this.directory.official(world, planet, base)));
    }
}
