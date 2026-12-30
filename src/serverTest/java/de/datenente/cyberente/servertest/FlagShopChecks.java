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
import static de.datenente.cyberente.servertest.SpaceServerTest.nearby;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.flags.FlagItem;
import de.datenente.cyberente.space.flags.FlagModule;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The flag shop. Nobody is there to buy something. */
final class FlagShopChecks {

    private static final NamespacedKey NPC = new NamespacedKey("cyberente", "station_npc");
    private static final Path SETTINGS = Path.of("plugins", "CyberEnte-Space", "flag-settings.json");
    private static final String HELP = "Iris in der Hauptstation";

    /** One for players with the pack and one for the others. */
    private static final int FIGURES = 2;

    private final SpaceServerTest server;

    FlagShopChecks(SpaceServerTest server) {
        this.server = server;
    }

    void switched() {
        if (FlagModule.isInCyberEnte()) return;
        this.server.check("the flag shop is off until it is switched on", () -> {
            this.server.space("enable flags");
            eventually(() -> this.server.isUsable("flag designs"), "no flags");
            isTrue(!this.server.answer("cyberente help flags").contains(HELP), "the help is there before");
            this.server.space("enable " + Feature.FLAG_SHOP.word());
            eventually(() -> this.server.answer("cyberente help flags").contains(HELP), "no help");
        });
        this.server.check("the prices of the flags are written", () -> {
            String settings = Files.readString(SETTINGS);
            for (String price : new String[] {"\"priceSmall\": 150", "\"priceMedium\": 300", "\"priceLarge\": 600"}) {
                isTrue(settings.contains(price), "no " + price);
            }
        });
        this.server.check("there is a flag item of each size", () -> this.server.onServer(this::sizes));
        this.server.check("the flag shop is switched off", () -> {
            this.server.space("disable " + Feature.FLAG_SHOP.word());
            eventually(() -> !this.server.answer("cyberente help flags").contains(HELP), "still on");
            this.server.space("disable flags");
        });
    }

    private boolean sizes() {
        FlagItem flags = new FlagItem(this.server.texts());
        for (FlagItem.Size size : FlagItem.Size.values()) {
            ItemStack item = JavaPlugin.getPlugin(CyberEnteCore.class)
                    .getExtraItems()
                    .create("flag", Map.of("design", "de", "size", size.label()))
                    .orElseThrow();
            FlagItem.Data data = flags.read(item).orElseThrow();
            isTrue(data.design().equals("de") && data.scale() == size.scale(), size + " is " + data);
        }
        return true;
    }

    /** See LobbyBlueprint: beside the first free pillar, and at the next place if somebody has built there. */
    void keeper(String lobby) {
        if (FlagModule.isInCyberEnte()) return;
        this.server.check("Iris stands in the lobby while the flag shop is on, never in a block", () -> {
            World world = Objects.requireNonNull(
                    this.server.onServer(() -> this.server.getServer().getWorld(lobby)));
            Location first = new Location(world, -6.5, 101, -4.5);
            Location second = new Location(world, -4.5, 101, -6.5);
            for (Location place : new Location[] {first, second}) {
                world.getChunkAtAsync(place).get();
                this.server.onServer(() -> {
                    world.setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, true);
                    return true;
                });
            }
            this.server.space("enable flags");
            this.server.space("enable " + Feature.FLAG_SHOP.word());
            figures(first, FIGURES);
            this.server.space("disable " + Feature.FLAG_SHOP.word());
            figures(first, 0);
            block(first, Material.STONE);
            this.server.space("enable " + Feature.FLAG_SHOP.word());
            figures(second, FIGURES);
            isTrue(this.server.at(first, () -> first.getBlock().getType()) == Material.STONE, "the block is gone");
            this.server.space("disable " + Feature.FLAG_SHOP.word());
            this.server.space("disable flags");
            figures(second, 0);
            block(first, Material.AIR);
        });
    }

    private void block(Location place, Material type) throws Exception {
        this.server.at(place, () -> {
            place.getBlock().setType(type);
            return true;
        });
    }

    private void figures(Location place, int count) throws Exception {
        eventually(
                () -> this.server.at(
                                place,
                                () -> nearby(place, Mannequin.class).stream()
                                        .filter(figure -> figure.getPersistentDataContainer()
                                                .getOrDefault(NPC, PersistentDataType.STRING, "")
                                                .startsWith("iris"))
                                        .filter(figure -> figure.getLocation().distanceSquared(place) < 1)
                                        .count())
                        == count,
                "not " + count + " figures");
    }
}
