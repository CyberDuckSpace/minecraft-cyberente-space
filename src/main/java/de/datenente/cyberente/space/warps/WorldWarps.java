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
package de.datenente.cyberente.space.warps;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.warps.FixedWarp;
import de.datenente.cyberente.warps.WarpGroup;
import de.datenente.cyberente.warps.Warps;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * A fixed warp to the spawn of every world, by its name, as long as it is loaded. Not for the main world with its Nether and
 * End, which players shall not see, and not where a warp of the {@link StationWarps} leads.
 */
public final class WorldWarps implements Listener {

    private static final Set<NamespacedKey> HIDDEN = Set.of(
            NamespacedKey.minecraft("overworld"),
            NamespacedKey.minecraft("the_nether"),
            NamespacedKey.minecraft("the_end"));

    /** What {@link FixedWarp} takes. */
    private static final Pattern ID = Pattern.compile("[\\p{L}\\p{N}_-]{1,32}");

    private final Warps warps;
    private final Features features;
    private final WarpGroup group;
    private final Predicate<World> hasWarp;

    /** Worlds that have been given a warp: it cannot be taken away, but it hides while the world is gone. */
    private final Set<String> known = ConcurrentHashMap.newKeySet();

    /** @param hasWarp whether another warp leads into this world */
    public WorldWarps(Messages messages, Warps warps, Features features, Predicate<World> hasWarp) {
        this.warps = warps;
        this.features = features;
        this.group = WarpGroups.worlds(messages);
        this.hasWarp = hasWarp;
        features.onChange(Feature.WORLD_WARPS, on -> addAll());
    }

    /** For the worlds that are there before this plugin. */
    public void addAll() {
        Bukkit.getWorlds().forEach(this::add);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoad(WorldLoadEvent event) {
        add(event.getWorld());
    }

    /** Only while it is on: a fixed warp hides one of the same name that an admin has set. */
    private void add(World world) {
        String name = world.getName();
        String id = name.toLowerCase(Locale.ROOT);
        if (!this.features.isOn(Feature.WORLD_WARPS) || HIDDEN.contains(world.getKey())) return;
        if (!ID.matcher(id).matches() || !this.known.add(name)) return;
        this.warps.add(
                new FixedWarp(id, Component.text(name), icon(world.getEnvironment()), () -> place(name), this.group));
    }

    /** From any thread. */
    private Optional<Location> place(String name) {
        if (!this.features.isOn(Feature.WORLD_WARPS)) return Optional.empty();
        return Optional.ofNullable(Bukkit.getWorld(name))
                .filter(world -> !this.hasWarp.test(world))
                .map(LobbyHome::spawn);
    }

    private static Material icon(World.Environment environment) {
        return switch (environment) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE_BRICKS;
            default -> Material.GRASS_BLOCK;
        };
    }
}
