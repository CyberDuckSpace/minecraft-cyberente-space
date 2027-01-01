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

import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BrewingStand;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/** Feather, membrane, boots and horn have a use in the game; as inventions they must not get lost there. */
final class InventionGuardChecks {

    private static final int RESULT = 2;

    private final SpaceServerTest server;

    InventionGuardChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static ItemStack give(Invention invention) {
        return BatteryChecks.give(invention.id());
    }

    void crafts(TestPlayer player, Location place) throws Exception {
        player.act(() -> {
            ItemStack[] arrow = new ItemStack[9];
            arrow[0] = ItemStack.of(Material.FLINT);
            arrow[3] = ItemStack.of(Material.STICK);
            arrow[6] = give(Invention.WIND_UP_DUCKLING);
            ItemStack made = this.server.getServer().craftItem(arrow, place.getWorld(), player.player());
            isTrue(made.isEmpty(), "crafted " + made);
            arrow[6] = ItemStack.of(Material.FEATHER);
            made = this.server.getServer().craftItem(arrow, place.getWorld(), player.player());
            isTrue(made.getType() == Material.ARROW, "no arrows: " + made);
            return true;
        });
    }

    // region Windows
    /** What comes out of two items; the game looks at them in the tick after. */
    private Optional<ItemStack> result(TestPlayer player, MenuType type, ItemStack first, ItemStack second)
            throws Exception {
        player.act(() -> {
            player.player().openInventory(type.create(player.player(), Component.text("test")));
            Inventory window = player.window();
            window.setItem(0, first);
            window.setItem(1, second);
            return true;
        });
        Thread.sleep(200);
        return player.act(() -> {
            Inventory window = player.window();
            Optional<ItemStack> result =
                    Optional.ofNullable(window.getItem(RESULT)).filter(item -> !item.isEmpty());
            window.clear();
            player.player().closeInventory();
            return result;
        });
    }

    private static ItemStack worn(ItemStack item) {
        ItemStack worn = item.clone();
        worn.setData(DataComponentTypes.DAMAGE, 40);
        return worn;
    }

    void forges(TestPlayer player, Location place) throws Exception {
        ItemStack boots = player.act(() -> worn(give(Invention.POND_BOOTS)));
        ItemStack leather = player.act(() -> worn(ItemStack.of(Material.LEATHER_BOOTS)));
        // The window works
        isTrue(result(player, MenuType.ANVIL, leather, leather.clone()).isPresent(), "nothing can be repaired");
        Optional<ItemStack> used = result(player, MenuType.ANVIL, leather, boots);
        isTrue(used.isEmpty(), "used up for " + used);
        ItemStack membrane = ItemStack.of(Material.PHANTOM_MEMBRANE);
        ItemStack elytra = worn(ItemStack.of(Material.ELYTRA));
        isTrue(result(player, MenuType.ANVIL, elytra, membrane).isPresent(), "a membrane repairs nothing");
        used = result(player, MenuType.ANVIL, elytra, player.act(() -> give(Invention.FEATHER_UMBRELLA)));
        isTrue(used.isEmpty(), "the umbrella repairs " + used);
        Optional<ItemStack> repaired = result(player, MenuType.ANVIL, boots, ItemStack.of(Material.LEATHER, 2));
        isTrue(
                repaired.flatMap(InventionItems::of).equals(Optional.of(Invention.POND_BOOTS))
                        && repaired.get().getData(DataComponentTypes.DAMAGE) < 40,
                "leather does not repair the boots: " + repaired);
    }

    void grinds(TestPlayer player, Location place) throws Exception {
        ItemStack boots = player.act(() -> worn(give(Invention.POND_BOOTS)));
        ItemStack leather = player.act(() -> worn(ItemStack.of(Material.LEATHER_BOOTS)));
        isTrue(result(player, MenuType.GRINDSTONE, leather, leather.clone()).isPresent(), "the window does nothing");
        for (ItemStack other : new ItemStack[] {leather, boots.clone()}) {
            Optional<ItemStack> used = result(player, MenuType.GRINDSTONE, boots, other);
            isTrue(used.isEmpty(), "ground to " + used);
        }
    }
    // endregion

