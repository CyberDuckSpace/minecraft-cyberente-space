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
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.moon.laser.LaserBolt;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Who sees what of a shot that flies. Paper only, as Folia has no real players without a client.
 */
final class BoltChecks {

    private static final String MODEL = "laser_bolt";
    private static final LaserBolt.Look LOOK = new LaserBolt.Look(
            Material.LIME_CONCRETE,
            0.07f,
            Material.LIME_STAINED_GLASS,
            0.15f,
            1.3f,
            MODEL,
            new Particle.DustOptions(Color.LIME, 0.7f),
            0.7);
    private static final int LENGTH = 12;
    private static final String PARTICLES = "ClientboundLevelParticlesPacket";
    private static final String SPAWN = "ClientboundAddEntityPacket";

    private final SpaceServerTest server;

    /** Whether the Bedrock player has the new resource pack. */
    private final AtomicBoolean hasModel = new AtomicBoolean(true);

    BoltChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        if (JavaPlugin.getPlugin(CyberEnteCore.class).getPlatform().isFolia()) return;
        this.server.check("a bolt flies for Java and Bedrock", () -> {
            PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
            LaserBolts bolts = new LaserBolts(this.server, scheduler, player -> this.hasModel.get());
            try (TestPlayer java = TestPlayer.joined(this.server, "BoltJava");
                    TestPlayer bedrock = TestPlayer.onBedrock(this.server, "BoltBedrock")) {
                Location floor = this.server.onServer(() -> BatteryChecks.prepare(java.player()));
                java.teleport(floor);
                bedrock.teleport(floor.clone().add(1, 0, 1));
                Location from = floor.clone().add(0, 1.5, 0);
                eventually(
                        () -> this.server.onServer(() -> bedrock.player()
                                .getWorld()
                                .getPlayersSeeingChunk(from.getChunk())
                                .contains(bedrock.player())),
                        "the chunk does not arrive");
                withModel(bolts, java, bedrock, from);
                withOlderPack(bolts, java, bedrock, from);
            } finally {
                scheduler.shutdown();
            }
        });
    }

    private void shoot(LaserBolts bolts, TestPlayer java, TestPlayer bedrock, Location from) throws Exception {
        this.server.onServer(() -> {
            java.forgetPackets();
            bedrock.forgetPackets();
            bolts.show(from, from.clone().add(LENGTH, 0, 0), LOOK);
            return true;
        });
    }

    private static Collection<ArmorStand> stands(Location from) {
        return from.getWorld().getNearbyEntitiesByType(ArmorStand.class, from, LENGTH, stand -> {
            var item = stand.getEquipment().getItem(EquipmentSlot.HEAD);
            return item.hasItemMeta()
                    && item.getItemMeta().hasItemModel()
                    && item.getItemMeta().getItemModel().getKey().equals(MODEL);
        });
    }

    private void withModel(LaserBolts bolts, TestPlayer java, TestPlayer bedrock, Location from) throws Exception {
        this.hasModel.set(true);
        shoot(bolts, java, bedrock, from);
        int id = this.server.onServer(() -> {
            Collection<ArmorStand> stands = stands(from);
            isTrue(stands.size() == 1, "stands: " + stands.size());
            ArmorStand stand = stands.iterator().next();
            isTrue(stand.getLocation().distance(from.clone().add(LENGTH / 2.0, 0, 0)) < 0.1, "not in the middle");
            isTrue(bedrock.player().canSee(stand) && !java.player().canSee(stand), "the wrong one sees it");
            isTrue(stand.isMarker() && stand.isInvisible() && !stand.isPersistent(), "it is in the way");
            isTrue((int) stand.getLeftLegRotations().x() == LENGTH, "length " + stand.getLeftLegRotations());
            isTrue(!bedrock.got(PARTICLES), "particles as well");
            return stand.getEntityId();
        });
        eventually(
                () -> this.server.onServer(() -> bedrock.packets().anyMatch(packet -> isAbout(packet, id))),
                "Bedrock does not get it");
        isTrue(this.server.onServer(() -> java.packets().noneMatch(packet -> isAbout(packet, id))), "Java gets it");
        gone(from);
    }

    /** The server sends all about a new entity in one packet. */
    private static boolean isAbout(Object packet, int entity) {
        try {
            if (packet.getClass().getSimpleName().equals("ClientboundBundlePacket")) {
                for (Object part : (Iterable<?>) TestPlayer.call(packet, "subPackets")) {
                    if (isAbout(part, entity)) return true;
                }
                return false;
            }
            return packet.getClass().getSimpleName().equals(SPAWN)
                    && TestPlayer.call(packet, "getId").equals(entity);
        } catch (ReflectiveOperationException broken) {
            throw new AssertionError(broken);
        }
    }

    /** Nothing that is not in the pack: a line of particles as before. */
    private void withOlderPack(LaserBolts bolts, TestPlayer java, TestPlayer bedrock, Location from) throws Exception {
        this.hasModel.set(false);
        shoot(bolts, java, bedrock, from);
        this.server.onServer(() -> {
            isTrue(stands(from).isEmpty(), "a stand for nobody");
            isTrue(bedrock.got(PARTICLES), "no particles");
            isTrue(!java.got(PARTICLES), "particles for Java");
            return true;
        });
        gone(from);
    }

    private void gone(Location from) throws Exception {
        eventually(
                () -> this.server.onServer(() -> stands(from).isEmpty()
                        && from.getWorld()
                                .getNearbyEntitiesByType(BlockDisplay.class, from, 1)
                                .isEmpty()),
                "something stays behind");
    }
}
