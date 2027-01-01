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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * The islands as a mode of Core: inventory, ender chest, purse, bank and rewards of their own. Every world with islands is
 * brought into it; which worlds and players are in it is then only asked of {@link PlayModes}.
 */
public final class LuckyMode implements Listener {

    /** Never change it: inventories and money are saved with it. */
    static final PlayMode MODE = new PlayMode("lucky_block");

    private final Logger logger;
    private final PlayModes modes;
    private final WorldsConfig worlds;
    private final String name;

    /** @param name for players */
    LuckyMode(Logger logger, PlayModes modes, WorldsConfig worlds, String name) {
        this.logger = logger;
        this.modes = modes;
        this.worlds = worlds;
        this.name = name;
    }

    /** For the worlds Core knows already. Without any there is no mode, most servers never have one. */
    void start() {
        List<String> known = this.worlds.getWorlds().entrySet().stream()
                .filter(world ->
                        LuckyGenerator.TYPE.equalsIgnoreCase(world.getValue().getGenerator()))
                .map(Map.Entry::getKey)
                .toList();
        // Also if all of them are gone: the money is still there, and it needs its name
        if (!known.isEmpty() || this.modes.all().contains(MODE)) register(known);
    }

    /** For the worlds of {@code bukkit.yml}. On the global region. */
    void addLoaded() {
        Bukkit.getWorlds().forEach(this::add);
    }

    @EventHandler
    public void onLoad(WorldLoadEvent event) {
        add(event.getWorld());
    }

    private void add(World world) {
        if (LuckyGenerator.hasIslands(world) && !isIn(world)) register(List.of(world.getName()));
    }

    private void register(Collection<String> worlds) {
        try {
            this.modes.register(MODE.id(), this.name, worlds);
        } catch (IllegalStateException mistake) {
            this.logger.log(
                    Level.WARNING, "The Lucky Blocks stay closed, the islands have no mode of their own", mistake);
        }
    }

    /** Whether nobody gets the items of this world anywhere else. From any thread. */
    boolean isIn(World world) {
        return this.modes.of(world).equals(MODE);
    }

    /** Whether he has the items of the islands already; on Folia that is up to a second after he came. */
    boolean isIn(Player player) {
        return this.modes.of(player).equals(MODE);
    }
}
