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

import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.space.features.Feature;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Display;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/** The texts players put up. */
final class TextChecks {

    private static final NamespacedKey TEXT = new NamespacedKey("cyberente", "floating_text");

    /** Far enough from the station, which is protected. */
    private static final int AWAY = 200;

    private static final int HEIGHT = 200;

    private final SpaceServerTest server;

    TextChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(String moon, String lobby) {
        this.server.check("a floating text is put up, changed by its owner only, and taken down", () -> {
            this.server.space("enable " + Feature.FLOATING_TEXT.word());
            World world = SpaceServerTest.world(moon);
            Location floor = new Location(world, AWAY, HEIGHT, AWAY);
            try (TestPlayer owner = TestPlayer.joined(this.server, "Schreiberin");
                    TestPlayer other = TestPlayer.joined(this.server, "Leser")) {
                platform(floor, Material.STONE);
                for (TestPlayer player : List.of(owner, other)) {
                    player.act(() -> {
                        MenuStyle.CHEST.save(player.player());
                        return true;
                    });
                }
                owner.teleport(floor.clone().add(0.5, 1, 1.5));
                puts(owner, floor);
                eventually(() -> targets(floor).size() == 1, "nothing is put up");
                isTrue(owner.act(() -> hand(owner).isEmpty()), "he still has it");
                isTrue(
                        this.server.at(
                                floor,
                                () -> floor.getBlock().getRelative(0, 1, 0).isEmpty()),
                        "a sign");
                eventually(() -> SpaceServerTest.labels(this.server, floor, "Dein Text") == 1, "no text");
                Interaction target = targets(floor).iterator().next();
                this.server.at(floor, () -> {
                    target.getPersistentDataContainer().set(TEXT, PersistentDataType.STRING, "Hallo | Mond");
                    return true;
                });
                eventually(() -> SpaceServerTest.labels(this.server, floor, "Hallo\nMond") == 1, "the old text");
                isTrue(SpaceServerTest.labels(this.server, floor, "") == 1, "more than one");

                other.teleport(floor.clone().add(0.5, 1, 1.5));
                clicks(other, target);
                Thread.sleep(500);
                isTrue(other.act(() -> find(other.window(), "Abbauen")) < 0, "anybody can take it down");
                clicks(owner, target);
                eventually(() -> owner.act(() -> find(owner.window(), "Abbauen")) >= 0, "no menu");
                owner.act(() -> {
                    owner.click(find(owner.window(), "Abbauen"));
                    return true;
                });
                eventually(() -> targets(floor).isEmpty(), "it stays");
                eventually(() -> SpaceServerTest.labels(this.server, floor, "") == 0, "the text stays");
                eventually(
                        () -> owner.act(() -> owner.player().getInventory().contains(Material.OAK_SIGN)),
                        "he does not get it back");
            } finally {
                platform(floor, Material.AIR);
            }
        });
        this.server.check("at a wall a text lies flat on it, as large as its owner wants", () -> {
            this.server.space("enable " + Feature.FLOATING_TEXT.word());
            Location floor = new Location(SpaceServerTest.world(moon), AWAY + 100, HEIGHT, AWAY);
            Location wall = floor.clone().add(0, 2, -1);
            try (BedrockPlayer owner = BedrockPlayer.joined(this.server, "BedWand")) {
                platform(floor, Material.STONE);
                set(wall, Material.STONE);
                owner.client().teleport(floor.clone().add(0.5, 1, 2.5));
                ItemStack text = Objects.requireNonNull(BatteryChecks.give("floating_text"));
                owner.client().act(() -> {
                    owner.client().player().getInventory().clear();
                    owner.client().player().getInventory().setItemInMainHand(text);
                    owner.client().rightClick(wall.getBlock(), BlockFace.SOUTH);
                    return true;
                });
                owner.form("neue Zeile")
                        .type("text", "Lager")
                        .type("size", "big")
                        .press("Speichern");
                eventually(() -> SpaceServerTest.labels(this.server, wall, "Lager") == 1, "another text");
                Interaction target = targets(floor).iterator().next();
                this.server.at(wall, () -> {
                    TextDisplay shown = wall.getNearbyEntitiesByType(TextDisplay.class, 2.5)
                            .iterator()
                            .next();
                    isTrue(shown.getBillboard() == Display.Billboard.FIXED, "it turns to the players");
                    double away = shown.getZ() - (wall.getBlockZ() + 1);
                    isTrue(away > 0 && away < 0.1, "so far from the wall: " + away);
                    isTrue(Math.abs(shown.getYaw()) < 1, "it looks to " + shown.getYaw());
                    isTrue(shown.getTransformation().getScale().x() == 2, "it is not big");
                    BoundingBox click = target.getBoundingBox();
                    isTrue(click.getMinZ() >= wall.getBlockZ() + 0.99, "it reaches into the wall: " + click);
                    return true;
                });
                set(wall, Material.AIR);
                owner.client().act(() -> {
                    owner.tap(target);
                    return true;
                });
                owner.form("Abbauen").press("Abbauen");
                eventually(() -> targets(floor).isEmpty(), "it stays");
            } finally {
                set(wall, Material.AIR);
                platform(floor, Material.AIR);
            }
        });
        this.server.check("Bedrock: a floating text is written and taken down", () -> {
            this.server.space("enable " + Feature.FLOATING_TEXT.word());
            Location floor = new Location(SpaceServerTest.world(moon), AWAY + 50, HEIGHT, AWAY);
            try (BedrockPlayer owner = BedrockPlayer.joined(this.server, "BedText")) {
                platform(floor, Material.STONE);
                owner.client().teleport(floor.clone().add(0.5, 1, 1.5));
                puts(owner.client(), floor);
                owner.form("neue Zeile").type("text", "Mein Haus | Komm rein").press("Speichern");
                eventually(
                        () -> SpaceServerTest.labels(this.server, floor, "Mein Haus\nKomm rein") == 1, "another text");
                Interaction target = targets(floor).iterator().next();
                owner.client().act(() -> {
                    owner.tap(target);
                    return true;
                });
                owner.form("Abbauen").press("Abbauen");
                eventually(() -> targets(floor).isEmpty(), "it stays");
            } finally {
                platform(floor, Material.AIR);
            }
        });
        this.server.check("nobody puts a text into a protected place, or while texts are off", () -> {
            try (TestPlayer guest = TestPlayer.joined(this.server, "Sprayer")) {
                Location spawn = SpaceServerTest.world(lobby).getSpawnLocation().toBlockLocation();
                guest.teleport(spawn.clone().add(0.5, 0, 1.5));
                Location floor = spawn.clone().subtract(0, 1, 0);
                puts(guest, floor);
                Thread.sleep(500);
                isTrue(!guest.act(() -> hand(guest).isEmpty()), "put up in the space station");
                // While they are off nobody is given one
                ItemStack text = Objects.requireNonNull(BatteryChecks.give("floating_text"));
                this.server.space("disable " + Feature.FLOATING_TEXT.word());
                Location moonFloor = new Location(SpaceServerTest.world(moon), AWAY, HEIGHT, AWAY);
                platform(moonFloor, Material.STONE);
                guest.teleport(moonFloor.clone().add(0.5, 1, 1.5));
                puts(guest, moonFloor, text);
                Thread.sleep(500);
                isTrue(
                        !guest.act(() -> hand(guest).isEmpty())
                                && targets(moonFloor).isEmpty(),
                        "put up while off");
                platform(moonFloor, Material.AIR);
            } finally {
                this.server.space("disable " + Feature.FLOATING_TEXT.word());
            }
        });
    }

