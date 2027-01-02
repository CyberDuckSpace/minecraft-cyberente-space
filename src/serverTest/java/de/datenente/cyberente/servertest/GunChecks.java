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

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.Held;
import de.datenente.cyberente.space.gravity.HeldMobs;
import de.datenente.cyberente.space.gravity.LaserHands;
import de.datenente.cyberente.space.guns.GunStyle;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.guns.LaserShot;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.upgrades.DeviceValue;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.SmgPower;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Ravager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

/** The weapons. Nobody is there: a husk that stands still has them in its hand. */
final class GunChecks {

    private static final String GUN = "laser_gun";
    private static final NamespacedKey CALM = new NamespacedKey("cyberente", "gravity_held");
    private static final int HEIGHT = 220;

    private static final DeviceValue STRENGTH = GravityPower.DEVICE.values().getLast();

    /** Takes ravagers. */
    private static final Step BETTER = new Step(
            Map.of(STRENGTH.figures().getFirst(), 2.5, STRENGTH.figures().getLast(), 3.0), new Price(0, 0, 0));

    private static final DeviceValue RANGE = GravityPower.DEVICE.values().getFirst();
    private static final Step FAR = new Step(Map.of(RANGE.figures().getFirst(), 32.0), new Price(0, 0, 0));

    /** Through this many chunks something is shot at and held. */
    private static final int FAR_CHUNKS = 5;

    /** The way from the husk to the wall, along x; all in one chunk. */
    private static final int LENGTH = 13;

    private final SpaceServerTest server;
    private final AtomicBoolean enabled = new AtomicBoolean(true);

    /** Everything beyond this x is protected. */
    private volatile double border = Double.MAX_VALUE;

    /** The same for everything before this one. */
    private volatile double firstBorder = -Double.MAX_VALUE;

    private Location floor;

    GunChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static Optional<ItemStack> gun() {
        return item(GUN);
    }

    private static Optional<ItemStack> item(String id) {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems().create(id);
    }

    void run() {
        this.server.check("the laser gun is switched on and off", () -> {
            isTrue(gun().isEmpty(), "it can be given while it is off");
            this.server.space("enable guns");
            eventually(() -> gun().isPresent(), "still off");
            isTrue(item(LaserRifle.ID).isPresent(), "no rifle");
            isTrue(
                    this.server.getServer().getRecipe(new NamespacedKey("cyberente-space", LaserRifle.ID)) != null,
                    "no recipe");
            this.server.space("disable guns");
            eventually(() -> gun().isEmpty() && item(LaserRifle.ID).isEmpty(), "still on");
        });
        this.server.check("there is a place to shoot", this::prepare);
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
        HitRules rules = new HitRules(
                place -> place.getX() >= this.border || place.getX() < this.firstBorder, player -> Optional.empty());
        this.server.check("a shot hurts monsters and cows, and stops at walls and zones", () -> {
            LaserShot shot = new LaserShot(rules, bolts(scheduler), GunStyle.LASER_GUN);
            this.server.at(this.floor, () -> shoots(shot));
        });
        this.server.check("out of a zone only monsters are hit", () -> {
            LaserShot shot = new LaserShot(rules, bolts(scheduler), GunStyle.LASER_GUN);
            this.server.at(this.floor, () -> leavesZone(shot));
        });
        this.server.check("every shot of an SMG counts, and pushes nobody", () -> {
            LaserShot shot = new LaserShot(rules, bolts(scheduler), GunStyle.LASER_SMG);
            this.server.at(this.floor, () -> hitsFast(shot));
        });
        this.server.check("a rifle shoots through targets, but not through walls and into zones", () -> {
            LaserShot shot = new LaserShot(rules, bolts(scheduler), GunStyle.LASER_RIFLE);
            this.server.at(this.floor, () -> pierces(shot));
        });
        CyberEnteCore core = JavaPlugin.getPlugin(CyberEnteCore.class);
        Messages messages = this.server.texts();
        GravityLaser laser = new GravityLaser(messages);
        LaserHands hands = new LaserHands(
                laser,
                new Track<>(
                        GravityPower.DEVICE,
                        Map.of(STRENGTH, List.of(BETTER), RANGE, List.of(FAR)),
                        () -> true,
                        GravityPower::of),
                DevicePower.ENDLESS);
        HeldMobs mobs = new HeldMobs(new HeldMobs.Services(
                core.getPlatform().isFolia(),
                scheduler,
                messages,
                new CarViewers(core.getBedrockPlayers(), player -> false),
                hands,
                rules,
                this.enabled::get));
        this.server.check("a flung monster is hurt by the wall and is itself again", () -> flings(laser, hands, mobs));
        this.server.check("a flung monster stops at a zone", () -> stopsAtZone(laser, hands, mobs));
        this.server.check("the laser lets go when it is put away or switched off", () -> letsGo(laser, mobs));
        this.server.check("a better laser takes a ravager", () -> takesRavager(laser, mobs));
        this.server.check(
                "a shot and a better laser reach far", () -> reachesFar(laser, hands, mobs, rules, scheduler));
        this.server.check("no monster stays without a mind", () -> wakes(mobs));
        this.server.check("the laser does not take everything", () -> refuses(laser, mobs));
        scheduler.shutdown();
    }

