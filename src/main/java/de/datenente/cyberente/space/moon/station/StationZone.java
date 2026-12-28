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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Protects what the plugin has built: stations, landing pads and the tunnel between them. Inside only the blocks of the
 * building themselves; around it ({@link ZoneShape#MARGIN}) nobody digs up the ground. Whether players may put own
 * blocks there and take them away again is a switch, water and lava never go in. The fields of the greenhouse can be
 * harvested when they are ripe and plant themselves again. Admins change everything with {@link BuildMode}.
 */
public final class StationZone implements Listener {

    /**
     * A finished building in its world, with the blocks that belong to it.
     *
     * @param crops what grows on its fields
     */
    record Building(StationSite site, int floor, Map<BlockPos, Material> blocks, Map<BlockPos, Material> crops) {

        Building(StationSite site, int floor, Map<BlockPos, Material> blocks) {
            this(site, floor, blocks, Map.of());
        }

        Building(Entry entry, Map<BlockPos, Material> blocks) {
            this(entry.site(), entry.floor(), blocks);
        }

        /** A place for crops; players can also plant another kind there. */
        boolean isField(int x, int y, int z) {
            return this.crops.containsKey(new BlockPos(x - this.site.x(), y - this.floor, z - this.site.z()));
        }

        boolean has(int x, int y, int z, Material type) {
            return this.blocks.get(new BlockPos(x - this.site.x(), y - this.floor, z - this.site.z())) == type;
        }
    }

    /** A building with the ground around it. */
    private record Zone(Building building, ZoneShape shape) {

        boolean isInside(Block block) {
            return this.shape.isInside(x(block), y(block), z(block));
        }

        boolean isAround(Block block) {
            return this.shape.isAround(x(block), y(block), z(block));
        }

        private int x(Block block) {
            return block.getX() - this.building.site().x();
        }

        private int y(Block block) {
            return block.getY() - this.building.floor();
        }

        private int z(Block block) {
            return block.getZ() - this.building.site().z();
        }
    }

    private static final Set<Material> CROPS =
            Set.of(Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BuildMode buildMode;

    /** Whether players may put own blocks into the zones. */
    private final BooleanSupplier open;

    private final List<Function<World, Stream<Building>>> sources = new CopyOnWriteArrayList<>();
    private final Map<UUID, List<Zone>> zones = new ConcurrentHashMap<>();

    public StationZone(TaskScheduler scheduler, Messages messages, BuildMode buildMode, BooleanSupplier open) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.buildMode = buildMode;
        this.open = open;
    }

    /** @param source asked on the global region */
    void add(Function<World, Stream<Building>> source) {
        this.sources.add(source);
    }

    /** Looks for finished buildings. On the global region. */
    public void refresh(World world) {
        List<Zone> found = this.sources.stream()
                .flatMap(source -> source.apply(world))
                .map(building ->
                        new Zone(building, new ZoneShape(building.blocks().keySet())))
                .toList();
        List<Zone> before = this.zones.put(world.getUID(), found);
        // Fields harvested before they planted themselves again
        if (before == null || before.size() < found.size()) found.forEach(zone -> plantMissing(world, zone.building()));
    }

    private void plantMissing(World world, Building building) {
        building.crops().forEach((pos, crop) -> {
            Location place = new Location(
                    world,
                    building.site().x() + pos.x(),
                    building.floor() + pos.y(),
                    building.site().z() + pos.z());
            world.getChunkAtAsync(place)
                    .thenRun(() -> this.scheduler.runAt(place, () -> {
                        Block field = place.getBlock();
                        boolean free = field.isEmpty()
                                && field.getRelative(BlockFace.DOWN).getType() == Material.FARMLAND;
                        if (free) field.setType(crop);
                    }));
        });
    }

    /** What grows on the fields of a building. */
    static Map<BlockPos, Material> crops(Map<BlockPos, String> blueprint) {
        Map<BlockPos, Material> crops = new HashMap<>();
        blueprint.forEach((pos, block) -> {
            Material type = Material.matchMaterial(block.replaceFirst("\\[.*", ""));
            if (CROPS.contains(type)) crops.put(pos, type);
        });
        return Map.copyOf(crops);
    }

    /** What belongs to a building: no air and no plants. */
    static Map<BlockPos, Material> solid(Map<BlockPos, String> blueprint) {
        Map<BlockPos, Material> solid = new HashMap<>();
        blueprint.forEach((pos, block) -> {
            int properties = block.indexOf('[');
            String name = properties < 0 ? block : block.substring(0, properties);
            if (!StationBlueprint.isPlantOrAir(name)) solid.put(pos, Material.matchMaterial(name));
        });
        return Map.copyOf(solid);
    }

    // region Asking
    private boolean isProtected(Block block) {
        return isProtected(block, block.getType());
    }

    private boolean isProtected(Block block, Material type) {
        List<Zone> all = zonesOf(block);
        if (all.stream().anyMatch(zone -> zone.building().has(block.getX(), block.getY(), block.getZ(), type))) {
            return true;
        }
        if (isCrop(block, type, all)) return true;
        if (isAround(block, all)) return !this.open.getAsBoolean() || isGround(type);
        return !this.open.getAsBoolean() && isInside(block, all);
    }

    private static boolean isCrop(Block block, Material type, List<Zone> all) {
        return CROPS.contains(type)
                && all.stream().anyMatch(zone -> zone.building().isField(block.getX(), block.getY(), block.getZ()));
    }

    private static boolean isInside(Block block, List<Zone> all) {
        return all.stream().anyMatch(zone -> zone.isInside(block));
    }

    private boolean isInZone(Block block) {
        return zonesOf(block).stream().anyMatch(zone -> zone.isInside(block) || zone.isAround(block));
    }

    private List<Zone> zonesOf(Block block) {
        return this.zones.getOrDefault(block.getWorld().getUID(), List.of());
    }

    /** Close to a building and not inside of another one. */
    private static boolean isAround(Block block, List<Zone> all) {
        return all.stream().anyMatch(zone -> zone.isAround(block)) && !isInside(block, all);
    }

    /** Of the moon and of Mars. */
    private static boolean isGround(Material type) {
        return MoonGround.isNatural(type) || type == Material.RED_SANDSTONE || type == PlanetOre.MARS_ORE.material();
    }

    private void protect(Cancellable event, Block block, Material type, @Nullable Entity cause) {
        if (isProtected(block, type)) refuse(event, cause);
    }

    /** Something new at this place, where {@code replaced} is now. */
    private void protectFromBuilding(Cancellable event, Block block, Material replaced, Player player) {
        List<Zone> all = zonesOf(block);
        boolean closed = !this.open.getAsBoolean() && isInZone(block) && !isCrop(block, block.getType(), all);
        boolean own =
                all.stream().anyMatch(zone -> zone.building().has(block.getX(), block.getY(), block.getZ(), replaced));
        if (closed || own) refuse(event, player);
    }

    private void refuse(Cancellable event, @Nullable Entity cause) {
        if (this.buildMode.isOn(cause)) return;
        event.setCancelled(true);
        if (cause instanceof Player player) {
            boolean admin = player.hasPermission(BuildMode.PERMISSION);
            player.sendActionBar(this.messages.text(admin ? "build.protected-admin" : "build.protected"));
        }
    }
    // endregion

    // region Changes
    /** Before the listeners for ores and lasers. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        if (isCrop(block, block.getType(), zonesOf(block)) && !this.buildMode.isOn(player)) {
            event.setCancelled(true);
            harvest(block, player);
            return;
        }
        protect(event, block, block.getType(), player);
    }

    /** Ripe crops drop as usual and grow again at once; others stay, or seeds would come out of nothing. */
    private void harvest(Block block, Player player) {
        if (!(block.getBlockData() instanceof Ageable crop)) return;
        if (crop.getAge() < crop.getMaximumAge()) {
            player.sendActionBar(this.messages.text("build.unripe"));
            return;
        }
        Location middle = block.getLocation().toCenterLocation();
        Collection<ItemStack> drops = block.getDrops(player.getInventory().getItemInMainHand(), player);
        block.getWorld().playEffect(block.getLocation(), Effect.STEP_SOUND, block.getType());
        crop.setAge(0);
        block.setBlockData(crop);
        if (player.getGameMode() == GameMode.CREATIVE) return;
        drops.forEach(drop -> block.getWorld().dropItemNaturally(middle, drop));
    }

    /** Into the water of the greenhouse. Ice would melt. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.getBlock().getType() == Material.ICE && isInZone(event.getBlock())) {
            refuse(event, event.getPlayer());
            return;
        }
        protectFromBuilding(
                event, event.getBlock(), event.getBlockReplacedState().getType(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (isInZone(event.getBlock())) refuse(event, event.getPlayer());
    }

    /** Water and lava from outside. */
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (isInZone(event.getToBlock()) && !isInZone(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!(event.getBlock().getBlockData() instanceof Directional dispenser)) return;
        boolean bucket = event.getItem().getType().name().endsWith("_BUCKET");
        if (bucket && isInZone(event.getBlock().getRelative(dispenser.getFacing()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), event.getPlayer());
    }

    /** Mobs that take blocks, and trampled fields. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isProtected);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isProtected);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtected)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtected)) event.setCancelled(true);
    }
    // endregion
}
