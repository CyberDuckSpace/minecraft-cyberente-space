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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.space.features.Feature;
import java.util.List;
import java.util.Objects;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** A base an admin makes with the items of {@code /build} and {@code /bases admin}, from its corners to its end. */
final class OwnBaseChecks {

    private static final NamespacedKey ADMIN_ITEM = new NamespacedKey("cyberente", "admin_item");
    private static final String ID = "own_suedhafen";

    /** Far away from every building, high over the ground. */
    private static final int ASIDE = 400;

    private static final int HEIGHT = 220;

    /** Half of the floor. */
    private static final int HALF = 12;

    private static final List<Feature> NEEDED = List.of(
            Feature.VEHICLE,
            Feature.BASES,
            Feature.STORAGE,
            Feature.STATION_CHEST,
            Feature.UFO,
            Feature.AIR_GENERATOR,
            Feature.MISSIONS,
            Feature.SHOP);

    private final SpaceServerTest server;
    private final World moon;

    OwnBaseChecks(SpaceServerTest server, World moon) {
        this.server = server;
        this.moon = moon;
    }

    void run() {
        this.server.check("an admin makes a base with two corners and a name", () -> with(this::makes));
        this.server.check("the items of /build add to a base what players see in its menu", () -> with(this::adds));
        this.server.check("a base gets a warp, another name and keeps its storage", () -> with(this::changes));
        this.server.check("a deleted base leaves its blocks unprotected", () -> with(this::deletes));
    }

    private interface Visit {
        void with(TestPlayer admin) throws Exception;
    }

    private void with(Visit visit) throws Exception {
        for (Feature feature : NEEDED) this.server.space("enable " + feature.word());
        try (TestPlayer admin = TestPlayer.joined(this.server, "Baumeister")) {
            floor();
            admin.teleport(middle().add(0.5, 1, 0.5));
            admin.act(() -> {
                for (String permission : List.of("cyberente.build", "cyberente.bases.admin")) {
                    admin.player().addAttachment(this.server, permission, true);
                }
                return true;
            });
            BuildModeChecks.runs(admin, "bases admin setup");
            visit.with(admin);
        } finally {
            for (Feature feature : NEEDED.reversed()) this.server.space("disable " + feature.word());
        }
    }

    // region World
    private Location middle() {
        return new Location(this.moon, ASIDE, HEIGHT, -ASIDE);
    }

