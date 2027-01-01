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

import static de.datenente.cyberente.servertest.RecipeChecks.HEIGHT;
import static de.datenente.cyberente.servertest.RecipeChecks.stack;
import static de.datenente.cyberente.servertest.RecipeChecks.world;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.servertest.CraftingHand.Click;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** A world with random recipes besides its crafting grids: special recipes, crafters and the ways out. */
final class RecipeWorldChecks {

    private final SpaceServerTest server;
    private final RecipeChecks recipes;

    RecipeWorldChecks(SpaceServerTest server, RecipeChecks recipes) {
        this.server = server;
        this.recipes = recipes;
    }

    void special(TestPlayer client, CraftingHand hand) throws Exception {
        client.act(() -> {
            this.recipes.shuffle(hand, true);
            ItemStack box = stack(Material.SHULKER_BOX, 1);
            ItemStack content = stack(Material.DIAMOND, 7);
            box.setData(DataComponentTypes.CONTAINER, ItemContainerContents.containerContents(List.of(content)));
            hand.open(true);
            hand.lay(Map.of(1, box, 2, stack(Material.BLUE_DYE, 1)));
            hand.click(Click.shift(CraftingHand.RESULT));
            ItemStack dyed = hand.player().getInventory().getItem(8);
            isTrue(dyed != null && dyed.getType() == Material.BLUE_SHULKER_BOX, hand.belongings(Map.of()));
            isTrue(dyed.getData(DataComponentTypes.CONTAINER).contents().contains(content), "empty: " + dyed);
            hand.clear();
            ItemStack worn = stack(Material.IRON_PICKAXE, 1);
            worn.setData(DataComponentTypes.DAMAGE, 200);
            hand.open(false);
            hand.lay(Map.of(1, worn, 2, worn));
            hand.click(Click.shift(CraftingHand.RESULT));
            ItemStack repaired = hand.player().getInventory().getItem(8);
            isTrue(repaired != null && repaired.getType() == Material.IRON_PICKAXE, hand.belongings(Map.of()));
            isTrue(repaired.getData(DataComponentTypes.DAMAGE) < 200, "not repaired: " + repaired);
            isTrue(hand.discoveries().isEmpty(), "knows " + hand.discoveries());
            return true;
        });
    }

    void crafter(TestPlayer client, CraftingHand hand) throws Exception {
        crafts(client, hand, Material.OAK_PLANKS);
        client.act(() -> {
            hand.clear();
            this.recipes.shuffle(hand, true);
            return true;
        });
        crafts(client, hand, this.recipes.swapped(Material.OAK_PLANKS));
    }

    private void crafts(TestPlayer client, CraftingHand hand, Material item) throws Exception {
        Location place = new Location(world(), 40.5, HEIGHT + 1, 10.5);
        Block power = place.getBlock().getRelative(0, 0, 1);
        this.server.at(place, () -> {
            place.getBlock().setType(Material.CRAFTER);
            inside(place).setItem(4, stack(Material.OAK_LOG, 3));
            return true;
        });
        this.server.at(place, () -> {
            power.setType(Material.REDSTONE_BLOCK);
            return true;
        });
        try {
            // On Folia he has picked them up before anybody can look at the floor
            eventually(() -> client.act(() -> hand.count(item) > 0), "the crafter makes no " + item);
            client.act(() -> {
                isTrue(hand.count(item) == 4, "made " + hand.count(item));
                boolean isNormal = item == Material.OAK_PLANKS;
                isTrue(isNormal || hand.count(Material.OAK_PLANKS) == 0, "also planks");
                int left = inside(place).getItem(4).getAmount();
                isTrue(left == 2, left + " logs are left");
                return true;
            });
        } finally {
            this.server.at(place, () -> {
                inside(place).clear();
                power.setType(Material.AIR);
                place.getBlock().setType(Material.AIR);
                return true;
            });
        }
    }

    private static Inventory inside(Location crafter) {
        return ((Crafter) crafter.getBlock().getState(false)).getInventory();
    }

    void enderChest(TestPlayer client, CraftingHand hand) throws Exception {
        Block chest = new Location(world(), 40.5, HEIGHT + 1, 6.5).getBlock();
        this.server.at(chest.getLocation(), () -> {
            chest.setType(Material.ENDER_CHEST);
            return true;
        });
        client.act(() -> {
            Player player = client.player();
            client.rightClick(chest);
            isTrue(player.getOpenInventory().getType() == InventoryType.ENDER_CHEST, "never opens");
            player.closeInventory();
            this.recipes.shuffle(hand, true);
            client.rightClick(chest);
            isTrue(player.getOpenInventory().getType() != InventoryType.ENDER_CHEST, "it opens");
            chest.setType(Material.AIR);
            return true;
        });
    }

    /** He, an animal and an item stand in one; with normal recipes it takes them along. */
    void portals(TestPlayer client, CraftingHand hand) throws Exception {
        Block portal = new Location(world(), 38, HEIGHT + 1, 8).getBlock();
        Location inside = portal.getLocation().add(0.5, 0, 0.5);
        client.act(() -> {
            this.recipes.shuffle(hand, true);
            return true;
        });
        List<Entity> others = this.server.at(inside, () -> {
            portal.setType(Material.NETHER_PORTAL, false);
            Pig pig = world().spawn(inside, Pig.class, animal -> animal.setAware(false));
            Item item = world().dropItem(inside, stack(Material.DIAMOND, 1));
            item.setVelocity(new Vector());
            item.setCanPlayerPickup(false);
            return List.of(pig, item);
        });
        try {
            client.teleport(inside);
            client.act(() -> {
                client.player().setGameMode(GameMode.CREATIVE);
                return true;
            });
            for (int tick = 0; tick < 40; tick++) {
                client.act(() -> {
                    client.tick();
                    return true;
                });
            }
            client.act(() -> {
                isTrue(client.player().getWorld().equals(world()), "he is gone");
                for (Entity other : others) isTrue(isThere(other), other.getType() + " is gone");
                return true;
            });
            RecipeChecks.normal();
            for (Entity other : others) {
                eventually(() -> client.act(() -> !isThere(other)), other.getType() + " stays, so this checks nothing");
            }
        } finally {
            this.server.at(inside, () -> {
                portal.setType(Material.AIR, false);
                return true;
            });
        }
    }

    private static boolean isThere(Entity entity) {
        return entity.isValid() && entity.getWorld().equals(world());
    }
}