    private void platform(Location middle, Material material) throws Exception {
        SpaceServerTest.load(this.server, middle, material != Material.AIR);
        this.server.at(middle, () -> {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 2; z++)
                    middle.getBlock().getRelative(x, 0, z).setType(material, false);
            }
            return true;
        });
    }

    private void set(Location place, Material material) throws Exception {
        this.server.at(place, () -> {
            place.getBlock().setType(material, false);
            return true;
        });
    }

    private static void puts(TestPlayer player, Location floor) throws Exception {
        puts(player, floor, Objects.requireNonNull(BatteryChecks.give("floating_text")));
    }

    private static void puts(TestPlayer player, Location floor, ItemStack text) throws Exception {
        player.act(() -> {
            player.player().getInventory().clear();
            player.player().getInventory().setItemInMainHand(text);
            player.rightClick(floor.getBlock());
            return true;
        });
    }

    private static void clicks(TestPlayer player, Interaction target) throws Exception {
        player.act(() -> {
            player.player().closeInventory();
            player.rightClick(target);
            return true;
        });
    }

    private static ItemStack hand(TestPlayer player) {
        return player.player().getInventory().getItemInMainHand();
    }

    private Collection<Interaction> targets(Location floor) throws Exception {
        return this.server.at(floor, () -> floor.getNearbyEntitiesByType(Interaction.class, 3));
    }

    private static int find(Inventory window, String label) {
        for (int slot = 0; slot < window.getSize(); slot++) {
            ItemStack item = window.getItem(slot);
            if (item == null) continue;
            if (PlainTextComponentSerializer.plainText()
                    .serialize(item.effectiveName())
                    .contains(label)) return slot;
        }
        return -1;
    }
}
