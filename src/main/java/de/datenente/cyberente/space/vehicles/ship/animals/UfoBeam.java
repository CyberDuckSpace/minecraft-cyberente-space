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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.ShipTraffic;
import de.datenente.cyberente.space.worlds.SafeFall;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * What comes out below a {@link Ship}: a flash that hurts whoever is right below, and the tractor beam. That pulls
 * everybody below the UFO up and inside, or lets them hang at the height they have, so they fly along. On the region of
 * the UFO.
 */
final class UfoBeam {

    enum State {
        OFF,
        /** Everybody below rises. */
        PULLING,
        /** Whom the beam has caught hangs below the UFO and comes along. */
        HOLDING
    }

    /** Whom the beam of a ship takes. */
    interface Catches {
        boolean wants(Player pilot, LivingEntity target);
    }

    /** The inside of the UFO. */
    interface Cabin {

        /** @return whether they are inside now; if not, they stay hanging right below */
        boolean takeIn(LivingEntity target);
    }

    /** Whom the beam has caught, and how far below the UFO they hang. */
    private record Hanging(double gap, boolean isPlayer) {}

    /** Three hearts. */
    static final double FLASH_DAMAGE = 6;

    /** Ticks between two flashes. */
    static final int FLASH_PAUSE = 10;

    /** The flash and a beam without a level reach this far down (blocks). */
    static final double REACH = 32;

    /** How far to the sides the flash hurts. */
    static final double FLASH_RADIUS = 3.5;

    /** How far to the sides the beam takes somebody; it is this wide at the bottom. */
    static final double RADIUS = 2;

    /** The beam is this wide at the top. */
    private static final double TOP_RADIUS = 0.4;

    /** Whom the beam holds may lag behind this far while the UFO flies. */
    static final double HOLD_RADIUS = 6;

    private static final double HOLD_RATIO = 0.35;
    private static final double MAX_HOLD_SPEED = 1.2;

    /** Nobody hangs closer to the UFO than this. */
    static final double UFO_GAP = 2.5;

    /** Whoever is this close to the UFO gets in. */
    static final double BOARD_GAP = UFO_GAP + 0.75;

    /** Whoever is pulled up all the way gets in from here: they lag behind while the UFO climbs. */
    static final double CLIMBING_GAP = UFO_GAP + 2;

    private static final int SAFE_FALL_INTERVAL_TICKS = 20;
    /** Afterwards players sink slowly to the ground, also over a cliff. */
    private final Consumer<Player> fallSafely;

    private final Supplier<BeamPower> power;
    private final Catches catches;
    private final IntSupplier animalRoom;
    private State state = State.OFF;

    /** Cargo boxes that hang in it as well. */
    private int boxes;

    private int lastFlash = -FLASH_PAUSE;

    private final Map<UUID, Hanging> caught = new HashMap<>();

    /**
     * @param power how strong it is at the moment
     * @param catches whom it takes at all, apart from what no beam ever takes
     * @param animalRoom how many creatures still fit into the ship; without room only one hangs below it
     */
    UfoBeam(Supplier<BeamPower> power, Catches catches, IntSupplier animalRoom, Consumer<Player> fallSafely) {
        this.animalRoom = animalRoom;
        this.power = power;
        this.catches = catches;
        this.fallSafely = fallSafely;
    }

    // region Clicks
    /** @return whether this left click makes a flash */
    boolean strike(int tick) {
        if (tick - this.lastFlash < FLASH_PAUSE) return false;
        this.lastFlash = tick;
        return true;
    }

    State state() {
        return this.state;
    }

    /** How many it has caught. */
    int size() {
        return this.caught.size() + this.boxes;
    }

    /** How many cargo boxes hang in it, see {@link ShipCargo#beam}. */
    void setBoxes(int count) {
        this.boxes = count;
    }

    void pull() {
        this.state = State.PULLING;
    }

    /** No longer up: who is in the beam stays where they are. */
    void hold() {
        this.state = size() == 0 ? State.OFF : State.HOLDING;
    }

    /** Everybody sinks to the ground. */
    void stop() {
        this.state = State.OFF;
        this.boxes = 0;
        this.caught.clear();
    }

