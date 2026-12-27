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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.persistence.PersistentDataType;

/** Space with CyberEnte and the core, as after its automatic installation: everything is off. */
public final class SpaceServerTest extends ServerTestPlugin {

    private static final NamespacedKey CAR_MODEL = new NamespacedKey("cyberente", "car_model");

    @Override
    protected void checks() {
        check("the core runs", () -> isEnabled("CyberEnte-Core"));
        check("CyberEnte runs", () -> isEnabled("CyberEnte"));
        check("Space runs", () -> isEnabled("CyberEnte-Space"));
        for (String command : List.of("space", "vehicle", "missions", "recipes")) {
            check(
                    "/" + command + " exists",
                    () -> isTrue(
                            onServer(() -> getServer().getCommandMap().getCommand(command)) != null,
                            "command is missing"));
        }
        check("everything is off", () -> isTrue(!config().contains("true"), config()));
        check("the moon can be switched on", () -> {
            onServer(() -> getServer().dispatchCommand(getServer().getConsoleSender(), "space enable moon"));
            eventually(() -> config().contains("\"moon\": true"), "the moon is still off");
        });
        for (String type : List.of("MOON", "MARS")) check(type + " is generated", () -> generates(type));
        cars();
    }

    // region Cars
    /** A saved car gets its body when cars are on, exactly once, and keeps its data without it. */
    private void cars() {
        World world = getServer().getWorlds().getFirst();
        Location place = new Location(world, 8.5, 200, 8.5);
        check("a saved car waits while cars are off", () -> {
            onServer(() -> {
                world.setChunkForceLoaded(0, 0, true);
                return true;
            });
            at(place, () -> {
                place.getBlock().getRelative(BlockFace.DOWN).setType(Material.STONE);
                return world.spawn(
                        place,
                        Marker.class,
                        marker -> marker.getPersistentDataContainer()
                                .set(CAR_MODEL, PersistentDataType.STRING, "sports"));
            });
            eventually(() -> seats(place) == 0 && roots(place) == 1, "it has a body");
        });
        check("switching cars on builds it", () -> {
            space("enable car");
            eventually(() -> seats(place) == 1 && roots(place) == 1, "no body");
        });
        check("switching twice builds only one", () -> {
            space("disable car");
            eventually(() -> seats(place) == 0 && roots(place) == 1, "the body is still there");
            space("enable car");
            eventually(() -> seats(place) == 1 && roots(place) == 1, "not exactly one body");
        });
        check("without its marker the car is gone", () -> {
            at(place, () -> {
                nearby(place, Marker.class).forEach(Entity::remove);
                return true;
            });
            eventually(() -> seats(place) == 0 && roots(place) == 0, "something is left");
        });
    }

    private void space(String arguments) throws Exception {
        onServer(() -> getServer().dispatchCommand(getServer().getConsoleSender(), "space " + arguments));
    }

    private int seats(Location place) throws Exception {
        return at(place, () -> nearby(place, Pig.class).size());
    }

    private int roots(Location place) throws Exception {
        return at(place, () -> nearby(place, Marker.class).size());
    }

    /** Like {@link #onServer}, on the region of a place (Folia). */
    private <T> T at(Location place, Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        getServer().getRegionScheduler().execute(this, place, () -> {
            try {
                result.complete(action.call());
            } catch (Exception | LinkageError failure) {
                result.completeExceptionally(failure);
            }
        });
        return await(result);
    }

    private static <T extends Entity> Collection<T> nearby(Location place, Class<T> type) {
        return place.getWorld().getNearbyEntitiesByType(type, place, 4);
    }
    // endregion

    private static String config() throws IOException {
        return Files.readString(Path.of("plugins", "CyberEnte-Space", "config.json"));
    }

    private void generates(String type) throws Exception {
        World world = onServer(() ->
                getServer().createWorld(new WorldCreator("test_" + type.toLowerCase()).generator("CyberEnte:" + type)));
        isTrue(Objects.requireNonNull(world).getGenerator() != null, "vanilla terrain");
        int height = onServer(() -> world.getHighestBlockYAt(0, 0));
        isTrue(height > world.getMinHeight(), "no ground");
    }
}
