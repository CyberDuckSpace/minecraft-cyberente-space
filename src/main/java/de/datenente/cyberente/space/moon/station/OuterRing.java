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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.jspecify.annotations.Nullable;

/**
 * A second ring around the zones of {@link StationZone} (User, 2027-01-01): nobody builds there either, but everything can be hurt.
 *
 * <p>What players had built there before stays and works: chests, doors, frames, pistons and water are left alone, crops can be
 * harvested and planted, and nothing explodes or burns. The areas that admins have chosen themselves have no ring.
 */
public final class OuterRing implements Listener {

    /** The rings of a world and the zones they were made for. */
    private record Rings(List<ProtectedZone> zones, List<ProtectedZone> rings) {}

    private final Messages messages;
    private final BuildMode buildMode;
    private final StationZone zone;
    private final BooleanSupplier enabled;
    private final int width;
    private final Map<UUID, Rings> worlds = new ConcurrentHashMap<>();

    /** Side bases of the same kind share the shape of their zone, and so that of their ring. */
    private final Map<ZoneShape, ZoneShape> shapes = new ConcurrentHashMap<>();

    /** @param width blocks from the zone to the outer edge, also above and below it */
    public OuterRing(Messages messages, BuildMode buildMode, StationZone zone, BooleanSupplier enabled, int width) {
        this.messages = messages;
        this.buildMode = buildMode;
        this.zone = zone;
        this.enabled = enabled;
        this.width = width;
    }

    // region Asking
    /** Blocks around the zones in which nobody builds; 0 while it is off. */
    public int width() {
        return this.enabled.getAsBoolean() ? this.width : 0;
    }

    /** Each with its zone in the middle; none while it is off. From any thread. */
    List<ProtectedZone> ringsOf(World world) {
        List<ProtectedZone> zones = this.zone.zonesOf(world);
        if (zones.isEmpty() || !this.enabled.getAsBoolean()) return List.of();
        Rings known = this.worlds.get(world.getUID());
        // The zones get a new list with each new building
        if (known == null || known.zones() != zones) {
            known = new Rings(
                    zones,
                    zones.stream()
                            .filter(inner -> inner.building().area() == null)
                            .map(this::around)
                            .toList());
            this.worlds.put(world.getUID(), known);
        }
        return known.rings();
    }

    private ProtectedZone around(ProtectedZone inner) {
        ZoneShape shape = this.shapes.computeIfAbsent(
                inner.shape(),
                unknown -> new ZoneShape(inner.building().blocks().keySet(), ZoneShape.MARGIN + this.width));
        return new ProtectedZone(inner.building(), shape);
    }

    /** Whether the block is in the ring and not in a zone. From any thread. */
    public boolean isIn(Block block) {
        List<ProtectedZone> rings = ringsOf(block.getWorld());
        return !rings.isEmpty()
                && BorderWall.contains(rings, block.getX(), block.getY(), block.getZ())
                && !this.zone.isProtected(block);
    }
    // endregion

    // region Changes
    private void refuse(Cancellable event, Block block, @Nullable Entity cause) {
        if (this.buildMode.isOn(cause) || !isIn(block)) return;
        event.setCancelled(true);
        if (!(cause instanceof Player player)) return;
        boolean isAdmin = player.hasPermission(BuildMode.PERMISSION);
        player.sendActionBar(this.messages.text(isAdmin ? "build.ring-admin" : "build.ring"));
    }

    /** Fields and the like that were there before. */
    private static boolean isPlant(Block block) {
        Material type = block.getType();
        return type != Material.FIRE && block.getBlockData() instanceof Ageable
                || type == Material.MELON
                || type == Material.PUMPKIN;
    }

    /** As early as the one for the zones. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!isPlant(event.getBlock())) refuse(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!isPlant(event.getBlock())) refuse(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        refuse(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        refuse(event, event.getBlock(), event.getPlayer());
    }

    /** Only players with their tools and monsters: sand still falls and sheep still eat. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        Entity entity = event.getEntity();
        boolean isComposter = event.getBlock().getType() == Material.COMPOSTER;
        if (entity instanceof Enemy || entity instanceof Player && !isComposter) {
            refuse(event, event.getBlock(), entity);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        refuse(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        refuse(event, event.getBlock(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isIn);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isIn);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        refuse(event, event.getEntity().getLocation().getBlock(), event.getPlayer());
    }

    /** By somebody or an explosion; what hangs in a frame can be taken out. */
    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        refuse(event, event.getEntity().getLocation().getBlock(), event.getRemover());
    }

    /** Boats, carts and vehicles are not built. */
    @EventHandler(ignoreCancelled = true)
    public void onEntityPlace(EntityPlaceEvent event) {
        if (ZoneDecoration.isDecoration(event.getEntity())) {
            refuse(event, event.getEntity().getLocation().getBlock(), event.getPlayer());
        }
    }
    // endregion
}
