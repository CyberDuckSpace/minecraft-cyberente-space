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
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.guards.GuardListener;
import de.datenente.cyberente.space.guards.Guards;
import de.datenente.cyberente.space.guards.ZonePeace;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.StationZone.Station;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Husk;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Item;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;

/** The guards of the stations, on a platform that counts as a zone. Nobody is there, so the monsters are reported by hand. */
final class GuardChecks {

    private static final String HELP = "cyberente help moon";
    private static final String LINE = "Wache";
    private static final int HEIGHT = 240;

    /** Around the middle of a chunk: all of it belongs to one region. */
    private static final int SIZE = 7;

    private static final double AROUND = 24;

    private final SpaceServerTest server;
    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final AtomicBoolean watched = new AtomicBoolean(true);
    private Location middle;

    GuardChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("the guards are switched on and off", () -> {
            isTrue(!this.server.answer(HELP).contains(LINE), "there is help");
            this.server.space("enable guards");
            eventually(() -> this.server.answer(HELP).contains(LINE), "no help");
            this.server.space("disable guards");
            eventually(() -> !this.server.answer(HELP).contains(LINE), "the help stays");
        });
        this.server.check("there is a place for guards", this::prepare);
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
        Guards guards = new Guards(new Guards.Services(
                scheduler,
                this.server.texts(),
                new HitRules(place -> false, player -> Optional.empty()),
                new LaserBolts(this.server, scheduler, player -> false),
                block -> isPlatform(block)
                        ? Optional.of(new Station(block.getWorld().getUID(), null))
                        : Optional.empty(),
                place -> this.watched.get(),
                this.enabled::get,
                figure -> {}));
        // The one of Space takes ours for strays and removes them: each one only knows its own guards
        List<Listener> usual = HandlerList.getRegisteredListeners(space()).stream()
                .map(RegisteredListener::getListener)
                .filter(GuardListener.class::isInstance)
                .distinct()
                .toList();
        usual.forEach(HandlerList::unregisterAll);
        GuardListener listener = new GuardListener(guards);
        ZonePeace peace = new ZonePeace(this::isPlatform, this.enabled::get, this.enabled::get);
        for (Listener part : new Listener[] {listener, peace}) {
            this.server.getServer().getPluginManager().registerEvents(part, this.server);
        }
        this.server.check("a guard shoots a monster and sinks again", () -> shoots(guards));
        this.server.check("a guard goes when nobody is there", () -> leaves(guards, this.watched));
        this.server.check("a guard goes when it is switched off", () -> leaves(guards, this.enabled));
        this.server.check("monsters with a name are spared", () -> spares(guards));
        this.server.check("only monsters are hurt in a zone", this::shelters);
        HandlerList.unregisterAll(listener);
        HandlerList.unregisterAll(peace);
        for (Listener part : usual) this.server.getServer().getPluginManager().registerEvents(part, space());
        scheduler.shutdown();
    }

    private static CyberEnteSpace space() {
        return JavaPlugin.getPlugin(CyberEnteSpace.class);
    }

    private boolean isPlatform(Block block) {
        return block.getWorld().equals(this.middle.getWorld())
                && Math.abs(block.getX() - this.middle.getBlockX()) <= SIZE
                && Math.abs(block.getZ() - this.middle.getBlockZ()) <= SIZE;
    }

    private void prepare() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        this.middle = new Location(world, 136.5, HEIGHT, 136.5);
        await(world.getChunkAtAsync(this.middle));
        this.server.onServer(() -> {
            world.setDifficulty(Difficulty.NORMAL);
            world.setChunkForceLoaded(this.middle.getBlockX() >> 4, this.middle.getBlockZ() >> 4, true);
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

    /** It has picked up a diamond. */
    private Husk monster() {
        return this.middle.getWorld().spawn(this.middle.clone().add(0, 0.2, 0), Husk.class, false, husk -> {
            husk.setAdult();
            husk.setSilent(true);
            husk.setRemoveWhenFarAway(false);
            husk.getEquipment().setItemInOffHand(ItemStack.of(Material.DIAMOND));
            husk.getEquipment().setItemInOffHandDropChance(2);
        });
    }

    private Collection<IronGolem> figures() {
        return this.middle.getWorld().getNearbyEntitiesByType(IronGolem.class, this.middle, AROUND);
    }

    private int count() throws Exception {
        return this.server.at(this.middle, () -> figures().size());
    }

    /** Places are found by chance. */
    private Husk attacked(Guards guards) throws Exception {
        Husk monster = this.server.at(this.middle, this::monster);
        eventually(() -> this.server.at(this.middle, () -> guards.send(monster)), "no guard comes");
        this.server.at(this.middle, () -> {
            isTrue(!guards.send(monster), "a second one for the same monster");
            isTrue(figures().size() == 1, figures().size() + " guards");
            IronGolem guard = figures().iterator().next();
            isTrue(!guard.isPersistent(), "it is saved");
            isTrue(guard.getLocation().getY() < HEIGHT, "it is not in the ground");
            return true;
        });
        return monster;
    }

    private void shoots(Guards guards) throws Exception {
        Husk monster = attacked(guards);
        eventually(() -> this.server.at(this.middle, monster::isDead), "the monster lives");
        this.server.at(this.middle, () -> {
            Collection<Item> items = this.middle.getWorld().getNearbyEntitiesByType(Item.class, this.middle, AROUND);
            boolean isDiamond =
                    items.size() == 1 && items.iterator().next().getItemStack().getType() == Material.DIAMOND;
            isTrue(isDiamond, "it dropped " + items);
            items.forEach(Item::remove);
            Material ground = this.middle.clone().add(0, -1, 0).getBlock().getType();
            isTrue(ground == Material.STONE, "the ground is " + ground);
            return true;
        });
        eventually(() -> count() == 0, "the guard stays");
    }

    private void leaves(Guards guards, AtomicBoolean reason) throws Exception {
        Husk monster = attacked(guards);
        reason.set(false);
        eventually(() -> count() == 0, "the guard stays");
        reason.set(true);
        this.server.at(this.middle, () -> {
            monster.remove();
            return true;
        });
    }

    private void spares(Guards guards) throws Exception {
        this.server.at(this.middle, () -> {
            Husk monster = monster();
            monster.customName(this.server.texts().text("guards.name"));
            isTrue(!guards.send(monster), "a guard comes");
            monster.remove();
            return true;
        });
    }

    private void shelters() throws Exception {
        this.server.at(this.middle, () -> {
            Husk monster = monster();
            Cow cow = this.middle.getWorld().spawn(this.middle, Cow.class);
            double full = cow.getHealth();
            cow.damage(2, monster);
            isTrue(cow.getHealth() == full, "the cow is hurt");
            this.enabled.set(false);
            cow.damage(2, monster);
            this.enabled.set(true);
            isTrue(cow.getHealth() < full, "the cow is never hurt");
            double before = monster.getHealth();
            monster.damage(2);
            isTrue(monster.getHealth() < before, "the monster is not hurt");
            cow.remove();
            monster.remove();
            return true;
        });
    }
}
