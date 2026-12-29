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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Whose vehicle it is, and its colours. */
final class OwnerChecks {

    private static final NamespacedKey USED = new NamespacedKey("cyberente", "vehicle_used");

    /** Where the player looks, not to the south. */
    private static final float YAW = 120;

    /** What the root of a vehicle saves. */
    private record Saved(List<String> owners, Long used, float yaw) {}

    private final SpaceServerTest server;

    OwnerChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("a vehicle belongs to whoever places it", this::isOwned);
        this.server.check("vehicles come in the colours of all 16 dyes", this::hasColours);
        this.server.check("the times of the owners are in the config", () -> {
            String config = SpaceServerTest.config();
            isTrue(config.contains("unusedMinutes") && config.contains("awayMinutes"), config);
        });
    }

    private void isOwned() throws Exception {
        for (String kind : List.of("vehicle", "ship_scout")) {
            eventually(() -> isOn(kind), kind + " is off");
            Location place = new Location(this.server.getServer().getWorlds().getFirst(), 72.5, 230, 8.5, YAW, 0);
            long before = System.currentTimeMillis();
            Player player = FlagChecks.player(place);
            this.server.onServer(() -> {
                place.getWorld().setChunkForceLoaded(4, 0, true);
                return true;
            });
            List<Saved> saved = this.server.at(place, () -> place(player, kind, place));
            isTrue(saved.size() == 1, kind + ": " + saved);
            isTrue(
                    saved.getFirst()
                            .owners()
                            .equals(List.of(player.getUniqueId().toString())),
                    kind + " belongs to " + saved);
            isTrue(Math.abs(saved.getFirst().yaw() - YAW) < 1, kind + " looks to " + saved);
            Long used = saved.getFirst().used();
            isTrue(used != null && used >= before && used <= System.currentTimeMillis(), kind + " was used " + used);
        }
    }

    private List<Saved> place(Player player, String kind, Location place) {
        Block floor = place.getBlock().getRelative(BlockFace.DOWN);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) floor.getRelative(x, 0, z).setType(Material.STONE);
        }
        FlagChecks.rightClick(player, create(kind, Map.of()), floor, BlockFace.UP);
        List<Saved> found = new ArrayList<>();
        for (Marker root : place.getWorld().getNearbyEntitiesByType(Marker.class, place, 4)) {
            found.add(read(root));
            root.remove();
        }
        return found;
    }

    private static Saved read(Marker root) {
        PersistentDataContainer data = root.getPersistentDataContainer();
        List<String> owners = data.getKeys().stream()
                .filter(key -> key.getKey().endsWith("_owner"))
                .map(key -> data.get(key, PersistentDataType.STRING))
                .toList();
        return new Saved(owners, data.get(USED, PersistentDataType.LONG), root.getYaw());
    }

    private boolean isOn(String kind) {
        return this.server.extraItems().create(kind, Map.of()).isPresent();
    }

    private ItemStack create(String kind, Map<String, String> choices) {
        return this.server.extraItems().create(kind, choices).orElseThrow();
    }

    /** A colour that does not exist would be left out. */
    private void hasColours() {
        for (DyeColor dye : DyeColor.values()) {
            String color = dye.name().toLowerCase(Locale.ROOT);
            ItemStack item = create("vehicle", Map.of("model", "van", "color", color));
            PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
            isTrue(
                    data.getKeys().stream()
                            .filter(key -> key.getKey().endsWith("_color"))
                            .anyMatch(key -> color.equals(data.get(key, PersistentDataType.STRING))),
                    "no " + color);
        }
    }
}