    /**
     * Pushes whoever hangs in it up or down.
     *
     * @param down blocks, below 0 is up
     * @param ground how far below the UFO the ground is
     * @param withPlayers whether players go along
     */
    void shift(double down, double ground, boolean withPlayers) {
        double lowest = Math.min(ground, this.power.get().reach());
        this.caught.replaceAll((id, hanging) -> hanging.isPlayer() && !withPlayers
                ? hanging
                : new Hanging(shifted(hanging.gap(), down, lowest), hanging.isPlayer()));
    }

    /** Never into the UFO or the ground. */
    static double shifted(double gap, double down, double lowest) {
        return Math.clamp(gap + down, UFO_GAP, Math.max(UFO_GAP, lowest));
    }

    /** The speed to somewhere below the UFO, for whom the beam holds. */
    static Vector follow(Vector way) {
        Vector speed = way.clone().multiply(HOLD_RATIO);
        return speed.length() > MAX_HOLD_SPEED ? speed.normalize().multiply(MAX_HOLD_SPEED) : speed;
    }

    /** How far below the UFO somebody hangs one tick later while the beam pulls. */
    static double closer(double gap, double lift) {
        return Math.min(gap, Math.max(UFO_GAP, gap - lift));
    }
    // endregion

    // region Effects
    /** A zigzag of sparks down to the ground; no real lightning, nothing burns. */
    static void flash(Location ufo, double gap) {
        World world = ufo.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location from = ufo.clone();
        double length = Math.min(gap, REACH);
        for (double down = 0; down < length; down += 1.5) {
            Location to = ufo.clone().subtract(0, Math.min(down + 1.5, length), 0);
            to.add(random.nextDouble(-0.7, 0.7), 0, random.nextDouble(-0.7, 0.7));
            Vector step = to.toVector().subtract(from.toVector()).multiply(0.2);
            for (int part = 0; part < 5; part++) {
                world.spawnParticle(Particle.ELECTRIC_SPARK, from.add(step), 2, 0.02, 0.02, 0.02, 0);
            }
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, from, 12, 0.3, 0.1, 0.3, 0.2);
        SoundGroup.BEAMS.around(ufo, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.4f, 1.8f);
    }

    /** Hurts whoever is right below, but nobody in the lobby. */
    static void hurt(Player pilot, Location ufo) {
        if (LobbyGenerator.isLobby(ufo.getWorld())) return;
        for (Entity entity : ufo.getWorld().getNearbyEntities(below(ufo, FLASH_RADIUS, REACH))) {
            if (entity instanceof LivingEntity target
                    && !target.isInvulnerable()
                    && isTarget(pilot, target, ufo, FLASH_RADIUS)) {
                target.damage(FLASH_DAMAGE, pilot);
            }
        }
    }

    private static BoundingBox below(Location ufo, double radius, double depth) {
        return new BoundingBox(
                ufo.getX() - radius,
                ufo.getY() - depth,
                ufo.getZ() - radius,
                ufo.getX() + radius,
                ufo.getY(),
                ufo.getZ() + radius);
    }

    /** @param reach how far down it shines */
    static void glow(Location ufo, double gap, double reach, int tick) {
        World world = ufo.getWorld();
        double length = Math.min(gap, reach);
        for (double down = 0.5; down < length; down += 1) {
            double angle = tick * 0.35 + down;
            double radius = TOP_RADIUS + (RADIUS - TOP_RADIUS) * down / reach;
            Location spot = ufo.clone().add(Math.cos(angle) * radius, -down, Math.sin(angle) * radius);
            world.spawnParticle(Particle.END_ROD, spot, 1, 0, 0, 0, 0);
        }
        if (tick % 10 == 0) SoundGroup.BEAMS.around(ufo, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 1f, 2f);
    }
    // endregion

    // region Pulling
    /** One tick; switched off it does nothing. */
    void tick(Player pilot, Location ufo, double gap, int tick, Cabin cabin) {
        if (this.state == State.OFF) return;
        glow(ufo, gap, this.power.get().reach(), tick);
        Set<UUID> present = new HashSet<>();
        int allowed = Math.max(1, this.animalRoom.getAsInt());
        int kept = 0;
        for (Entity entity : ufo.getWorld()
                .getNearbyEntities(below(ufo, HOLD_RADIUS, this.power.get().reach() + HOLD_RADIUS))) {
            if (!(entity instanceof LivingEntity target) || !isInBeam(pilot, target, ufo)) continue;
            if (!(target instanceof Player)) {
                // Who hangs there already goes first
                boolean isCaught = this.caught.containsKey(target.getUniqueId());
                if ((isCaught ? kept : animals()) >= allowed) continue;
                if (isCaught) kept++;
            }
            hang(target, ufo, tick);
            if (!isAtHatch(target, ufo) || !cabin.takeIn(target)) present.add(target.getUniqueId());
        }
        this.caught.keySet().retainAll(present);
        if (this.state == State.HOLDING) hold();
    }