    // region Blocks
    /** Two crafters side by side, one with a feather and one with the duckling. */
    void automates(TestPlayer player, Location place) throws Exception {
        Block free = place.getBlock().getRelative(4, 0, 0);
        Block guarded = place.getBlock().getRelative(9, 0, 0);
        try {
            player.act(() -> {
                fill(free, ItemStack.of(Material.FEATHER));
                fill(guarded, give(Invention.WIND_UP_DUCKLING));
                return true;
            });
            // Redstone when it is filled
            player.act(() -> {
                for (Block crafter : new Block[] {free, guarded}) {
                    crafter.getRelative(0, 0, 1).setType(Material.REDSTONE_BLOCK);
                }
                return true;
            });
            eventually(() -> player.act(() -> arrows(free) > 0), "a crafter makes no arrows");
            Thread.sleep(500);
            isTrue(player.act(() -> arrows(guarded)) == 0, "arrows out of a duckling");
            isTrue(
                    player.act(() -> InventionItems.of(crafter(guarded).getItem(6))
                            .equals(Optional.of(Invention.WIND_UP_DUCKLING))),
                    "the duckling is gone");
        } finally {
            player.act(() -> {
                for (Block crafter : new Block[] {free, guarded}) {
                    crafter(crafter).clear();
                    crafter.getRelative(0, 0, 1).setType(Material.AIR);
                    crafter.setType(Material.AIR);
                }
                place.getWorld().getNearbyEntitiesByType(Item.class, place, 16).stream()
                        .filter(item -> item.getItemStack().getType() == Material.ARROW)
                        .forEach(Item::remove);
                return true;
            });
        }
    }

    private static Inventory crafter(Block block) {
        return ((Crafter) block.getState(false)).getInventory();
    }

    private static void fill(Block block, ItemStack feather) {
        block.setType(Material.CRAFTER);
        Inventory grid = crafter(block);
        grid.setItem(0, ItemStack.of(Material.FLINT));
        grid.setItem(3, ItemStack.of(Material.STICK));
        grid.setItem(6, feather);
    }

    private static long arrows(Block crafter) {
        return crafter.getWorld().getNearbyEntitiesByType(Item.class, crafter.getLocation(), 2.4).stream()
                .filter(item -> item.getItemStack().getType() == Material.ARROW)
                .count();
    }

    /** Takes as long as in the game, 20 seconds. */
    void brews(TestPlayer player, Location place) throws Exception {
        Block free = place.getBlock().getRelative(4, 0, 0);
        Block guarded = place.getBlock().getRelative(6, 0, 0);
        try {
            player.act(() -> {
                stand(free, ItemStack.of(Material.PHANTOM_MEMBRANE));
                stand(guarded, give(Invention.FEATHER_UMBRELLA));
                return true;
            });
            eventually(() -> player.act(() -> potion(free) == PotionType.SLOW_FALLING), "a membrane brews nothing");
            Thread.sleep(500);
            isTrue(player.act(() -> potion(guarded)) == PotionType.AWKWARD, "a potion out of an umbrella");
            isTrue(
                    player.act(() -> InventionItems.of(stand(guarded).getItem(3))
                            .equals(Optional.of(Invention.FEATHER_UMBRELLA))),
                    "the umbrella is gone");
        } finally {
            player.act(() -> {
                for (Block block : new Block[] {free, guarded}) {
                    stand(block).clear();
                    block.setType(Material.AIR);
                }
                return true;
            });
        }
    }

    private static Inventory stand(Block block) {
        return ((BrewingStand) block.getState(false)).getInventory();
    }

    private static void stand(Block block, ItemStack ingredient) {
        block.setType(Material.BREWING_STAND);
        ItemStack bottle = ItemStack.of(Material.POTION);
        bottle.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(PotionType.AWKWARD));
        Inventory stand = stand(block);
        stand.setItem(0, bottle);
        stand.setItem(3, ingredient);
        stand.setItem(4, ItemStack.of(Material.BLAZE_POWDER));
    }

    private static PotionType potion(Block block) {
        ItemStack bottle = stand(block).getItem(0);
        return ((PotionMeta) bottle.getItemMeta()).getBasePotionType();
    }
    // endregion
}
