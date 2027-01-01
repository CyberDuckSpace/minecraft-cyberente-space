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
import de.datenente.cyberente.configuration.mappings.WorldsObject;
import de.datenente.cyberente.space.modes.PlayMode;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * The world group of the islands: players have another inventory there. A world without a group gets one of its own. Without
 * that nothing may be opened, otherwise the loot would end up in the other worlds.
 */
public final class LuckyGroup implements Listener {

    /** Core calls the worlds without a group so. */
    private static final String NO_GROUP = "default";

    private static final String SECOND_NAME = "_islands";

    private final Logger logger;
    private final WorldsConfig worlds;
    private final Predicate<String> isLucky;

    public LuckyGroup(Logger logger, WorldsConfig worlds) {
        this(logger, worlds, name -> isLucky(worlds, name));
    }

    /** @param isLucky whether the world of this name has the islands */
    LuckyGroup(Logger logger, WorldsConfig worlds, Predicate<String> isLucky) {
        this.logger = logger;
        this.worlds = worlds;
        this.isLucky = isLucky;
    }

    private static boolean isLucky(WorldsConfig worlds, String name) {
        World world = Bukkit.getWorld(name);
        if (world != null) return PlayMode.of(world) == PlayMode.LUCKY;
        WorldsObject.Worlds saved = worlds.getWorld(name);
        return saved != null && LuckyGenerator.TYPE.equalsIgnoreCase(saved.getGenerator());
    }

    @EventHandler
    public void onLoad(WorldLoadEvent event) {
        if (PlayMode.of(event.getWorld()) == PlayMode.LUCKY)
            ensure(event.getWorld().getName());
    }

    /** For the worlds that are there before this plugin. On the global region. */
    void ensureAll() {
        Bukkit.getWorlds().stream()
                .filter(world -> PlayMode.of(world) == PlayMode.LUCKY)
                .map(World::getName)
                .forEach(this::ensure);
    }

    /** Gives the world a group of its own if it has none, and warns if it shares one. */
    void ensure(String world) {
        if (this.worlds.getWorldGroupKey(world) == null) {
            String group = this.worlds.hasWorldGroup(world) ? world + SECOND_NAME : world;
            this.worlds.addWorldGroup(group, world);
            this.logger.info("World " + world + " is in the new world group " + group + " with its own inventories");
        }
        if (!isSeparate(world)) {
            this.logger.warning("World " + world + " shares its inventories with other worlds: the Lucky Blocks stay "
                    + "closed until it has a world group of its own, see /worlds group");
        }
    }

    /** Whether nobody gets the items of this world anywhere else. From any thread. */
    boolean isSeparate(String world) {
        String group = this.worlds.getWorldGroupKey(world);
        if (group == null || group.equals(NO_GROUP)) return false;
        List<String> members = this.worlds.getWorldGroup(group);
        return members != null && members.stream().allMatch(this.isLucky);
    }
}