    /** Whom it has caught may lag behind; only while it pulls it catches more. */
    private boolean isInBeam(Player pilot, LivingEntity target, Location ufo) {
        if (!this.catches.wants(pilot, target)) return false;
        if (this.caught.containsKey(target.getUniqueId())) return isTarget(pilot, target, ufo, HOLD_RADIUS);
        return this.state == State.PULLING
                && size() < this.power.get().targets()
                && ufo.getY() - target.getLocation().getY() <= this.power.get().reach()
                && isTarget(pilot, target, ufo, RADIUS);
    }

    private long animals() {
        return this.caught.values().stream()
                .filter(hanging -> !hanging.isPlayer())
                .count();
    }

    private boolean isAtHatch(LivingEntity target, Location ufo) {
        return this.state == State.PULLING
                && reachesHatch(
                        this.caught.get(target.getUniqueId()).gap(),
                        ufo.getY() - target.getLocation().getY());
    }

    /**
     * @param gap how far below the UFO the beam holds them
     * @param distance how far below it they really are
     */
    static boolean reachesHatch(double gap, double distance) {
        return distance <= (gap <= UFO_GAP ? CLIMBING_GAP : BOARD_GAP);
    }

    /** Whoever is in the beam does not fall, but follows the UFO at their distance. */
    private void hang(LivingEntity target, Location ufo, int tick) {
        Location place = target.getLocation();
        Hanging before = this.caught.get(target.getUniqueId());
        double gap = before == null ? ufo.getY() - place.getY() : before.gap();
        if (this.state == State.PULLING) gap = closer(gap, this.power.get().lift());
        this.caught.put(target.getUniqueId(), new Hanging(gap, target instanceof Player));
        if (before == null || tick % SAFE_FALL_INTERVAL_TICKS == 0) {
            if (target instanceof Player) SafeFall.slow(target);
            else SafeFall.slowAnimal(target);
        }
        if (before == null && target instanceof Player player) this.fallSafely.accept(player);
        target.setFallDistance(0f);
        target.setVelocity(follow(ufo.toVector().subtract(place.toVector()).subtract(new Vector(0, gap, 0))));
    }

    /** Without looking whether it is somebody nobody may take, like the mission leader: they are invulnerable. */
    static boolean isTarget(Player pilot, LivingEntity target, Location ufo, double radius) {
        // Folia: only what this thread may touch
        if (!Bukkit.isOwnedByCurrentRegion(target) || target.isDead()) return false;
        // Riders, seats of vehicles, the mission leader and other NPCs
        if (target.isInsideVehicle() || carriesSomebody(target)) return false;
        if (target instanceof ArmorStand || target instanceof Boss) return false;
        if (target instanceof Player player && !isPlaying(pilot, player)) return false;
        Location place = target.getLocation();
        double dx = place.getX() - ufo.getX();
        double dz = place.getZ() - ufo.getZ();
        return dx * dx + dz * dz <= radius * radius && isOpen(target.getEyeLocation(), ufo);
    }

    /** Not what somebody only wears, like the helmet of the moon cows: displays and stands ride on them as well. */
    static boolean carriesSomebody(LivingEntity target) {
        return target.getPassengers().stream()
                .anyMatch(rider -> rider instanceof LivingEntity && !(rider instanceof ArmorStand));
    }

    private static boolean isPlaying(Player pilot, Player player) {
        return ShipTraffic.isThere(player) && !player.isFlying() && pilot.canSee(player);
    }

    /** Not through a roof. */
    private static boolean isOpen(Location head, Location ufo) {
        double way = ufo.getY() - head.getY();
        if (way <= 0) return true;
        RayTraceResult roof =
                head.getWorld().rayTraceBlocks(head, new Vector(0, 1, 0), way, FluidCollisionMode.NEVER, true);
        return roof == null;
    }
    // endregion
}
