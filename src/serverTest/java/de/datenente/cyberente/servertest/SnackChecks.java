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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.snacks.SnackRecipes;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/** Breads and cola: from this plugin, or from a CyberEnte that still has them, but never from both. */
final class SnackChecks {

    private static final List<String> SNACKS =
            List.of("half_bread", "quarter_bread", "rett_bread", "drill_bread", "bire_bread", "cola_potion");

    private final SpaceServerTest server;

    SnackChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        boolean isOld = SnackRecipes.isInCyberEnte();
        this.server.check("every bread and the cola has one recipe, from " + (isOld ? "CyberEnte" : "Space"), () -> {
            List<String> keys = this.server.onServer(SnackChecks::recipes);
            isTrue(keys.size() == SNACKS.size() && keys.containsAll(SNACKS), "there are " + keys);
        });
        this.server.check("breads and cola are crafted only while they are on", () -> {
            try (TestPlayer player = TestPlayer.joined(this.server, "Baecker")) {
                switched(player, isOld);
            }
        });
    }

    private void switched(TestPlayer player, boolean isOld) throws Exception {
        // CyberEnte has them on from the start
        if (isOld) switchTo("disable", true);
        eventually(() -> !isCrafted(player), "crafted while off");
        isTrue(SpaceServerTest.extraItems().create("half_bread").isEmpty(), "given while off");
        switchTo("enable", isOld);
        eventually(() -> isCrafted(player), "not crafted");
        for (String snack : SNACKS) {
            isTrue(SpaceServerTest.extraItems().create(snack).isPresent(), snack + " cannot be given");
        }
        player.act(() -> chain(player));
        switchTo("disable", isOld);
        eventually(() -> !isCrafted(player), "still crafted");
        if (isOld) switchTo("enable", true);
    }

    private void switchTo(String action, boolean isOld) throws Exception {
        if (isOld) this.server.answer("cyberente features " + action + " recipes");
        else this.server.space(action + " " + Feature.SNACKS.word());
    }

    private static List<String> recipes() {
        List<String> keys = new ArrayList<>();
        Bukkit.recipeIterator().forEachRemaining(recipe -> {
            if (isSnack(recipe)) keys.add(((Keyed) recipe).getKey().getKey());
        });
        return keys;
    }

    private static boolean isSnack(Recipe recipe) {
        return recipe instanceof Keyed keyed && SnackRecipes.isSnack(keyed.getKey());
    }

    /** Each bread from the one before, and the items are the same as those of /give. */
    private boolean chain(TestPlayer player) {
        ItemStack half = made(player, "half_bread", null, ItemStack.of(Material.BREAD));
        ItemStack quarter = made(player, "quarter_bread", null, half);
        made(player, "rett_bread", null, quarter);
        made(player, "drill_bread", ItemStack.of(Material.SUGAR), ItemStack.of(Material.BREAD));
        made(player, "bire_bread", ItemStack.of(Material.APPLE), ItemStack.of(Material.BREAD));
        ItemStack water = ItemStack.of(Material.POTION);
        water.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(PotionType.WATER));
        made(player, "cola_potion", ItemStack.of(Material.SUGAR), water);
        return true;
    }

    private ItemStack made(TestPlayer player, String id, ItemStack above, ItemStack middle) {
        ItemStack crafted = grid(player, above, middle);
        ItemStack given = SpaceServerTest.extraItems().create(id).orElseThrow();
        isTrue(given.isSimilar(crafted), id + ": " + crafted + " instead of " + given);
        isTrue(
                crafted.getItemMeta().getItemModel().toString().equals("cyberente:" + id),
                id + " looks like " + crafted.getItemMeta().getItemModel());
        return crafted;
    }

    private boolean isCrafted(TestPlayer player) throws Exception {
        return player.act(
                () -> !grid(player, null, ItemStack.of(Material.BREAD)).isEmpty());
    }

    /** With a player, because the switch hears only of those. */
    private ItemStack grid(TestPlayer player, ItemStack above, ItemStack middle) {
        ItemStack[] grid = {null, above, null, null, middle, null, null, null, null};
        return this.server.getServer().craftItem(grid, player.player().getWorld(), player.player());
    }
}
