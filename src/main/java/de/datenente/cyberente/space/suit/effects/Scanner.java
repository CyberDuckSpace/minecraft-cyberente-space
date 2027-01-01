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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Shows the ores around a player, only to them: on Java they glow through the rock for some seconds. Bedrock has no such
 * outlines, there trails lead towards the nearest ones. Everybody also gets it as text.
 */
public final class Scanner {

    /** @param pauseSeconds until the next scan */
    private record Range(int blocks, int seconds, int pauseSeconds) {}

    private static final List<Range> RANGES = List.of(new Range(8, 6, 30), new Range(12, 9, 20), new Range(16, 12, 12));

    /** Also in weak armor. */
    private static final int MIN_BLOCKS = 4;

    /** What glows at once, the nearest first. */
    private static final int MAX_ORES = 80;

    private static final int MAX_TRAILS = 5;
    private static final double TRAIL_LENGTH = 6;
    private static final double TRAIL_STEP = 0.4;
    private static final Color GLOW = Color.fromRGB(0x55, 0xFF, 0xFF);
    private static final Particle.DustOptions TRAIL = new Particle.DustOptions(GLOW, 0.8f);

    // Asked for a block, an old material starts the support for old versions, which takes the server five seconds
    private static final Set<Material> ORES = EnumSet.copyOf(Arrays.stream(Material.values())
            .filter(type -> !type.isLegacy() && type.isBlock())
            .filter(type -> type.name().endsWith("_ORE") || type == Material.ANCIENT_DEBRIS)
            .toList());

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Predicate<Player> bedrock;

    /** When somebody may scan again. */
    private final Map<UUID, Long> ready = new ConcurrentHashMap<>();

    Scanner(Plugin plugin, TaskScheduler scheduler, Messages messages, Predicate<Player> bedrock) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.messages = messages;
        this.bedrock = bedrock;
    }

    void scan(Player player, Worn worn) {
        int level = worn.level(SuitModule.SCANNER);
        if (level == 0) {
            this.messages.send(player, "suit.scanner.none");
            return;
        }
        long now = System.currentTimeMillis();
        long wait = this.ready.getOrDefault(player.getUniqueId(), 0L) - now;
        if (wait > 0) {
            this.messages.send(player, "suit.scanner.wait", Math.ceilDiv(wait, 1000L));
            return;
        }
        Range range = RANGES.get(level - 1);
        this.ready.put(player.getUniqueId(), now + range.pauseSeconds() * 1000L);
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.8f);
        int blocks = Math.max(MIN_BLOCKS, (int) Math.round(worn.scaled(SuitModule.SCANNER, range.blocks())));
        List<Block> ores = find(player.getEyeLocation(), blocks);
        if (ores.isEmpty()) {
            this.messages.send(player, "suit.scanner.nothing", blocks);
            return;
        }
        tell(player, ores);
        if (this.bedrock.test(player)) trails(player, ores, range.seconds());
        else ores.stream().limit(MAX_ORES).forEach(ore -> glow(player, ore, range.seconds()));
    }

    void forget(Player player) {
        this.ready.remove(player.getUniqueId());
    }

    // region Looking
    /** The ores in the ball around this place, the nearest first. On Folia only those of the own region. */
    private static List<Block> find(Location eyes, int radius) {
        Block center = eyes.getBlock();
        List<Block> ores = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                Block column = center.getRelative(x, 0, z);
                if (!isReadable(column)) continue;
                for (int y = -radius; y <= radius; y++) {
                    if (x * x + y * y + z * z > radius * radius) continue;
                    Block block = column.getRelative(0, y, 0);
                    if (isOre(block)) ores.add(block);
                }
            }
        }
        ores.sort(Comparator.comparingDouble(ore -> distance(ore, eyes)));
        return ores;
    }

    private static boolean isReadable(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                && Bukkit.isOwnedByCurrentRegion(block);
    }

    private static boolean isOre(Block block) {
        return ORES.contains(block.getType()) || PlanetOre.at(block).isPresent();
    }

    private static double distance(Block ore, Location eyes) {
        return ore.getLocation().toCenterLocation().distance(eyes);
    }
    // endregion

    // region Showing
    private void tell(Player player, List<Block> ores) {
        Block nearest = ores.getFirst();
        Location eyes = player.getEyeLocation();
        int up = nearest.getY() - eyes.getBlockY();
        String height = up > 0 ? "suit.scanner.above" : up < 0 ? "suit.scanner.below" : "suit.scanner.level";
        this.messages.send(
                player,
                "suit.scanner.found",
                ores.size(),
                Math.round(distance(nearest, eyes)),
                this.messages.text(direction(nearest.getX() + 0.5 - eyes.getX(), nearest.getZ() + 0.5 - eyes.getZ())),
                this.messages.text(height, Math.abs(up)));
    }

    /** One of the four directions, as key of its name. */
    static String direction(double x, double z) {
        if (Math.abs(x) > Math.abs(z)) return x > 0 ? "suit.scanner.east" : "suit.scanner.west";
        return z > 0 ? "suit.scanner.south" : "suit.scanner.north";
    }

    /** Glowing things are seen through walls. Slightly smaller than the block, so it stays inside of it. */
    private void glow(Player player, Block ore, int seconds) {
        BlockDisplay display = ore.getWorld().spawn(ore.getLocation(), BlockDisplay.class, spawned -> {
            spawned.setPersistent(false);
            spawned.setVisibleByDefault(false);
            spawned.setBlock(ore.getBlockData());
            spawned.setGlowing(true);
            spawned.setGlowColorOverride(GLOW);
        });
        player.showEntity(this.plugin, display);
        this.scheduler.runOnLater(display, display::remove, null, seconds * 20L);
    }

    private void trails(Player player, List<Block> ores, int seconds) {
        List<Location> targets = ores.stream()
                .limit(MAX_TRAILS)
                .map(ore -> ore.getLocation().toCenterLocation())
                .toList();
        for (int second = 0; second < seconds; second++) {
            this.scheduler.runOnLater(
                    player, () -> targets.forEach(target -> trail(player, target)), null, 1L + second * 20L);
        }
    }

    private static void trail(Player player, Location target) {
        Location start = player.getEyeLocation().subtract(0, 0.5, 0);
        if (start.getWorld() != target.getWorld()) return;
        Vector way = target.toVector().subtract(start.toVector());
        double length = Math.min(TRAIL_LENGTH, way.length());
        way.normalize();
        for (double distance = 1; distance <= length; distance += TRAIL_STEP) {
            Location place = start.clone().add(way.clone().multiply(distance));
            player.spawnParticle(Particle.DUST, place, 1, 0, 0, 0, 0, TRAIL);
        }
    }
    // endregion
}
