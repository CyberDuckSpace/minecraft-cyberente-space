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
import de.datenente.cyberente.space.combat.RocketItem;
import de.datenente.cyberente.space.combat.SpawnProtection;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The rockets of the fighter as far as they need no pilot. */
final class RocketChecks {

    private final SpaceServerTest server;

    RocketChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static Optional<ItemStack> item() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems().create(RocketItem.ID);
    }

    void run() {
        this.server.check("rockets are crafted only while they are switched on", this::isCrafted);
        this.server.check("a rocket is no paper for other recipes", this::isNoPaper);
        this.server.check("nobody is hit within the spawn protection", this::isProtected);
    }

    private ItemStack craft(ItemStack... grid) throws Exception {
        return this.server.onServer(() -> this.server
                .getServer()
                .craftItem(grid, this.server.getServer().getWorlds().getFirst()));
    }

    private ItemStack craftRocket() throws Exception {
        ItemStack iron = ItemStack.of(Material.IRON_INGOT);
        ItemStack paper = ItemStack.of(Material.PAPER);
        ItemStack powder = ItemStack.of(Material.GUNPOWDER);
        return craft(null, iron, null, paper, powder, paper, null, powder.clone(), null);
    }

    private void isCrafted() throws Exception {
        isTrue(item().isEmpty(), "it can be given while it is off");
        isTrue(!RocketItem.isRocket(craftRocket()), "it is crafted while it is off");
        this.server.space("enable vehicle");
        this.server.space("enable ships");
        this.server.space("enable rockets");
        eventually(() -> item().isPresent(), "still off");
        ItemStack crafted = craftRocket();
        isTrue(RocketItem.isRocket(crafted) && crafted.getAmount() == 4, "crafted " + crafted);
        isTrue(RocketItem.isRocket(item().orElseThrow()), "the given one is another item");
    }

    private void isNoPaper() throws Exception {
        ItemStack rocket = item().orElseThrow();
        ItemStack crafted = craft(rocket, ItemStack.of(Material.GUNPOWDER), null, null, null, null, null, null, null);
        isTrue(crafted.isEmpty(), "it became " + crafted);
        this.server.space("disable rockets");
        eventually(() -> item().isEmpty(), "still on");
    }

    private void isProtected() throws Exception {
        World world = this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location spawn = world.getSpawnLocation();
        int radius = this.server.getServer().getSpawnRadius();
        isTrue(SpawnProtection.covers(spawn) == radius > 0, "at the spawn with radius " + radius);
        isTrue(!SpawnProtection.covers(spawn.clone().add(radius + 1, 0, 0)), "outside of radius " + radius);
    }
}
