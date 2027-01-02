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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.modes.PlayModes;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.type.Bed;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Where players wake up who died, with the lobby as home. */
final class RespawnChecks {

    /** In front of a capsule. */
    private static final Vector BAY = new Vector(4.5, 101, -20.5);

    private static final int CHAMBER_Y = 102;
    private static final int CHAMBER_Z = -23;

    private RespawnChecks() {}

    /** From every loaded world, without a bed and with one in the world where he dies. */
    static void everywhere(SpaceServerTest server, World lobby) throws Exception {
        PlayModes modes = JavaPlugin.getPlugin(CyberEnteCore.class).getPlayModes();
        // Nobody leaves a minigame by dying
        List<World> worlds = server.onServer(() -> Bukkit.getWorlds().stream()
                .filter(world -> modes.of(world).isMain())
                .toList());
        for (World world : worlds) {
            for (boolean hasBed : new boolean[] {false, true}) dies(server, lobby, world, hasBed);
        }
    }

    private static void dies(SpaceServerTest server, World lobby, World world, boolean hasBed) throws Exception {
        List<BlockState> before = new ArrayList<>();
        try (TestPlayer player = TestPlayer.joined(server, "Pechmarie")) {
            player.teleport(world);
            if (hasBed) {
                player.act(() -> {
                    Location bed = bed(player.player().getLocation(), before);
                    player.player().setRespawnLocation(bed, false);
                    return true;
                });
            }
            player.act(() -> {
                // His items stay in a head where he dies
                Block feet = player.player().getLocation().getBlock();
                for (int up = 0; up <= 2; up++)
                    before.add(feet.getRelative(0, up, 0).getState());
                return true;
            });
            player.die();
            // Usually nobody is in the lobby, and the game has forgotten it
            if (!world.equals(lobby) && !SpaceServerTest.FOLIA)
                eventually(() -> server.onServer(() -> isUnloaded(lobby)), "the lobby stays loaded");
            player.respawn();
            eventually(
                    () -> isInBay(player.player().getLocation(), lobby),
                    "died in " + world.getName() + (hasBed ? " with a bed" : "") + ": woke up somewhere else");
        } finally {
            // Or no station is built here later: somebody lives there. And nobody arrives in a head
            for (BlockState block : before.reversed()) {
                server.at(block.getLocation(), () -> block.update(true, false));
            }
        }
    }

    /** He stands in the chamber behind glass that only he has got, and is pushed out. */
    static void machine(SpaceServerTest server, World lobby) throws Exception {
        try (TestPlayer player = TestPlayer.joined(server, "Phoenix")) {
            player.teleport(lobby);
            player.die();
            player.act(() -> {
                player.forgetPackets();
                return true;
            });
            player.respawn();
            eventually(() -> player.act(() -> player.player().hasPotionEffect(PotionEffectType.BLINDNESS)), "he sees");
            player.act(() -> {
                Location place = player.player().getLocation();
                isTrue(place.getBlockY() == CHAMBER_Y && place.getBlockZ() == CHAMBER_Z, "he stands at " + place);
                return true;
            });
            eventually(
                    () -> player.act(() -> player.packets().anyMatch(RespawnChecks::isGlass)), "the machine is open");
            eventually(() -> player.act(() -> player.got("ClientboundSetEntityMotionPacket")), "he stays in it");
            player.act(() -> {
                Block front = player.player().getLocation().getBlock().getRelative(BlockFace.SOUTH);
                isTrue(front.getType().isAir(), "the glass is real");
                return true;
            });
        }
    }

    private static boolean isGlass(Object packet) {
        if (!packet.getClass().getSimpleName().equals("ClientboundBlockUpdatePacket")) return false;
        try {
            return TestPlayer.call(packet, "getBlockState").toString().contains("light_blue_stained_glass");
        } catch (ReflectiveOperationException broken) {
            throw new AssertionError(broken);
        }
    }

    /**
     * A real one beside him, or the game forgets it.
     *
     * @param before gets what was there
     */
    private static Location bed(Location near, List<BlockState> before) {
        Block foot = near.getBlock().getRelative(3, 3, 0);
        Block head = foot.getRelative(BlockFace.EAST);
        for (Block block : List.of(foot, head)) {
            for (int up = -1; up <= 1; up++)
                before.add(block.getRelative(0, up, 0).getState());
            block.getRelative(BlockFace.DOWN).setType(Material.STONE, false);
            Bed bed = (Bed) Material.WHITE_BED.createBlockData();
            bed.setFacing(BlockFace.EAST);
            bed.setPart(block.equals(head) ? Bed.Part.HEAD : Bed.Part.FOOT);
            block.setBlockData(bed, false);
            block.getRelative(BlockFace.UP).setType(Material.AIR, false);
        }
        return head.getLocation();
    }

    /** The chunk of the bay; as main world the lobby keeps others. */
    private static boolean isUnloaded(World lobby) {
        int x = (int) BAY.getX() >> 4;
        int z = (int) BAY.getZ() >> 4;
        return !lobby.isChunkLoaded(x, z) || lobby.unloadChunk(x, z);
    }

    /** See {@code LobbyBay}: north of the hall. */
    private static boolean isInBay(Location place, World lobby) {
        return place.getWorld().equals(lobby) && place.getZ() < -12 && place.getX() > 2;
    }
}
