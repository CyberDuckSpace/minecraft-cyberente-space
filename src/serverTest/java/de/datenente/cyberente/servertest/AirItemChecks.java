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

import de.datenente.cyberente.space.moon.air.AirBlock;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredListener;

/** An air generator is a crafter, but holds and makes no items. A plain crafter beside it shows that both would work. */
final class AirItemChecks {

    private static final int PLAIN = 2;
    private static final int MARKED = 9;

    /** The setups lie behind each other, see {@link #build}. */
    private static final int INTO = 2;

    private static final int OUT = 6;
    private static final int PULSE = 10;
    private static final int BREAK = 13;

    private final SpaceServerTest server;
    private final Location place;

    /** @param place the corner of a chunk, it is cleared */
    AirItemChecks(SpaceServerTest server, Location place) {
        this.server = server;
        this.place = place;
    }

    void run() {
        this.server.check("hoppers and crafters work beside an air generator", () -> {
            forceLoad(true);
            this.server.at(this.place, () -> {
                build();
                return true;
            });
        });
        this.server.check("nothing gets into an air generator", () -> {
            Material[] wanted = {Material.COBBLESTONE, Material.DIRT, Material.OAK_PLANKS};
            until(
                    () -> Stream.of(wanted).allMatch(type -> has(PLAIN, INTO, 1, type)),
                    "not into a plain crafter either");
            see(() -> isEmpty(crafter(MARKED, INTO)), "there is something in it");
            see(() -> has(MARKED, INTO, 2, Material.COBBLESTONE), "the hopper lost its item");
            see(
                    () -> holds(at(MARKED + 1, 1, INTO), Material.DIRT) || lies(MARKED, INTO, Material.DIRT),
                    "dirt is lost");
            see(
                    () -> holds(at(MARKED - 1, 1, INTO), Material.OAK_LOG) || lies(MARKED, INTO, Material.OAK_PLANKS),
                    "wood is lost");
        });
        this.server.check("nothing is taken out of an air generator", () -> {
            until(() -> has(PLAIN, OUT, 0, Material.OAK_LOG), "not out of a plain crafter either");
            see(() -> has(MARKED, OUT, 1, Material.OAK_LOG), "it is gone");
        });
        this.server.check("a pulse does not make an air generator craft", () -> {
            until(() -> isEmpty(crafter(PLAIN, PULSE)), "a plain crafter does not either");
            see(() -> has(MARKED, PULSE, 1, Material.OAK_LOG), "the wood is gone");
        });
        this.server.check("what is in an air generator drops with it", () -> {
            see(
                    () -> {
                        crafter(MARKED, BREAK).addItem(ItemStack.of(Material.DIAMOND, 5));
                        breakBlock(at(MARKED, 1, BREAK));
                        return isEmpty(crafter(MARKED, BREAK));
                    },
                    "it stays inside");
            see(() -> lies(MARKED, BREAK, Material.DIAMOND), "it is lost");
            see(() -> lies(MARKED, BREAK, AirBlock.GENERATOR), "no generator dropped");
        });
        this.server.check("the crafters are gone", () -> {
            this.server.at(this.place, () -> {
                clear();
                return true;
            });
            forceLoad(false);
        });
    }

    /** Hoppers work only in chunks that tick. */
    private void forceLoad(boolean forced) throws Exception {
        this.server.onServer(() -> {
            this.place.getWorld().setChunkForceLoaded(this.place.getBlockX() >> 4, this.place.getBlockZ() >> 4, forced);
            return true;
        });
    }

    // region Setup
    private void build() {
        clear();
        for (int x : new int[] {PLAIN, MARKED}) {
            for (int z : new int[] {INTO, OUT, PULSE, BREAK}) {
                at(x, 1, z).setType(AirBlock.GENERATOR);
                if (x == MARKED) AirBlock.markGenerator(at(x, 1, z));
            }
            // From above, from a dropper and from another crafter
            put(at(x, 2, INTO), "hopper[facing=down]", Material.COBBLESTONE);
            put(at(x + 1, 1, INTO), "dropper[facing=west]", Material.DIRT);
            put(at(x - 1, 1, INTO), "crafter[orientation=east_up]", Material.OAK_LOG);
            crafter(x, OUT).addItem(ItemStack.of(Material.OAK_LOG));
            put(at(x, 0, OUT), "hopper[facing=down]", null);
            crafter(x, PULSE).addItem(ItemStack.of(Material.OAK_LOG));
            at(x + 1, 0, INTO).setType(Material.REDSTONE_BLOCK);
            at(x - 1, 0, INTO).setType(Material.REDSTONE_BLOCK);
            at(x, 0, PULSE).setType(Material.REDSTONE_BLOCK);
        }
    }

    private void clear() {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = -1; y <= 4; y++) {
                    Block block = at(x, y, z);
                    if (block.getState(false) instanceof Container container)
                        container.getInventory().clear();
                    block.setType(y == -1 ? Material.STONE : Material.AIR, false);
                }
            }
        }
        nearby(at(8, 1, 8), 9).forEach(Item::remove);
    }

    private static void put(Block block, String data, Material item) {
        block.setBlockData(Bukkit.createBlockData("minecraft:" + data));
        if (item != null) inventory(block).addItem(ItemStack.of(item));
    }

    /** Only our listener: there is no player on this server, and this one can only be asked for its game mode. */
    private static void breakBlock(Block block) throws Exception {
        Player player = (Player) Proxy.newProxyInstance(
                AirItemChecks.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, arguments) -> method.getReturnType() == GameMode.class ? GameMode.SURVIVAL : null);
        BlockBreakEvent event = new BlockBreakEvent(block, player);
        for (RegisteredListener listener : BlockBreakEvent.getHandlerList().getRegisteredListeners()) {
            if (listener.getListener().getClass().getSimpleName().equals("AirListener")) listener.callEvent(event);
        }
        isTrue(!event.isDropItems(), "the plain block drops");
    }
    // endregion

    // region Looking, on the region
    private interface Look {
        boolean get() throws Exception;
    }

    private void until(Look look, String otherwise) throws Exception {
        eventually(() -> this.server.at(this.place, look::get), otherwise);
    }

    private void see(Look look, String otherwise) throws Exception {
        isTrue(this.server.at(this.place, look::get), otherwise);
    }

    private Block at(int x, int y, int z) {
        return this.place.getBlock().getRelative(x, y, z);
    }

    private Inventory crafter(int x, int z) {
        return inventory(at(x, 1, z));
    }

    private static Inventory inventory(Block block) {
        return ((Container) block.getState(false)).getInventory();
    }

    private boolean has(int x, int z, int y, Material type) {
        return holds(at(x, y, z), type);
    }

    private static boolean holds(Block block, Material type) {
        return inventory(block).contains(type);
    }

    private static boolean isEmpty(Inventory inventory) {
        return Arrays.stream(inventory.getContents()).filter(Objects::nonNull).allMatch(ItemStack::isEmpty);
    }

    private boolean lies(int x, int z, Material type) {
        return nearby(at(x, 1, z), 2).anyMatch(item -> item.getItemStack().getType() == type);
    }

    private static Stream<Item> nearby(Block block, double radius) {
        return block
                .getWorld()
                .getNearbyEntitiesByType(Item.class, block.getLocation().toCenterLocation(), radius)
                .stream();
    }
    // endregion
}
