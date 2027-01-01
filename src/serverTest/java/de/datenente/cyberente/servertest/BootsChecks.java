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

import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.town.inventions.Invention;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;

/** The Teichtreter-Stiefel on players of Java and Bedrock. */
final class BootsChecks {

    private final SpaceServerTest server;

    BootsChecks(SpaceServerTest server) {
        this.server = server;
    }

    private <T> T on(Callable<T> action) throws Exception {
        return this.server.onServer(action);
    }

    private static boolean wear(TestPlayer player, boolean isOn) {
        ItemStack boots = isOn ? BatteryChecks.give(Invention.POND_BOOTS.id()) : null;
        player.player().getInventory().setBoots(boots);
        return true;
    }

    /** 1 is as fast in the water as on land. */
    private static double speed(TestPlayer player) {
        return Objects.requireNonNull(player.player().getAttribute(Attribute.WATER_MOVEMENT_EFFICIENCY))
                .getValue();
    }

    private static boolean isEnchanted(TestPlayer player) {
        return Arrays.stream(player.player().getInventory().getContents())
                .anyMatch(item -> item != null && item.containsEnchantment(Enchantment.DEPTH_STRIDER));
    }

    private void becomes(TestPlayer player, double speed, String otherwise) throws Exception {
        eventually(() -> on(() -> speed(player) == speed), otherwise);
    }

    void wears(TestPlayer player, Location place) throws Exception {
        Location far = place.clone().add(InventionChecks.LENGTH - 2, 0, 0);
        on(() -> {
            for (Location end : List.of(place, far)) end.getBlock().setType(Material.WATER, false);
            return wear(player, true);
        });
        Thread.sleep(2000);
        player.teleport(far);
        eventually(
                () -> on(() -> player.player().getInventory().getBoots().getData(DataComponentTypes.DAMAGE) == 1),
                "they do not wear");
        on(() -> {
            for (Location end : List.of(place, far)) end.getBlock().setType(Material.AIR);
            return true;
        });
    }

    void speeds(TestPlayer player, Location place) throws Exception {
        isTrue(on(() -> speed(player)) == 0, "fast without them");
        on(() -> wear(player, true));
        becomes(player, 1, "not fast");
        isTrue(!on(() -> isEnchanted(player)), "Java needs no enchantment");
        on(() -> wear(player, false));
        becomes(player, 0, "still fast without them");
        on(() -> wear(player, true));
        becomes(player, 1, "only once");
        this.server.space("disable duck_town");
        becomes(player, 0, "fast without Quakenburg");
        this.server.space("enable duck_town");
        becomes(player, 1, "not fast again");
    }

    void races(TestPlayer player, Location place) throws Exception {
        World race = race();
        try {
            on(() -> wear(player, true));
            becomes(player, 1, "not fast");
            player.teleport(race.getSpawnLocation());
            isTrue(on(() -> speed(player)) == 0, "fast in a race");
            // Put on there
            on(() -> wear(player, false));
            Thread.sleep(300);
            on(() -> wear(player, true));
            Thread.sleep(1000);
            isTrue(on(() -> speed(player)) == 0, "put on in a race they are fast");
            player.teleport(place);
            becomes(player, 1, "not fast after the race");
        } finally {
            player.teleport(place);
            leave(race);
        }
    }

    private World race() throws Exception {
        return on(() -> Objects.requireNonNull(
                new WorldCreator("boots_race").generator(new RaceGenerator()).createWorld()));
    }

    private void leave(World race) throws Exception {
        isTrue(on(() -> Bukkit.unloadWorld(race, false)), "the race world stays");
    }

    void ends(TestPlayer player, Location place) throws Exception {
        on(() -> wear(player, true));
        becomes(player, 1, "not fast");
        player.quit();
        player.join();
        becomes(player, 1, "not fast after the join");
        player.quit();
        // What is in his file: without the boots he must not be fast
        this.server.space("disable duck_town");
        player.join();
        isTrue(on(() -> speed(player)) == 0, "it was saved");
        this.server.space("enable duck_town");
        becomes(player, 1, "not fast again");
        player.die();
        isTrue(on(() -> speed(player)) == 0, "fast when dead");
        player.respawn();
        Thread.sleep(1000);
        isTrue(on(() -> speed(player)) == 0, "fast after the death without boots");
    }

    /** Geyser hands on the enchantment, but not the attribute. */
    void bedrock() throws Exception {
        World race = race();
        try (TestPlayer player = TestPlayer.onBedrock(this.server, "Taucher")) {
            ScheduledTask life = InventionChecks.live(this.server, player);
            try {
                bedrock(player, race);
            } finally {
                life.cancel();
            }
        } finally {
            leave(race);
        }
    }

    private void bedrock(TestPlayer player, World race) throws Exception {
        Location place = on(() -> InventionChecks.prepare(player.player()));
        player.teleport(place);
        ItemStack plain = on(() -> BatteryChecks.give(Invention.POND_BOOTS.id()));
        on(() -> wear(player, true));
        eventually(() -> on(() -> boots(player).getEnchantmentLevel(Enchantment.DEPTH_STRIDER) == 3), "slow");
        player.teleport(race.getSpawnLocation());
        isTrue(on(() -> boots(player).equals(plain)), "in a race they are " + on(() -> boots(player)));
        player.teleport(place);
        eventually(() -> on(() -> isEnchanted(player)), "slow after the race");
        // Taken off, into the backpack
        on(() -> {
            Player owner = player.player();
            owner.getInventory().setItem(5, boots(player));
            owner.getInventory().setBoots(null);
            return true;
        });
        eventually(() -> on(() -> plain.equals(player.player().getInventory().getItem(5))), "the enchantment stays");
        // Thrown away straight from the feet, as Bedrock can
        on(() -> wear(player, true));
        eventually(() -> on(() -> isEnchanted(player)), "not worn again");
        on(() -> {
            Item thrown = place.getWorld().dropItem(player.player().getLocation(), boots(player));
            player.player().getInventory().setBoots(null);
            new PlayerDropItemEvent(player.player(), thrown).callEvent();
            ItemStack found = thrown.getItemStack();
            thrown.remove();
            isTrue(found.equals(plain), "thrown away they are " + found);
            return true;
        });
        // An own enchantment is not touched
        on(() -> {
            ItemStack own = plain.clone();
            own.addEnchantment(Enchantment.DEPTH_STRIDER, 2);
            player.player().getInventory().setBoots(own);
            return true;
        });
        becomes(player, 1, "not fast");
        on(() -> {
            player.player().getInventory().setItem(6, boots(player));
            player.player().getInventory().setBoots(null);
            return true;
        });
        becomes(player, 0, "still fast");
        isTrue(
                on(() -> player.player().getInventory().getItem(6).getEnchantmentLevel(Enchantment.DEPTH_STRIDER)) == 2,
                "the own enchantment is gone");
    }

    private static ItemStack boots(TestPlayer player) {
        return Objects.requireNonNull(player.player().getInventory().getBoots());
    }
}
