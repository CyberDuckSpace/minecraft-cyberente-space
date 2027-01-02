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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.HeavyKind;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.gravity.HeavyOwner;
import de.datenente.cyberente.space.gravity.LaserHands;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** The gravity laser and heavy objects as far as they need no players. */
final class GravityChecks {

    private static final String LASER = "gravity_laser";
    private static final NamespacedKey PART = new NamespacedKey("cyberente", "heavy_object");
    private static final int HEIGHT = 200;

    private final SpaceServerTest server;

    GravityChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static boolean isThere() {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getExtraItems()
                .create(LASER)
                .isPresent();
    }

    void run() {
        this.server.check("the gravity laser is switched on and off", () -> {
            isTrue(!isThere(), "it can be given while it is off");
            this.server.space("enable missions");
            this.server.space("enable " + Feature.GRAVITY_LASER.word());
            eventually(GravityChecks::isThere, "still off");
            this.server.space("disable " + Feature.GRAVITY_LASER.word());
            eventually(() -> !isThere(), "still on");
        });
        this.server.check("something heavy sinks to the ground, stays there and goes", this::sinks);
    }

    private void sinks() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location floor = new Location(world, 40.5, HEIGHT, 40.5);
        // In a chunk that goes again there is no way down
        this.server.keepLoaded(floor, true);
        world.getChunkAtAsync(floor).get(30, TimeUnit.SECONDS);
        this.server.at(floor, () -> {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    floor.clone().add(x, 0, z).getBlock().setType(Material.STONE);
                }
            }
            return true;
        });
        AtomicBoolean enabled = new AtomicBoolean(true);
        AtomicInteger gone = new AtomicInteger();
        CyberEnteCore core = JavaPlugin.getPlugin(CyberEnteCore.class);
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
        Messages messages = this.server.texts();
        HeavyObjects objects = new HeavyObjects(new HeavyObjects.Services(
                this.server,
                core.getPlatform().isFolia(),
                scheduler,
                messages,
                new CarViewers(core.getBedrockPlayers(), player -> false),
                new LaserHands(
                        new GravityLaser(messages),
                        new Track<>(GravityPower.DEVICE, Map.of(), () -> false, GravityPower::of),
                        DevicePower.ENDLESS),
                enabled::get));
        HeavyOwner owner = new HeavyOwner() {
            @Override
            public boolean mayMove(Player player) {
                return true;
            }

            @Override
            public void check(HeavyObject object) {}

            @Override
            public void gone(HeavyObject object) {
                gone.incrementAndGet();
            }
        };
        HeavyObject object = this.server.at(floor, () -> {
            isTrue(objects.spawn(HeavyKind.CONTAINER, owner, floor).isEmpty(), "it is in the ground");
            return objects.spawn(HeavyKind.CONTAINER, owner, floor.clone().add(0, 5, 0))
                    .orElseThrow();
        });
        eventually(() -> this.server.at(floor, object::isResting), "it does not come down");
        this.server.at(floor, () -> {
            double height = object.location().getY() - HEIGHT;
            isTrue(Math.abs(height - 1) < 0.05, "it lies at " + height);
            List<Entity> parts = parts(floor);
            isTrue(!parts.isEmpty(), "nothing to see");
            for (Entity part : parts) {
                isTrue(!part.isPersistent(), "saved: " + part);
                isTrue(part.getLocation().distance(object.location()) < 0.7, part.getType() + " stayed behind");
            }
            enabled.set(false);
            return true;
        });
        eventually(() -> this.server.at(floor, () -> parts(floor).isEmpty()), "parts of it stay");
        isTrue(object.isRemoved() && gone.get() == 1, "gone " + gone.get() + " times");
        scheduler.shutdown();
        this.server.keepLoaded(floor, false);
    }

    private static List<Entity> parts(Location place) {
        return place.getNearbyEntities(4, 12, 4).stream()
                .filter(entity -> entity.getPersistentDataContainer().has(PART))
                .toList();
    }
}
