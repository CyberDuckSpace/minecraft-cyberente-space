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
import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;

/** The turret of an armoured car on Bedrock: what the clients of the driver and of somebody who watches are told of it. */
final class TurretChecks {

    private static final String DATA = "ClientboundSetEntityDataPacket";
    private static final String EQUIPMENT = "ClientboundSetEquipmentPacket";
    private static final String ROTATION = "net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Rot";

    private static final int PLACE_X = 136;
    private static final int PLACE_Y = 230;
    private static final int SIZE = 5;

    /** Half a turn takes 20 ticks. */
    private static final long TURN_MILLIS = 1500;

    /** One for each two ticks of a turn by 90 degrees and one for the rest, and some of others, like the lights. */
    private static final int MOST_PACKETS = 9;

    private final SpaceServerTest server;

    TurretChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("Bedrock: the turret of an armoured car follows the driver, with few packets", () -> {
            for (Feature feature : List.of(Feature.VEHICLE, Feature.CARS, Feature.ARMORED_CAR)) {
                this.server.space("enable " + feature.word());
            }
            World world = this.server.getServer().getWorlds().getFirst();
            Location place = new Location(world, PLACE_X + 0.5, PLACE_Y + 1, 8.5);
            this.server.keepLoaded(place, true);
            try (TestPlayer driver = TestPlayer.onBedrock(this.server, "TurretDriver");
                    TestPlayer bedrock = TestPlayer.onBedrock(this.server, "TurretBedrock");
                    TestPlayer java = TestPlayer.joined(this.server, "TurretJava")) {
                this.server.at(place, () -> floor(place, Material.OBSIDIAN));
                for (TestPlayer player : List.of(driver, bedrock, java))
                    player.teleport(place.clone().add(2, 0, 2));
                this.server.at(place, () -> SpaceServerTest.spawnRoot(place, "armored"));
                switchOffAndOn();
                follows(place, driver, bedrock, java);
            } finally {
                this.server.removeCar(place);
                this.server.at(place, () -> floor(place, Material.AIR));
                this.server.keepLoaded(place, false);
            }
        });
    }

    private static boolean floor(Location place, Material material) {
        for (int x = -SIZE; x <= SIZE; x++) {
            for (int z = -SIZE; z <= SIZE; z++) {
                place.getBlock().getRelative(x, -1, z).setType(material);
            }
        }
        return true;
    }

    /** Only then a root that somebody else has put there gets its car. */
    private void switchOffAndOn() throws Exception {
        this.server.space("disable " + Feature.VEHICLE.word());
        this.server.space("enable " + Feature.VEHICLE.word());
    }

    private void follows(Location place, TestPlayer driver, TestPlayer bedrock, TestPlayer java) throws Exception {
        eventually(() -> driver.act(() -> !near(place, Interaction.class).isEmpty()), "no car");
        Thread.sleep(500);
        driver.act(() -> {
            driver.rightClick(near(place, Interaction.class).getFirst());
            return true;
        });
        eventually(() -> driver.act(() -> driver.player().isInsideVehicle()), "not in the car");
        look(driver, 0, 0);
        Thread.sleep(TURN_MILLIS);
        ArmorStand stand = driver.act(() -> near(place, ArmorStand.class).getFirst());
        eventually(() -> driver.act(() -> bedrock.player().canSee(stand)), "nobody sees the car on Bedrock");
        isTrue(driver.act(() -> !java.player().canSee(stand)), "Java gets the car for Bedrock");
        expect(driver, stand, 0, 0);

        List<TestPlayer> all = List.of(driver, bedrock, java);
        for (TestPlayer player : all) forget(player);
        look(driver, 90, 10);
        Thread.sleep(TURN_MILLIS);
        // Half of 90, and 10 above the level of 46; see BedrockSignal.Aim
        expect(driver, stand, 45, 56);
        for (TestPlayer player : List.of(driver, bedrock)) {
            long told = about(player, stand, DATA);
            isTrue(told >= 2 && told <= MOST_PACKETS, player.id() + " got " + told + " packets");
            isTrue(about(player, stand, EQUIPMENT) == 0, "the model was sent again");
        }
        isTrue(about(java, stand, DATA) == 0, "Java is told of it");

        for (TestPlayer player : all) forget(player);
        Thread.sleep(TURN_MILLIS);
        isTrue(about(bedrock, stand, DATA) <= 1, "packets while nothing moves: " + about(bedrock, stand, DATA));

        // He gets out while it still turns, the short way around the back: from 45 to 130
        look(driver, -100, 0);
        Thread.sleep(200);
        driver.act(() -> driver.player().leaveVehicle());
        Thread.sleep(500);
        double left = driver.act(() -> stand.getLeftLegRotations().x());
        isTrue(left > 46 && left < 130, "turned to " + left);
        isTrue(driver.act(() -> stand.getLeftLegRotations().z() == 0), "the lights are still on");
    }

    private static void expect(TestPlayer driver, ArmorStand stand, int side, int lift) throws Exception {
        driver.act(() -> {
            var leg = stand.getLeftLegRotations();
            isTrue((int) leg.x() == side && (int) leg.y() == lift, "the leg is " + leg + " for " + side + " " + lift);
            return true;
        });
    }

    /** As a client tells it that sits in something. The car looks to 0. */
    private static void look(TestPlayer player, float yaw, float pitch) throws Exception {
        player.act(() -> {
            TestPlayer.call(
                    player.listener(), "handleMovePlayer", TestPlayer.create(ROTATION, yaw, pitch, true, false));
            Player seen = player.player();
            isTrue(seen.getYaw() == yaw && seen.getPitch() == pitch, "he looks to " + seen.getLocation());
            return true;
        });
    }

    private static void forget(TestPlayer player) throws Exception {
        player.act(() -> {
            player.forgetPackets();
            return true;
        });
    }

    /** Also within bundles. */
    private static long about(TestPlayer player, Entity entity, String packet) throws Exception {
        return player.act(() -> {
            long found = 0;
            for (Object sent : player.packets().flatMap(TurretChecks::single).toList()) {
                if (!sent.getClass().getSimpleName().equals(packet)) continue;
                Object id = TestPlayer.call(sent, packet.equals(DATA) ? "id" : "getEntity");
                if (id.equals(entity.getEntityId())) found++;
            }
            return found;
        });
    }

    private static Stream<Object> single(Object packet) {
        if (!packet.getClass().getSimpleName().equals("ClientboundBundlePacket")) return Stream.of(packet);
        try {
            Iterable<?> inside = (Iterable<?>) TestPlayer.call(packet, "subPackets");
            return StreamSupport.stream(inside.spliterator(), false).map(Object.class::cast);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static <T extends Entity> List<T> near(Location place, Class<T> type) {
        return List.copyOf(place.getNearbyEntitiesByType(type, 4));
    }
}
