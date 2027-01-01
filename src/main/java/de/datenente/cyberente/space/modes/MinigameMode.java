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
package de.datenente.cyberente.space.modes;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * A minigame as a mode of Core: inventory, ender chest and purse of its own. Every world of the minigame is brought into it;
 * which worlds and players are in it is then only asked of {@link PlayModes}.
 */
public final class MinigameMode implements Listener {

    /**
     * Which mode it is.
     *
     * @param mode never change its id: inventories and money are saved with it
     * @param name for players
     * @param isConfigured whether a world of {@code worlds.json} belongs to it, by its name
     * @param isLoaded whether a loaded world belongs to it
     */
    public record Kind(PlayMode mode, String name, Predicate<String> isConfigured, Predicate<World> isLoaded) {}

    private final Logger logger;
    private final PlayModes modes;
    private final WorldsConfig worlds;
    private final Kind kind;

    public MinigameMode(Logger logger, PlayModes modes, WorldsConfig worlds, Kind kind) {
        this.logger = logger;
        this.modes = modes;
        this.worlds = worlds;
        this.kind = kind;
    }

    /** For the worlds Core knows already. Without any there is no mode, most servers never have one. */
    public void start() {
        List<String> known = this.worlds.getWorlds().keySet().stream()
                .filter(this.kind.isConfigured())
                .toList();
        // Also if all of them are gone: the items and the money are still there, and they need its name
        if (!known.isEmpty() || this.modes.all().contains(this.kind.mode())) register(known);
    }

    /** For the worlds of {@code bukkit.yml}. On the global region. */
    public void addLoaded() {
        Bukkit.getWorlds().forEach(this::add);
    }

    @EventHandler
    public void onLoad(WorldLoadEvent event) {
        add(event.getWorld());
    }

    private void add(World world) {
        if (this.kind.isLoaded().test(world) && !isIn(world)) register(List.of(world.getName()));
    }

    /** Brings worlds into the mode, whatever group they were in. */
    public void register(Collection<String> worlds) {
        try {
            this.modes.register(this.kind.mode().id(), this.kind.name(), worlds);
        } catch (IllegalStateException mistake) {
            this.logger.log(
                    Level.WARNING,
                    this.kind.name() + " stays closed, its worlds " + worlds + " have no mode of their own",
                    mistake);
        }
    }

    /** Whether nobody gets the items of this world anywhere else. From any thread. */
    public boolean isIn(World world) {
        return isIn(world.getName());
    }

    /** The same for a world that may not be loaded. */
    public boolean isIn(String world) {
        return this.modes.ofWorld(world).equals(this.kind.mode());
    }

    /** Whether he has the items of the minigame already; on Folia that is up to a second after he came. */
    public boolean isIn(Player player) {
        return this.modes.of(player).equals(this.kind.mode());
    }
}
