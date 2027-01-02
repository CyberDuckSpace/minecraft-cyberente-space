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

import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.guards.GuardBodies;
import de.datenente.cyberente.space.guards.GuardHits;
import de.datenente.cyberente.space.guards.GuardModel;
import de.datenente.cyberente.space.npc.NpcViewers;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Zombie;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

/** Who sees the 3D guards of the pack, and that those of missions can still be hit. */
final class GuardModelChecks {

    private static final int HEIGHT = 200;
    private static final int SIZE = 5;
    private static final double AROUND = 6;

    /** Body, head, arms and two legs. */
    private static final int PARTS = 5;

    private final SpaceServerTest server;

    /** Whether the Java player has loaded the pack. */
    private final AtomicBoolean hasPack = new AtomicBoolean(true);

    private Location middle;

    GuardModelChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("guards have a model with the pack and can be hit", () -> {
            prepare();
            PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
            try (TestPlayer java = TestPlayer.joined(this.server, "GuardJava");
                    TestPlayer bedrock = TestPlayer.onBedrock(this.server, "GuardBedrock")) {
                GuardBodies bodies = new GuardBodies(
                        this.server,
                        scheduler,
                        new NpcViewers(
                                player -> player.getUniqueId().equals(bedrock.id()),
                                player -> this.hasPack.get(),
                                player -> false),
                        version -> true,
                        player -> true);
                GuardHits hits = new GuardHits(bodies);
                this.server.getServer().getPluginManager().registerEvents(bodies, this.server);
                this.server.getServer().getPluginManager().registerEvents(hits, this.server);
                java.teleport(this.middle.clone().add(-2, 0, 0));
                bedrock.teleport(this.middle.clone().add(-2, 0, 1));
                ofMission(bodies, java, bedrock);
                ofStation(bodies, java, bedrock);
                HandlerList.unregisterAll(bodies);
                HandlerList.unregisterAll(hits);
            } finally {
                scheduler.shutdown();
            }
        });
    }

    private void prepare() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        this.middle = new Location(world, 168.5, HEIGHT, 168.5);
        await(world.getChunkAtAsync(this.middle));
        this.server.onServer(() -> {
            world.setDifficulty(Difficulty.NORMAL);
            return true;
        });
        this.server.at(this.middle, () -> {
            for (int x = -SIZE; x <= SIZE; x++) {
                for (int z = -SIZE; z <= SIZE; z++) {
                    this.middle.clone().add(x, -1, z).getBlock().setType(Material.STONE);
                }
            }
            return true;
        });
    }

    private <T extends Mob> T worn(GuardBodies bodies, Class<T> type, GuardModel model) throws Exception {
        return this.server.at(this.middle, () -> {
            T mob = this.middle.getWorld().spawn(this.middle, type, false, made -> {
                made.setAI(false);
                made.setSilent(true);
                made.setPersistent(false);
                made.customName(Component.text("Guard"));
                if (made instanceof Zombie zombie) {
                    zombie.setAdult();
                    zombie.setShouldBurnInDay(false);
                }
            });
            bodies.wear(mob, model);
            return mob;
        });
    }

    private List<Entity> all() {
        return this.middle.getWorld().getNearbyEntities(this.middle, AROUND, AROUND, AROUND).stream()
                .filter(entity ->
                        entity instanceof Display || entity instanceof Interaction || entity instanceof ArmorStand)
                .toList();
    }

    private List<Entity> seenBy(TestPlayer player) {
        return all().stream().filter(player.player()::canSee).toList();
    }

    private void ofMission(GuardBodies bodies, TestPlayer java, TestPlayer bedrock) throws Exception {
        bedrock.act(() -> {
            bedrock.forgetPackets();
            return true;
        });
        Zombie guard = worn(bodies, Zombie.class, GuardModel.FIGHTER);
        eventually(() -> this.server.at(this.middle, () -> !java.player().canSee(guard)), "Java sees the zombie");
        this.server.at(this.middle, () -> {
            List<Entity> seen = seenBy(java);
            long parts = seen.stream().filter(ItemDisplay.class::isInstance).count();
            isTrue(parts == PARTS, parts + " parts");
            isTrue(seen.stream().noneMatch(Entity::isPersistent), "it is saved");
            isTrue(seenBy(bedrock).isEmpty(), "Bedrock sees parts");
            isTrue(bedrock.player().canSee(guard), "Bedrock does not see the zombie");
            return true;
        });
        eventually(() -> bedrock.act(() -> wearsModel(bedrock, guard)), "Bedrock does not see a guard");
        isHit(java, guard);
        follows(java, guard);
        // Whoever unloads the pack sees the zombie again
        this.hasPack.set(false);
        eventually(
                () -> this.server.at(this.middle, () -> java.player().canSee(guard) && all().isEmpty()), "no zombie");
        this.hasPack.set(true);
        eventually(() -> this.server.at(this.middle, () -> !all().isEmpty()), "no model again");
        this.server.at(this.middle, () -> {
            guard.setHealth(0);
            return true;
        });
        eventually(() -> this.server.at(this.middle, () -> all().isEmpty()), "the model stays");
    }

    private static boolean wearsModel(TestPlayer viewer, Entity guard) throws ReflectiveOperationException {
        List<ItemStack> heads = viewer.wornBy(guard, "HEAD");
        return !heads.isEmpty()
                && Key.key("cyberente", "guard_mars").equals(heads.getLast().getData(DataComponentTypes.ITEM_MODEL));
    }

    private Entity box(TestPlayer java) {
        return seenBy(java).stream()
                .filter(Interaction.class::isInstance)
                .findFirst()
                .orElseThrow(() -> new AssertionError("nothing to click"));
    }

    private void isHit(TestPlayer java, Zombie guard) throws Exception {
        java.act(() -> {
            // By day a zombie burns, and right after that a weak hit does nothing
            guard.setFireTicks(0);
            guard.setNoDamageTicks(0);
            double before = guard.getHealth();
            java.hit(box(java));
            isTrue(guard.getHealth() < before, "the hit does not count");
            return true;
        });
    }

    private void follows(TestPlayer java, Zombie guard) throws Exception {
        Location next = this.middle.clone().add(1.5, 0, 0);
        isTrue(await(guard.teleportAsync(next)), "no way");
        eventually(
                () -> this.server.at(
                        next,
                        () -> seenBy(java).stream()
                                .allMatch(part -> part.getLocation().distance(next) < 0.2)),
                "the model stays behind");
    }

    private void ofStation(GuardBodies bodies, TestPlayer java, TestPlayer bedrock) throws Exception {
        IronGolem guard = worn(bodies, IronGolem.class, GuardModel.STATION);
        eventually(
                () -> this.server.at(
                        this.middle,
                        () -> !java.player().canSee(guard) && !bedrock.player().canSee(guard)),
                "somebody sees the golem");
        this.server.at(this.middle, () -> {
            isTrue(seenBy(bedrock).stream().anyMatch(ArmorStand.class::isInstance), "no guard on Bedrock");
            isTrue(seenBy(java).stream().noneMatch(ArmorStand.class::isInstance), "Java sees the stand");
            guard.remove();
            return true;
        });
        eventually(() -> this.server.at(this.middle, () -> all().isEmpty()), "the model stays");
    }
}