    private void prepare() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        this.floor = new Location(world, 97.5, HEIGHT, 104.5, -90, 0);
        this.server.onServer(() -> {
            world.setDifficulty(Difficulty.NORMAL);
            world.setChunkForceLoaded(this.floor.getBlockX() >> 4, this.floor.getBlockZ() >> 4, true);
            return true;
        });
        // A shot also looks a little behind the shooter: there the next chunk begins
        for (int x = -1; x <= 1; x++)
            await(world.getChunkAtAsync(this.floor.clone().add(x * 16, 0, 0)));
        this.server.at(this.floor, () -> {
            for (int x = 0; x <= LENGTH; x++) {
                for (int z = -3; z <= 3; z++) {
                    block(x, -1, z).setType(Material.STONE);
                    for (int y = 0; y < 5 && x == LENGTH; y++) block(x, y, z).setType(Material.STONE);
                }
            }
            return true;
        });
    }

    private Block block(int x, int y, int z) {
        return this.floor.clone().add(x, y, z).getBlock();
    }

    private <T extends Mob> T mob(Class<T> type, double distance) {
        return this.floor.getWorld().spawn(this.floor.clone().add(distance, 0.2, 0), type, false, mob -> {
            mob.setRemoveWhenFarAway(false);
            mob.setSilent(true);
            if (mob instanceof Husk husk) husk.setAdult();
        });
    }

    /** Looks along the way. */
    private Husk holder() {
        Husk holder = mob(Husk.class, 0);
        holder.setAI(false);
        holder.setRotation(-90, 0);
        return holder;
    }

    private boolean shoots(LaserShot shot) {
        Husk shooter = holder();
        Location aim = shooter.getEyeLocation();
        Husk target = mob(Husk.class, 8);
        double full = target.getHealth();
        try {
            this.border = this.floor.getX() + 6;
            isTrue(!shot.fire(shooter, aim) && target.getHealth() == full, "hurt in a zone");
            this.border = Double.MAX_VALUE;
            block(6, 1, 0).setType(Material.STONE);
            isTrue(!shot.fire(shooter, aim) && target.getHealth() == full, "through a wall");
            isTrue(block(6, 1, 0).getType() == Material.STONE, "the wall is broken");
            block(6, 1, 0).setType(Material.AIR);
            hitsCow(shot, shooter, aim);
            isTrue(shot.fire(shooter, aim), "not hit");
            isTrue(target.getHealth() < full, "not hurt");
            isTrue(shooter.equals(target.getLastDamageCause().getDamageSource().getCausingEntity()), "by nobody");
        } finally {
            this.border = Double.MAX_VALUE;
            for (Entity entity : new Entity[] {shooter, target}) entity.remove();
        }
        return true;
    }

    /** The shooter stands in a zone: the shot goes through the cow and hurts the monster behind it. */
    private boolean leavesZone(LaserShot shot) {
        Husk shooter = holder();
        Husk target = mob(Husk.class, 8);
        Cow cow = mob(Cow.class, 4);
        double full = target.getHealth();
        try {
            Location aim = LaserShot.aim(shooter.getEyeLocation(), cow);
            this.firstBorder = this.floor.getX() + 6;
            isTrue(!shot.fire(shooter, aim), "hurt inside");
            this.firstBorder = this.floor.getX() + 2;
            isTrue(!shot.fire(shooter, aim), "the cow is hurt outside");
            isTrue(shot.fire(shooter, LaserShot.aim(shooter.getEyeLocation(), target)), "the monster is not hit");
            isTrue(target.getHealth() < full, "the monster is not hurt");
            isTrue(cow.getHealth() == cow.getAttribute(Attribute.MAX_HEALTH).getValue(), "the cow is hurt");
        } finally {
            this.firstBorder = -Double.MAX_VALUE;
            for (Entity entity : new Entity[] {shooter, target, cow}) entity.remove();
        }
        return true;
    }

    /** Three in one tick, while the target is still safe from another hit. */
    private boolean hitsFast(LaserShot shot) {
        Husk shooter = holder();
        Husk target = mob(Husk.class, 6);
        target.getAttribute(Attribute.ARMOR).setBaseValue(0);
        double full = target.getHealth();
        try {
            target.setNoDamageTicks(15);
            Vector motion = target.getVelocity();
            Location aim = LaserShot.aim(shooter.getEyeLocation(), target);
            for (int i = 0; i < 3; i++) isTrue(shot.fire(shooter, aim, SmgPower.USUAL), "shot " + i + " does nothing");
            double lost = full - target.getHealth();
            isTrue(Math.abs(lost - 3 * SmgPower.USUAL.damage()) < 0.01, "lost " + lost);
            isTrue(target.getVelocity().equals(motion), "pushed away: " + target.getVelocity());
            isTrue(target.getNoDamageTicks() == 15, "others hit more often: " + target.getNoDamageTicks());
        } finally {
            shooter.remove();
            target.remove();
        }
        return true;
    }

    /** Four in a row, the rifle goes through two. */
    private boolean pierces(LaserShot shot) {
        Husk shooter = holder();
        List<Husk> row = List.of(mob(Husk.class, 3), mob(Husk.class, 5), mob(Husk.class, 8), mob(Husk.class, 10));
        try {
            Location aim = shooter.getEyeLocation();
            hitsOnly(shot, shooter, aim, 0, row, 1);
            hitsOnly(shot, shooter, aim, 2, row, 3);
            block(6, 1, 0).setType(Material.STONE);
            hitsOnly(shot, shooter, aim, 2, row, 2);
            block(6, 1, 0).setType(Material.AIR);
            this.border = this.floor.getX() + 6;
            hitsOnly(shot, shooter, aim, 2, row, 2);
        } finally {
            this.border = Double.MAX_VALUE;
            block(6, 1, 0).setType(Material.AIR);
            shooter.remove();
            row.forEach(Entity::remove);
        }
        return true;
    }

    /** The first ones of the row are hurt, the others are not. */
    private static void hitsOnly(LaserShot shot, Husk shooter, Location aim, int pierce, List<Husk> row, int hit) {
        for (Husk husk : row) {
            husk.setHealth(husk.getAttribute(Attribute.MAX_HEALTH).getValue());
            husk.setNoDamageTicks(0);
        }
        isTrue(shot.fire(shooter, aim, new GunPower(4, 64, 50, pierce)), "nobody is hit");
        for (int place = 0; place < row.size(); place++) {
            Husk husk = row.get(place);
            boolean isHurt =
                    husk.getHealth() < husk.getAttribute(Attribute.MAX_HEALTH).getValue();
            isTrue(isHurt == place < hit, "number " + place + " with " + pierce + ": hurt " + isHurt);
        }
    }

    /** It stands in front of the monster. */
    private void hitsCow(LaserShot shot, Husk shooter, Location aim) {
        Cow cow = mob(Cow.class, 4);
        try {
            // The eyes of the shooter are higher than a cow
            Vector way = cow.getBoundingBox().getCenter().subtract(aim.toVector());
            isTrue(shot.fire(shooter, aim.clone().setDirection(way)), "cow not hit");
            isTrue(cow.getHealth() < cow.getAttribute(Attribute.MAX_HEALTH).getValue(), "cow not hurt");
        } finally {
            cow.remove();
        }
    }

    /** Both of a check. */
    private record Pair(Husk holder, Mob monster) {}

    private Pair hold(GravityLaser laser, HeldMobs mobs) throws Exception {
        Pair pair = this.server.at(this.floor, () -> {
            Husk holder = holder();
            holder.getEquipment().setItemInMainHand(laser.create());
            Husk monster = mob(Husk.class, 4);
            Optional<String> problem = mobs.grab(holder, monster);
            isTrue(problem.isEmpty(), "not taken: " + problem);
            isTrue(!monster.isAware(), "it still thinks");
            isTrue(mobs.grab(holder, monster).isPresent(), "taken twice");
            return new Pair(holder, monster);
        });
        // The eyes of the holder are higher than its middle
        eventually(
                () -> this.server.at(
                        this.floor, () -> pair.monster().getLocation().getY() > HEIGHT + 0.6),
                "it does not float");
        return pair;
    }

    private void remove(Pair pair) throws Exception {
        this.server.at(this.floor, () -> {
            pair.holder().remove();
            pair.monster().remove();
            return true;
        });
    }

    private boolean isItself(Mob mob) throws Exception {
        return this.server.at(
                this.floor,
                () -> mob.isAware() && !mob.getPersistentDataContainer().has(CALM));
    }

    private void flings(GravityLaser laser, LaserHands hands, HeldMobs mobs) throws Exception {
        Pair pair = hold(laser, mobs);
        this.server.at(this.floor, () -> {
            Held held = hands.heldBy(pair.holder().getUniqueId());
            held.fling(pair.holder().getUniqueId());
            isTrue(hands.heldBy(pair.holder().getUniqueId()) == null, "still in the hand");
            return true;
        });
        eventually(() -> isItself(pair.monster()), "it stays calm");
        this.server.at(this.floor, () -> {
            Mob monster = pair.monster();
            double x = monster.getLocation().getX() - this.floor.getX();
            isTrue(x > LENGTH - 3, "it came only " + x + " blocks far");
            isTrue(monster.getHealth() < 18 && !monster.isDead(), "health " + monster.getHealth());
            Entity cause = monster.getLastDamageCause().getDamageSource().getCausingEntity();
            isTrue(pair.holder().equals(cause), "hurt by " + cause);
            return true;
        });
        remove(pair);
    }

    private void stopsAtZone(GravityLaser laser, LaserHands hands, HeldMobs mobs) throws Exception {
        Pair pair = hold(laser, mobs);
        this.border = Math.floor(this.floor.getX()) + 8;
        this.server.at(this.floor, () -> {
            hands.heldBy(pair.holder().getUniqueId()).fling(pair.holder().getUniqueId());
            return true;
        });
        eventually(() -> isItself(pair.monster()), "it stays calm");
        this.server.at(this.floor, () -> {
            isTrue(pair.monster().getBoundingBox().getMaxX() < this.border, "it is in the zone");
            return true;
        });
        this.border = Double.MAX_VALUE;
        remove(pair);
    }

    private void letsGo(GravityLaser laser, HeldMobs mobs) throws Exception {
        Pair armed = hold(laser, mobs);
        this.server.at(this.floor, () -> {
            armed.holder().getEquipment().setItemInMainHand(null);
            return true;
        });
        eventually(() -> isItself(armed.monster()), "held without a laser");
        remove(armed);
        Pair dead = hold(laser, mobs);
        this.server.at(this.floor, () -> {
            dead.holder().remove();
            return true;
        });
        eventually(() -> isItself(dead.monster()), "held by nobody");
        remove(dead);
        Pair off = hold(laser, mobs);
        this.enabled.set(false);
        eventually(() -> isItself(off.monster()), "held while it is off");
        this.enabled.set(true);
        remove(off);
    }

    private void takesRavager(GravityLaser laser, HeldMobs mobs) throws Exception {
        Pair pair = this.server.at(this.floor, () -> {
            Husk holder = holder();
            holder.getEquipment().setItemInMainHand(laser.withLevels(laser.create(), Levels.single(1)));
            Ravager ravager = mob(Ravager.class, 6);
            Optional<String> problem = mobs.grab(holder, ravager);
            isTrue(problem.isEmpty(), "not taken: " + problem);
            return new Pair(holder, ravager);
        });
        this.server.at(this.floor, () -> {
            pair.holder().getEquipment().setItemInMainHand(laser.create());
            return true;
        });
        eventually(() -> isItself(pair.monster()), "a usual laser holds it");
        remove(pair);
    }

    /** On Folia all of these chunks are one region. High above the ground, so nothing is in the way. */
    private void reachesFar(
            GravityLaser laser, LaserHands hands, HeldMobs mobs, HitRules rules, PaperFoliaTaskScheduler scheduler)
            throws Exception {
        World world = this.floor.getWorld();
        for (int chunk = 0; chunk <= FAR_CHUNKS; chunk++) {
            int x = (this.floor.getBlockX() >> 4) + chunk;
            await(world.getChunkAtAsync(x, this.floor.getBlockZ() >> 4));
            this.server.onServer(() -> {
                world.setChunkForceLoaded(x, this.floor.getBlockZ() >> 4, true);
                return true;
            });
        }
        Location above = this.floor.clone().add(0, 12, 0);
        LaserShot shot = new LaserShot(rules, bolts(scheduler), GunStyle.LASER_GUN);
        // A chunk that was just loaded takes a moment until its monsters can be found
        eventually(() -> this.server.at(above, () -> hitsFarAway(shot, above)), "nothing is hit 60 blocks away");
        Pair pair = this.server.at(above, () -> {
            Husk holder = floating(above, 0);
            holder.getEquipment().setItemInMainHand(laser.withLevels(laser.create(), Levels.single(1)));
            Husk monster = floating(above, 20);
            Optional<String> problem = mobs.grab(holder, monster);
            isTrue(problem.isEmpty(), "not taken: " + problem);
            return new Pair(holder, monster);
        });
        Thread.sleep(1000);
        this.server.at(above, () -> {
            Held held = hands.heldBy(pair.holder().getUniqueId());
            isTrue(held != null && held.isHere(), "it did not hold it");
            held.fling(pair.holder().getUniqueId());
            return true;
        });
        eventually(() -> isItself(pair.monster()), "it stays calm");
        remove(pair);
    }

    /** Nobody is there to see them. */
    private LaserBolts bolts(PaperFoliaTaskScheduler scheduler) {
        return new LaserBolts(this.server, scheduler, player -> false);
    }

    private Husk floating(Location place, double distance) {
        return place.getWorld().spawn(place.clone().add(distance, 0, 0), Husk.class, false, husk -> {
            husk.setAdult();
            husk.setSilent(true);
            husk.setGravity(false);
            husk.setRemoveWhenFarAway(false);
            husk.setRotation(-90, 0);
        });
    }

    private boolean hitsFarAway(LaserShot shot, Location above) {
        Husk shooter = floating(above, 0);
        Husk target = floating(above, 60);
        try {
            return shot.fire(shooter, shooter.getEyeLocation(), new GunPower(6, 80, 10));
        } finally {
            shooter.remove();
            target.remove();
        }
    }

    /** As it is saved when the server stops. */
    private void wakes(HeldMobs mobs) throws Exception {
        this.server.at(this.floor, () -> {
            Husk monster = mob(Husk.class, 4);
            monster.setAware(false);
            mobs.onAdd(new EntityAddToWorldEvent(monster, monster.getWorld()));
            isTrue(!monster.isAware(), "somebody else wants it like that");
            monster.getPersistentDataContainer().set(CALM, PersistentDataType.BOOLEAN, true);
            mobs.onAdd(new EntityAddToWorldEvent(monster, monster.getWorld()));
            isTrue(monster.isAware(), "it does not wake up");
            monster.remove();
            return true;
        });
    }

    private void refuses(GravityLaser laser, HeldMobs mobs) throws Exception {
        this.server.at(this.floor, () -> {
            Husk holder = holder();
            holder.getEquipment().setItemInMainHand(laser.create());
            Cow cow = mob(Cow.class, 4);
            Ravager ravager = mob(Ravager.class, 6);
            Husk still = mob(Husk.class, 8);
            still.setAI(false);
            Husk monster = mob(Husk.class, 4);
            this.border = this.floor.getX();
            isTrue(mobs.grab(holder, monster).isPresent(), "out of a zone");
            this.border = Double.MAX_VALUE;
            for (Mob mob : new Mob[] {cow, ravager, still}) {
                isTrue(mobs.grab(holder, mob).isPresent(), "it takes " + mob.getType());
            }
            for (Entity entity : new Entity[] {holder, cow, ravager, still, monster}) entity.remove();
            return true;
        });
    }
}
