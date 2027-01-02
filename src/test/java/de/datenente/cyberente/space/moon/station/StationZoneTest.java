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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StationZoneTest {

    static final StationSite SITE = new StationSite(100, -50, true);
    static final int FLOOR = 64;

    final World world = mock(World.class);
    final BuildMode buildMode = mock(BuildMode.class);
    final TaskScheduler scheduler = mock(TaskScheduler.class);
    final StationZone zone = new StationZone(this.scheduler, mock(Messages.class), this.buildMode);

    @BeforeEach
    void station() {
        when(this.world.getUID()).thenReturn(UUID.randomUUID());
        Map<BlockPos, Material> blocks = StationZone.solid(StationBlueprint.create());
        Map<BlockPos, Material> crops = StationZone.crops(StationBlueprint.create());
        when(this.world.getChunkAtAsync(any(Location.class))).thenReturn(new CompletableFuture<>());
        this.zone.add(any -> Stream.of(new StationZone.Building(SITE, FLOOR, blocks, crops)));
        this.zone.refresh(this.world);
    }

    Block block(BlockPos place, Material type) {
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(this.world);
        when(block.getX()).thenReturn(SITE.x() + place.x());
        when(block.getY()).thenReturn(FLOOR + place.y());
        when(block.getZ()).thenReturn(SITE.z() + place.z());
        when(block.getType()).thenReturn(type);
        return block;
    }

    boolean isKept(Block block) {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        when(event.getBlock()).thenReturn(block);
        Player player = mock(Player.class);
        when(event.getPlayer()).thenReturn(player);
        this.zone.onBreak(event);
        try {
            verify(event, never()).setCancelled(true);
            return false;
        } catch (AssertionError cancelled) {
            return true;
        }
    }

    @Test
    void nothingInTheStationCanBeBroken() {
        BlockPos lamp = new BlockPos(0, 0, 0);
        assertTrue(isKept(block(lamp, Material.SEA_LANTERN)));
        assertTrue(isKept(block(lamp, Material.STONE)), "something else took its place");
        assertTrue(isKept(block(StationBlueprint.SPAWN, Material.OAK_PLANKS)), "put in by players");
        assertTrue(isKept(block(LaserTower.LASER, Material.BLAST_FURNACE)));
        assertFalse(isKept(block(new BlockPos(0, 1, 150), Material.SEA_LANTERN)), "outside");
    }

    /** An admin has chosen it by two corners: exactly that is protected, without a margin. */
    @Test
    void anAreaIsProtectedUpToItsCorners() {
        BlockPos from = new BlockPos(SITE.x() + 500, 60, SITE.z());
        StationZone.Building area = StationZone.Building.area(from, from.plus(new BlockPos(9, 20, 9)));
        assertTrue(this.zone.isFree(this.world, area, null));
        this.zone.add(any -> Stream.of(area));
        this.zone.refresh(this.world);

        assertTrue(this.zone.isProtected(inWorld(from)));
        assertTrue(this.zone.isProtected(inWorld(from.plus(new BlockPos(9, 20, 9)))));
        assertFalse(this.zone.isProtected(inWorld(from.plus(new BlockPos(10, 0, 0)))));
        assertFalse(this.zone.isProtected(inWorld(from.plus(new BlockPos(0, 21, 0)))));
        assertFalse(this.zone.isProtected(inWorld(from.plus(new BlockPos(0, -1, 0)))));
        assertFalse(this.zone.isBuiltOf(inWorld(from)));

        StationZone.Building beside =
                StationZone.Building.area(from.plus(new BlockPos(10, 0, 0)), from.plus(new BlockPos(20, 20, 9)));
        assertTrue(this.zone.isFree(this.world, beside, null));
        StationZone.Building over =
                StationZone.Building.area(from.plus(new BlockPos(9, 20, 9)), from.plus(new BlockPos(20, 30, 20)));
        assertFalse(this.zone.isFree(this.world, over, null));
        assertTrue(this.zone.isFree(this.world, over, area), "it is the one that is moved");
        StationZone.Building inStation = StationZone.Building.area(
                new BlockPos(SITE.x() - 5, FLOOR, SITE.z() - 5), new BlockPos(SITE.x() + 5, FLOOR + 3, SITE.z() + 5));
        assertFalse(this.zone.isFree(this.world, inStation, null));
    }

    private Block inWorld(BlockPos place) {
        return block(new BlockPos(place.x() - SITE.x(), place.y() - FLOOR, place.z() - SITE.z()), Material.STONE);
    }

    @Test
    void itKnowsWhereItsChestsAre() {
        when(this.world.getBlockAt(anyInt(), anyInt(), anyInt()))
                .thenAnswer(call -> block(
                        new BlockPos(
                                call.<Integer>getArgument(0) - SITE.x(),
                                call.<Integer>getArgument(1) - FLOOR,
                                call.<Integer>getArgument(2) - SITE.z()),
                        Material.TRAPPED_CHEST));
        BlockPos chest = StorageRoom.MOON.stationChest();
        List<Block> places = this.zone.chestPlaces(this.world);
        assertTrue(places.stream().allMatch(this.zone::isBuiltOf));
        assertEquals(
                1,
                places.stream()
                        .filter(place -> place.getX() == SITE.x() + chest.x()
                                && place.getY() == FLOOR + chest.y()
                                && place.getZ() == SITE.z() + chest.z())
                        .count());
    }

    @Test
    void whatIsAroundTheMainStationBelongsToIt() {
        StationZone.Station main = new StationZone.Station(this.world.getUID(), null);
        assertEquals(Optional.of(main), this.zone.stationAt(block(new BlockPos(0, 0, 0), Material.STONE)));
        assertEquals(Optional.empty(), this.zone.stationAt(block(new BlockPos(0, 1, 150), Material.STONE)));
        assertTrue(this.zone.isNear(new Location(this.world, SITE.x(), 0, SITE.z()), 0));
        assertFalse(this.zone.isNear(new Location(this.world, SITE.x() + 500, 0, SITE.z()), 40));
    }

    @Test
    void aSideBaseIsAStationOfItsOwn() {
        StationSite side = new StationSite(1000, 1000, false);
        Map<BlockPos, Material> blocks = Map.of(new BlockPos(0, 0, 0), Material.STONE);
        this.zone.add(any -> Stream.of(new StationZone.Building(side, FLOOR, blocks, Map.of(), false)));
        this.zone.refresh(this.world);
        Block block = block(new BlockPos(1000 - SITE.x(), 0, 1000 - SITE.z()), Material.STONE);
        assertEquals(Optional.of(new StationZone.Station(this.world.getUID(), side)), this.zone.stationAt(block));
    }

    /** The first free place next to the station, seen from its middle. */
    static BlockPos beside(int distance) {
        int edge = StationZone.solid(StationBlueprint.create()).keySet().stream()
                .filter(block -> block.z() == 0)
                .mapToInt(BlockPos::x)
                .max()
                .orElseThrow();
        return new BlockPos(edge + distance, 0, 0);
    }

    @Test
    void nobodyDigsAroundTheStation() {
        assertTrue(isKept(block(beside(1), Material.END_STONE)));
        assertTrue(isKept(block(beside(ZoneShape.MARGIN), Material.END_STONE)));
        assertFalse(isKept(block(beside(ZoneShape.MARGIN + 15), Material.END_STONE)), "far away");
        assertTrue(isKept(block(beside(3), Material.OAK_PLANKS)), "built by players");
    }

    private boolean canPlace(Block block) {
        BlockPlaceEvent event = mock(BlockPlaceEvent.class);
        when(event.getBlock()).thenReturn(block);
        when(event.getPlayer()).thenReturn(mock(Player.class));
        this.zone.onPlace(event);
        return Mockito.mockingDetails(event).getInvocations().stream()
                .noneMatch(call -> call.getMethod().getName().equals("setCancelled"));
    }

    @Test
    void nobodyBuildsThere() {
        assertFalse(canPlace(block(StationBlueprint.SPAWN, Material.OAK_PLANKS)));
        assertFalse(canPlace(block(StationBlueprint.SPAWN, Material.WHEAT)), "no field");
        assertFalse(canPlace(block(beside(ZoneShape.MARGIN), Material.OAK_PLANKS)));
        assertTrue(canPlace(block(beside(ZoneShape.MARGIN + 15), Material.OAK_PLANKS)));
        assertTrue(canPlace(block(field(), Material.CARROTS)), "seeds on an empty field");
    }

    @Test
    void pistonsMoveNothingIn() {
        BlockPistonExtendEvent event = mock(BlockPistonExtendEvent.class);
        Block outside = block(beside(ZoneShape.MARGIN + 15), Material.STONE);
        Block edge = block(beside(ZoneShape.MARGIN), Material.AIR);
        when(outside.getRelative(BlockFace.WEST)).thenReturn(edge);
        when(event.getBlocks()).thenReturn(List.of(outside));
        when(event.getDirection()).thenReturn(BlockFace.WEST);
        this.zone.onPistonExtend(event);
        verify(event).setCancelled(true);
    }

    /** One of the fields in the greenhouse. */
    static BlockPos field() {
        return StationZone.crops(StationBlueprint.create()).keySet().iterator().next();
    }

    Block crop(int age) {
        Block block = block(field(), Material.WHEAT);
        Ageable crop = mock(Ageable.class);
        when(crop.getAge()).thenReturn(age);
        when(crop.getMaximumAge()).thenReturn(7);
        when(block.getBlockData()).thenReturn(crop);
        Location place = new Location(this.world, block.getX(), block.getY(), block.getZ());
        when(block.getLocation()).thenReturn(place);
        return block;
    }

    BlockBreakEvent breaking(Block block) {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        Player player = mock(Player.class);
        when(player.getInventory()).thenReturn(mock(PlayerInventory.class));
        when(event.getBlock()).thenReturn(block);
        when(event.getPlayer()).thenReturn(player);
        return event;
    }

    @Test
    void ripeFieldsPlantThemselvesAgain() {
        Block field = crop(7);
        ItemStack wheat = mock(ItemStack.class);
        when(field.getDrops(any(), any())).thenReturn(List.of(wheat));
        this.zone.onBreak(breaking(field));
        Ageable crop = (Ageable) field.getBlockData();
        verify(crop).setAge(0);
        verify(field).setBlockData(crop);
        verify(this.world).dropItemNaturally(any(), eq(wheat));
    }

    @Test
    void unripeFieldsStay() {
        Block field = crop(3);
        BlockBreakEvent event = breaking(field);
        this.zone.onBreak(event);
        verify(event).setCancelled(true);
        verify(field, never()).setBlockData(any());
        verify(this.world, never()).dropItemNaturally(any(), any());
    }

    boolean takesWater(Block block) {
        PlayerBucketEmptyEvent event = mock(PlayerBucketEmptyEvent.class);
        when(event.getBlock()).thenReturn(block);
        when(event.getPlayer()).thenReturn(mock(Player.class));
        this.zone.onBucketEmpty(event);
        return Mockito.mockingDetails(event).getInvocations().stream()
                .noneMatch(call -> call.getMethod().getName().equals("setCancelled"));
    }

    @Test
    void waterAndLavaNeverGoIn() {
        assertFalse(takesWater(block(StationBlueprint.SPAWN, Material.AIR)));
        assertFalse(takesWater(block(beside(3), Material.AIR)));
        assertTrue(takesWater(block(beside(ZoneShape.MARGIN + 15), Material.AIR)));
        when(this.buildMode.isOn(any())).thenReturn(true);
        assertTrue(takesWater(block(StationBlueprint.SPAWN, Material.AIR)));
    }

    private boolean canChange(Entity cause, Material type) {
        EntityChangeBlockEvent event = mock(EntityChangeBlockEvent.class);
        Block block = block(StationBlueprint.SPAWN, type);
        when(event.getBlock()).thenReturn(block);
        when(event.getEntity()).thenReturn(cause);
        this.zone.onChange(event);
        return Mockito.mockingDetails(event).getInvocations().stream()
                .noneMatch(call -> call.getMethod().getName().equals("setCancelled"));
    }

    @Test
    void playersUseTheComposterButChangeNothingElse() {
        assertTrue(canChange(mock(Player.class), Material.COMPOSTER));
        assertFalse(canChange(mock(Player.class), Material.OAK_LOG), "axe on wood");
        assertFalse(canChange(mock(Zombie.class), Material.COMPOSTER));
    }

    @Test
    void playersUseTheCauldron() {
        CauldronLevelChangeEvent event = mock(CauldronLevelChangeEvent.class);
        Block block = block(StationBlueprint.SPAWN, Material.WATER_CAULDRON);
        when(event.getBlock()).thenReturn(block);
        when(event.getEntity()).thenReturn(mock(Player.class));
        this.zone.onCauldron(event);
        verify(event, never()).setCancelled(true);
        when(event.getEntity()).thenReturn(mock(Zombie.class));
        this.zone.onCauldron(event);
        verify(event).setCancelled(true);
    }

    @Test
    void waterDoesNotFlowInFromOutside() {
        BlockFromToEvent in = mock(BlockFromToEvent.class);
        Block outside = block(beside(ZoneShape.MARGIN + 15), Material.WATER);
        Block edge = block(beside(ZoneShape.MARGIN), Material.AIR);
        when(in.getBlock()).thenReturn(outside);
        when(in.getToBlock()).thenReturn(edge);
        this.zone.onFlow(in);
        verify(in).setCancelled(true);
    }

    @Test
    void buildersChangeIt() {
        when(this.buildMode.isOn(any())).thenReturn(true);
        assertFalse(isKept(block(new BlockPos(0, 0, 0), Material.SEA_LANTERN)));
    }

    @Test
    void explosionsSpareIt() {
        Block outside = block(beside(ZoneShape.MARGIN + 15), Material.STONE);
        List<Block> blown = new ArrayList<>(List.of(block(new BlockPos(0, 0, 0), Material.SEA_LANTERN), outside));
        EntityExplodeEvent event = mock(EntityExplodeEvent.class);
        when(event.blockList()).thenReturn(blown);
        this.zone.onEntityExplode(event);
        assertEquals(List.of(outside), blown);
    }

    /** Flags and the like ask this. */
    @Test
    void onlyBuildersChangeWhatIsNoBlock() {
        Player player = mock(Player.class);
        assertFalse(this.zone.mayBuild(player));
        verify(player).sendActionBar(Mockito.<net.kyori.adventure.text.Component>any());
        when(this.buildMode.isOn(player)).thenReturn(true);
        assertTrue(this.zone.mayBuild(player));
    }
}