    private void floor() throws Exception {
        for (int x = -HALF; x <= HALF; x += 8) {
            for (int z = -HALF; z <= HALF; z += 8) await(this.moon.getChunkAtAsync(middle().add(x, 0, z)));
        }
        this.server.at(middle(), () -> {
            Block middle = middle().getBlock();
            for (int x = -HALF; x <= HALF; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    Block block = middle.getRelative(x, 0, z);
                    if (block.isEmpty()) block.setType(Material.STONE, false);
                }
            }
            return true;
        });
    }

    private Material type(Location place) throws Exception {
        return this.server.at(place, () -> place.getBlock().getType());
    }
    // endregion

    // region Items
    private static ItemStack kit(Player admin, String id) {
        for (ItemStack item : admin.getInventory().getContents()) {
            if (item == null || item.isEmpty()) continue;
            if (id.equals(item.getPersistentDataContainer().get(ADMIN_ITEM, PersistentDataType.STRING))) return item;
        }
        throw new AssertionError("no item " + id);
    }

    private static void clicks(TestPlayer admin, String item, Block block) throws Exception {
        admin.act(() -> {
            Player player = admin.player();
            admin.forgetPackets();
            player.getInventory().setHeldItemSlot(8);
            player.getInventory().setItemInMainHand(kit(player, item).clone());
            admin.rightClick(block);
            return true;
        });
    }

    private static void firstCorner(TestPlayer admin, Block block) throws Exception {
        admin.act(() -> new PlayerInteractEvent(
                        admin.player(), Action.LEFT_CLICK_BLOCK, kit(admin.player(), "base_area"), block, BlockFace.UP)
                .callEvent());
    }

    private static void isTold(TestPlayer admin, String part) throws Exception {
        try {
            eventually(() -> admin.act(admin::chat).contains(part), "not told: " + part);
        } catch (AssertionError other) {
            throw new AssertionError("not told: " + part + ", but: " + admin.act(admin::chat), other);
        }
    }

    private String about(String name) throws Exception {
        return this.server.answer("bases " + name);
    }

    private void isThere(String part) throws Exception {
        eventually(() -> about("suedhafen").contains(part), "no " + part);
    }

    /** Whether a player without rights can break it. */
    private boolean isProtected(Location place) throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, "Gast")) {
            guest.teleport(middle().add(0.5, 1, 0.5));
            guest.act(() -> {
                guest.player().setGameMode(GameMode.SURVIVAL);
                return guest.player().breakBlock(place.getBlock());
            });
            return !type(place).isAir();
        }
    }
    // endregion

    private void makes(TestPlayer admin) throws Exception {
        String answer = BuildModeChecks.runs(admin, "bases admin create Südhafen");
        isTrue(answer.contains("zwei Ecken"), answer);
        firstCorner(admin, middle().add(-HALF, 0, -HALF).getBlock());
        clicks(admin, "base_area", middle().add(3, 0, 3).getBlock());
        isTold(admin, "16 mal 16");
        clicks(admin, "base_area", middle().add(HALF, 0, HALF).getBlock());
        isTold(admin, "25 mal 25");
        answer = BuildModeChecks.runs(admin, "bases admin create Aurora");
        isTrue(answer.contains("So heißt schon etwas"), answer);
        answer = BuildModeChecks.runs(admin, "bases admin create Südhafen");
        isTrue(answer.contains("ist da und geschützt"), answer);
        isTrue(isProtected(middle().add(2, 0, 2)), "a player can break its floor");
        isTrue(about("suedhafen").contains("dein Lager"), about("suedhafen"));
        answer = BuildModeChecks.runs(admin, "bases admin create Nordhafen");
        isTrue(answer.contains("schon eine Station oder Basis"), answer);
        isTrue(
                this.server.onServer(
                        () -> this.moon.getPersistentDataContainer().has(new NamespacedKey("cyberente", "own_bases"))),
                "not saved");
    }

    private void adds(TestPlayer admin) throws Exception {
        String before = about("suedhafen");
        isTrue(!before.contains("Landeplatz") && !before.contains("Stationskiste"), before);
        clicks(admin, "landing_pad", middle().getBlock());
        isTold(admin, "Hier können jetzt Schiffe landen");
        isTrue(type(middle()) == Material.SEA_LANTERN, "no pad: " + type(middle()));
        isThere("ein Landeplatz");

        Location chest = middle().add(1, 1, 2);
        clicks(admin, "storage_chest", chest.getBlock().getRelative(BlockFace.DOWN));
        isTold(admin, "Südhafen");
        isTrue(type(chest) == Material.CHEST, "no chest: " + type(chest));
        String base = this.server.at(chest, () -> BaseStorageChecks.base(chest.getBlock()));
        isTrue(Objects.equals(base, this.moon.getKey() + "/" + ID), "the chest is one of " + base);

        Location all = middle().add(3, 1, 2);
        clicks(admin, "station_chest", all.getBlock().getRelative(BlockFace.DOWN));
        eventually(() -> type(all) == Material.TRAPPED_CHEST, "no chest for all");
        isThere("Stationskiste");

        Location generator = middle().add(-3, 1, 2);
        clicks(admin, "air_generator", generator.getBlock().getRelative(BlockFace.DOWN));
        eventually(() -> !type(generator).isAir(), "no air generator");
        isThere("Luft in den Räumen");

        for (String item : List.of("mission_leader", "trader")) {
            Location place = middle().add(item.equals("trader") ? -2 : 2, 0, -2);
            clicks(admin, item, place.getBlock());
            isTold(admin, "Hier steht jetzt");
        }
        isThere("Luna");
        isThere("Shop");
        // A player opens the storage and not the chest
        BuildModeChecks.runs(admin, "build");
        if (!ServerTestPlugin.DATABASE) return;
        for (Location place : List.of(chest, all)) {
            admin.act(() -> {
                admin.forgetPackets();
                admin.player().getInventory().clear();
                admin.rightClick(place.getBlock());
                isTrue(!(admin.window().getHolder(false) instanceof Chest), "the chest itself opens");
                return true;
            });
            eventually(
                    () -> admin.act(
                            () -> admin.got("ClientboundShowDialogPacket") || admin.got("ClientboundOpenScreenPacket")),
                    "nothing opens");
            admin.act(() -> {
                admin.player().closeInventory();
                return true;
            });
        }
    }

    private boolean hasWarp() throws Exception {
        return this.server.onServer(() -> JavaPlugin.getPlugin(CyberEnte.class)
                .getServices()
                .getWarps()
                .find(ID)
                .isPresent());
    }

    private void changes(TestPlayer admin) throws Exception {
        isTrue(!hasWarp(), "a warp nobody wanted");
        String answer = BuildModeChecks.runs(admin, "bases admin warp suedhafen");
        isTrue(answer.contains("/warp " + ID), answer);
        isTrue(hasWarp(), "no warp");
        answer = BuildModeChecks.runs(admin, "bases admin warp suedhafen off");
        isTrue(answer.contains("kein Warp"), answer);
        isTrue(!hasWarp(), "still a warp");
        answer = BuildModeChecks.runs(admin, "bases admin rename suedhafen Große Werft");
        isTrue(answer.contains("Große Werft"), answer);
        isTrue(about("grosse_werft").contains("Große Werft"), about("grosse_werft"));
        BuildModeChecks.runs(admin, "bases admin rename grosse_werft Südhafen");
        isThere("dein Lager");
    }

    private void deletes(TestPlayer admin) throws Exception {
        String answer = BuildModeChecks.runs(admin, "bases admin delete suedhafen");
        isTrue(answer.contains("wirklich löschen"), answer);
        Location floor = middle().add(9, 0, 9);
        isTrue(isProtected(floor), "it is gone without an answer");
        answer = BuildModeChecks.runs(admin, "bases admin delete suedhafen confirm");
        isTrue(answer.contains("ist gelöscht"), answer);
        isTrue(!about("suedhafen").contains("dein Lager"), about("suedhafen"));
        isTrue(type(middle()) == Material.SEA_LANTERN, "its blocks are gone");
        isTrue(!isProtected(floor), "it is still protected");
        this.server.at(middle(), () -> {
            middle().getNearbyEntitiesByType(Mannequin.class, HALF * 2).forEach(Mannequin::remove);
            return true;
        });
    }
}
