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
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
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
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Protects what the plugin has built, stations, landing pads and the tunnel between them, with everything around it
 * ({@link ZoneShape#MARGIN}): nobody places or breaks anything there. Doors, buttons, chests, composters, cauldrons and the like can be
 * used. The fields of the greenhouse can be harvested when they are ripe and plant themselves again. Admins change everything with
 * {@link BuildMode}. See also {@link ZoneDecoration}.
 */
public final class StationZone implements Listener {

    /**
     * A finished building in its world, with the blocks that belong to it.
     *
     * @param crops what grows on its fields
     * @param isMain whether it belongs to the main station of its world
     * @param area the opposite corner of its zone, if an admin has chosen that: then nobody knows its blocks, and the site with
     *     the floor is the first corner
     */
    public record Building(
            StationSite site,
            int floor,
            Map<BlockPos, Material> blocks,
            Map<BlockPos, Material> crops,
            boolean isMain,
            @Nullable BlockPos area) {

        /** A main station as it was built. */
        static Building of(StationMarker.Entry station, StationLayout layout) {
            return new Building(station.site(), station.floor(), layout.solid(), layout.crops());
        }

        /** Just a part of the world, both corners included; {@code from} has the smaller coordinates. */
        public static Building area(BlockPos from, BlockPos to) {
            return new Building(
                    new StationSite(from.x(), from.z(), false),
                    from.y(),
                    Map.of(),
                    Map.of(),
                    false,
                    new BlockPos(to.x() - from.x(), to.y() - from.y(), to.z() - from.z()));
        }

        public Building(
                StationSite site,
                int floor,
                Map<BlockPos, Material> blocks,
                Map<BlockPos, Material> crops,
                boolean isMain) {
            this(site, floor, blocks, crops, isMain, null);
        }

        Building(StationSite site, int floor, Map<BlockPos, Material> blocks, Map<BlockPos, Material> crops) {
            this(site, floor, blocks, crops, true);
        }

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
            Material built = this.blocks.get(new BlockPos(x - this.site.x(), y - this.floor, z - this.site.z()));
            // Older side bases have the same kinds of chests at other places
            return built == type || STORAGE.contains(type) && built != null && STORAGE.contains(built);
        }

        /** Where a chest of any kind belongs, in the world. */
        List<BlockPos> chests() {
            BlockPos middle = new BlockPos(this.site.x(), this.floor, this.site.z());
            return this.blocks.entrySet().stream()
                    .filter(block -> STORAGE.contains(block.getValue()))
                    .map(block -> block.getKey().plus(middle))
                    .toList();
        }
    }

    /** What opens a storage. */
    private static final Set<Material> STORAGE = Set.of(Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST);

    /**
     * What belongs together: everything of the main station of a world, or one side base.
     *
     * @param site of the side base; null for the main station
     */
    public record Station(UUID world, @Nullable StationSite site) {}

    private static final Set<Material> CROPS =
            Set.of(Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BuildMode buildMode;

    private final List<Function<World, Stream<Building>>> sources = new CopyOnWriteArrayList<>();

    private final Map<UUID, List<ProtectedZone>> zones = new ConcurrentHashMap<>();

    public StationZone(TaskScheduler scheduler, Messages messages, BuildMode buildMode) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.buildMode = buildMode;
    }

    /** @param source asked on the global region */
    public void add(Function<World, Stream<Building>> source) {
        this.sources.add(source);
    }

    /** Looks for finished buildings. On the global region. */
    public void refresh(World world) {
        List<ProtectedZone> before = this.zones.getOrDefault(world.getUID(), List.of());
        List<ProtectedZone> found = this.sources.stream()
                .flatMap(source -> source.apply(world))
                .map(building -> known(before, building).orElseGet(() -> new ProtectedZone(building, shape(building))))
                .toList();
        this.zones.put(world.getUID(), found);
        // Fields harvested before they planted themselves again
        found.stream().filter(zone -> !before.contains(zone)).forEach(zone -> plantMissing(world, zone.building()));
    }

    /** Its shape is a lot of work and stays the same. */
    private static Optional<ProtectedZone> known(List<ProtectedZone> zones, Building building) {
        return zones.stream().filter(zone -> zone.building().equals(building)).findFirst();
    }

    /** Side bases of the same kind share theirs. */
    private ZoneShape shape(Building building) {
        if (building.area() != null) return new ZoneShape(building.area());
        return this.zones.values().stream()
                .flatMap(List::stream)
                .filter(zone -> zone.building().blocks() == building.blocks())
                .findFirst()
                .map(ProtectedZone::shape)
                .orElseGet(() -> new ZoneShape(building.blocks().keySet()));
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
    public static Map<BlockPos, Material> crops(Map<BlockPos, String> blueprint) {
        Map<BlockPos, Material> crops = new HashMap<>();
        blueprint.forEach((pos, block) -> {
            Material type = Material.matchMaterial(block.replaceFirst("\\[.*", ""));
            if (CROPS.contains(type)) crops.put(pos, type);
        });
        return Map.copyOf(crops);
    }

    /** What belongs to a building: no air and no plants. */
    public static Map<BlockPos, Material> solid(Map<BlockPos, String> blueprint) {
        Map<BlockPos, Material> solid = new HashMap<>();
        blueprint.forEach((pos, block) -> {
            int properties = block.indexOf('[');
            String name = properties < 0 ? block : block.substring(0, properties);
            if (!StationBlueprint.isPlantOrAir(name)) solid.put(pos, Material.matchMaterial(name));
        });
        return Map.copyOf(solid);
    }

    // region Asking
    /** Whether nobody may change this block. From any thread. */
    public boolean isProtected(Block block) {
        return BorderWall.contains(zonesOf(block.getWorld()), block.getX(), block.getY(), block.getZ());
    }

    /** Whether the building was made with this block here: it is not one that a player has put there. From any thread. */
    public boolean isBuiltOf(Block block) {
        return zonesOf(block.getWorld()).stream()
                .anyMatch(zone -> zone.building().has(block.getX(), block.getY(), block.getZ(), block.getType()));
    }

    /**
     * Where the buildings of a world were made with a chest of any kind, see {@link #isBuiltOf}. What is there now is not
     * asked. From any thread.
     */
    public List<Block> chestPlaces(World world) {
        return zonesOf(world).stream()
                .flatMap(zone -> zone.chests().stream())
                .map(pos -> world.getBlockAt(pos.x(), pos.y(), pos.z()))
                .toList();
    }

    /** Whose zone the block is in. From any thread. */
    public Optional<Station> stationAt(Block block) {
        return zonesOf(block.getWorld()).stream()
                .filter(zone -> zone.contains(block.getX(), block.getY(), block.getZ()))
                .map(ProtectedZone::building)
                .findFirst()
                .map(building -> new Station(block.getWorld().getUID(), building.isMain() ? null : building.site()));
    }

    /** What a station was built of, all its buildings together. Its zone keeps it that way. From any thread. */
    public Set<Material> materials(Station station) {
        World world = Bukkit.getWorld(station.world());
        if (world == null) return Set.of();
        Set<Material> materials = EnumSet.noneOf(Material.class);
        for (ProtectedZone zone : zonesOf(world)) {
            boolean isPart = station.site() == null
                    ? zone.building().isMain()
                    : station.site().equals(zone.building().site());
            if (isPart) materials.addAll(zone.materials());
        }
        return materials;
    }

    /** Whether a zone can be this close to a place, seen from above. From any thread. */
    public boolean isNear(Location place, int range) {
        return zonesOf(place.getWorld()).stream().anyMatch(zone -> zone.isNear(place.getX(), place.getZ(), range));
    }

    /** Whether something of the main station is finished in this world. From any thread. */
    public boolean hasMainStation(World world) {
        return zonesOf(world).stream().anyMatch(zone -> zone.building().isMain());
    }

    /** Whether a main station stands this close to a place, seen from its middle. From any thread. */
    public boolean isNearMainStation(World world, int x, int z, int distance) {
        return zonesOf(world).stream()
                .map(ProtectedZone::building)
                .filter(Building::isMain)
                .anyMatch(building ->
                        Math.hypot(building.site().x() - x, building.site().z() - z) < distance);
    }

    /** Whether an area an admin has chosen is this close to a place, seen from above. From any thread. */
    public boolean isNearArea(World world, int x, int z, int distance) {
        return zonesOf(world).stream()
                .filter(zone -> zone.building().area() != null)
                .anyMatch(zone -> zone.isNear(x, z, distance));
    }

    /**
     * Whether a part of the world is free of zones. From any thread.
     *
     * @param besides the one that may be there
     */
    public boolean isFree(World world, Building area, @Nullable Building besides) {
        return zonesOf(world).stream()
                .filter(zone -> !zone.building().equals(besides))
                .noneMatch(zone -> zone.overlaps(area));
    }

    private boolean isCrop(Block block) {
        return CROPS.contains(block.getType()) && isField(block);
    }

    private boolean isField(Block block) {
        return zonesOf(block.getWorld()).stream()
                .anyMatch(zone -> zone.building().isField(block.getX(), block.getY(), block.getZ()));
    }

    /** From any thread. */
    List<ProtectedZone> zonesOf(World world) {
        return this.zones.getOrDefault(world.getUID(), List.of());
    }

    /** Cancels what changes this block, unless a builder does it. */
    void protect(Cancellable event, Block block, @Nullable Entity cause) {
        if (isProtected(block)) refuse(event, cause);
    }

    /** The same without a word, for what players do by the way. */
    void protectQuietly(Cancellable event, Block block, Player player) {
        if (isProtected(block) && !this.buildMode.isOn(player)) event.setCancelled(true);
    }

    void refuse(Cancellable event, @Nullable Entity cause) {
        if (this.buildMode.isOn(cause)) return;
        event.setCancelled(true);
        if (cause instanceof Player player) tell(player);
    }

    /** For what is no block, in a protected place. Whoever does not build hears why not. */
    public boolean mayBuild(Player player) {
        if (this.buildMode.isOn(player)) return true;
        tell(player);
        return false;
    }

    private void tell(Player player) {
        boolean admin = player.hasPermission(BuildMode.PERMISSION);
        player.sendActionBar(this.messages.text(admin ? "build.protected-admin" : "build.protected"));
    }
    // endregion

    // region Changes
    /** Before the listeners for ores and lasers. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        if (isCrop(block) && !this.buildMode.isOn(player)) {
            event.setCancelled(true);
            harvest(block, player);
            return;
        }
        protect(event, block, player);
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

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        // Seeds, where a field is empty
        if (!isCrop(event.getBlock())) protect(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        protect(event, event.getBlock(), event.getPlayer());
    }

    /** Water and lava from outside. */
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (isProtected(event.getToBlock()) && !isProtected(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!(event.getBlock().getBlockData() instanceof Directional dispenser)) return;
        boolean bucket = event.getItem().getType().name().endsWith("_BUCKET");
        if (bucket && isProtected(event.getBlock().getRelative(dispenser.getFacing()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        protect(event, event.getBlock(), event.getPlayer());
    }

    /** Mobs that take blocks, trampled fields, and tools that change a block, like axes on wood. A composter may be used. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (event.getEntity() instanceof Player && event.getBlock().getType() == Material.COMPOSTER) return;
        protect(event, event.getBlock(), event.getEntity());
    }

    /** Bone meal makes the fields ripe, but nothing else may grow. */
    @EventHandler(ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent event) {
        boolean changes = event.getBlocks().stream()
                .map(BlockState::getBlock)
                .anyMatch(block -> isProtected(block) && !isField(block));
        if (changes) refuse(event, event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onCauldron(CauldronLevelChangeEvent event) {
        if (event.getEntity() instanceof Player) return;
        protect(event, event.getBlock(), event.getEntity());
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        protect(event, event.getBlock(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        protect(event, event.getBlock(), null);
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
        if (movesProtected(event.getBlocks(), event.getDirection())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (movesProtected(event.getBlocks(), event.getDirection())) event.setCancelled(true);
    }

    /** Out of the zone or into it. */
    private boolean movesProtected(List<Block> blocks, BlockFace direction) {
        return blocks.stream().anyMatch(block -> isProtected(block) || isProtected(block.getRelative(direction)));
    }
    // endregion
}
