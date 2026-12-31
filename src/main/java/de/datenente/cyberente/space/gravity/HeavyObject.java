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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.upgrades.GravityPower;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Something heavy in the world. It floats in front of those who hold it with a {@link GravityLaser}, slower the heavier it
 * is, and sinks to the ground when nobody does. It goes through no walls, stays out of protected places and changes no
 * blocks. It is not saved: its {@link HeavyOwner} makes another one if it is still needed.
 *
 * <p>Runs on the scheduler of its box (Folia: the region that owns it; who holds it is in the same one, or it lets go).
 */
public final class HeavyObject implements Held {

    static final int CHECK_TICKS = 20;

    /** Blocks per tick, however strong the lasers are: a longer step could skip a wall. */
    static final double MAX_SPEED = 1;

    /** Between the player and its edge. */
    static final double MIN_SPACE = 2.5;

    /** For the box at walls and floors: it may touch them. */
    private static final double GAP = 0.02;

    /** One step away from the player (blocks). */
    private static final double NUDGE = 1;

    private static final int BAR_TICKS = 10;
    private static final int DUST_TICKS = 4;

    /** @param turn how it was turned when the laser took it, compared with the player */
    private record Grip(double distance, float turn, GravityBeam beam) {

        Grip at(double newDistance) {
            return new Grip(newDistance, this.turn, this.beam);
        }
    }

    private final HeavyObjects objects;
    private final HeavyKind kind;
    private final HeavyOwner owner;
    private final World world;
    private final HeavyBody body;

    /** In the order they came; it turns with the first one. */
    private final Map<UUID, Grip> grips = new LinkedHashMap<>();

    private Vector foot;
    private float yaw;
    private boolean resting;
    private boolean moved;
    private @Nullable UUID lastHolder;
    private TaskHandle task = TaskHandle.NONE;
    private int ticks;
    private volatile boolean removed;

    /** Where the beam of a ship wants it in this tick. */
    private @Nullable Tow tow;

    /** @param speed blocks per tick */
    private record Tow(Vector target, double speed) {}

    HeavyObject(HeavyObjects objects, HeavyKind kind, HeavyOwner owner, Location place) {
        this.objects = objects;
        this.kind = kind;
        this.owner = owner;
        this.world = place.getWorld();
        this.foot = place.toVector();
        this.yaw = place.getYaw();
        this.body = objects.body(location(), kind);
    }

    /** @return false if another plugin did not let it spawn */
    boolean start() {
        TaskHandle handle =
                this.objects.services().scheduler().runOnTimer(this.body.box(), ignored -> tick(), null, 1L, 1L);
        if (handle != null) this.task = handle;
        return handle != null && this.body.isComplete();
    }

    // region Asking
    public HeavyKind kind() {
        return this.kind;
    }

    /** What its owner can schedule on. */
    public Entity anchor() {
        return this.body.box();
    }

    /** The middle of its bottom. */
    public Location location() {
        return new Location(this.world, this.foot.getX(), this.foot.getY(), this.foot.getZ(), this.yaw, 0f);
    }

    private Location middle() {
        return location().add(0, this.kind.height() / 2, 0);
    }

    public boolean isHeld() {
        return !this.grips.isEmpty();
    }

    /** It lies on something and nobody holds it. */
    public boolean isResting() {
        return this.resting && !isHeld();
    }

    public boolean isRemoved() {
        return this.removed;
    }

    /** Who holds it right now. */
    public List<Player> holders() {
        return this.grips.keySet().stream()
                .map(Bukkit::getPlayer)
                .filter(player -> player != null)
                .toList();
    }

    /** Who has put it down. */
    public Optional<UUID> lastHolder() {
        return Optional.ofNullable(this.lastHolder);
    }

    HeavyOwner owner() {
        return this.owner;
    }
    // endregion

    // region Holding
    @Override
    public boolean isHere() {
        return Bukkit.isOwnedByCurrentRegion(anchor());
    }

    /** On its region, close to the player. */
    void grab(Player player) {
        if (this.removed || this.grips.containsKey(player.getUniqueId())) return;
        Location eye = player.getEyeLocation();
        double distance = limit(eye.distance(middle()), power(player));
        GravityBeam beam =
                new GravityBeam(middle(), eye, this.objects.services().folia());
        this.grips.put(player.getUniqueId(), new Grip(distance, this.yaw - eye.getYaw(), beam));
        this.objects.services().hands().take(player.getUniqueId(), this);
        this.resting = false;
        this.world.playSound(middle(), Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.7f);
        tellStatus();
    }

    @Override
    public void release(UUID player) {
        Grip grip = this.grips.remove(player);
        if (grip == null) return;
        grip.beam().remove();
        this.objects.services().hands().drop(player, this);
        this.lastHolder = player;
        this.world.playSound(middle(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.7f);
    }

    @Override
    public void push(UUID player, double blocks) {
        this.grips.computeIfPresent(player, (id, grip) -> grip.at(limit(grip.distance() + blocks, power(id))));
        tellStatus();
    }

    /** Nothing a mission needs is lost: it only gets a gentle push and stays in the beam. */
    @Override
    public void fling(UUID player) {
        push(player, NUDGE);
    }

    /** One button: it lets go, and while sneaking it moves one step on, from the end back to the start. */
    @Override
    public void tap(UUID player, boolean isSneaking) {
        if (isSneaking) pushAround(player);
        else release(player);
    }

    private void pushAround(UUID player) {
        GravityPower power = power(player);
        this.grips.computeIfPresent(
                player,
                (id, grip) -> grip.at(limit(grip.distance() >= power.hold() ? 0 : grip.distance() + 2 * NUDGE, power)));
        tellStatus();
    }

    private double limit(double distance, GravityPower power) {
        return Math.clamp(distance, this.kind.width() / 2 + MIN_SPACE, power.hold());
    }

    private GravityPower power(Player player) {
        return this.objects.services().hands().power(player);
    }

    private GravityPower power(UUID holder) {
        Player player = Bukkit.getPlayer(holder);
        return player == null ? GravityPower.USUAL : power(player);
    }

    /** Offline, dead, in another world, too far away, without the laser in the hand or without the mission. */
    private boolean canHold(@Nullable Player player) {
        if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) return false;
        double breaking = power(player).breaking();
        return !player.isDead()
                && player.getWorld().equals(this.world)
                && !player.isInsideVehicle()
                && player.getEyeLocation().distanceSquared(middle()) <= breaking * breaking
                && this.objects.services().hands().canHold(player)
                && (this.ticks % CHECK_TICKS != 0 || this.owner.mayMove(player));
    }
    // endregion

    // region Moving
    private void tick() {
        if (this.removed) return;
        this.ticks++;
        for (UUID holder : List.copyOf(this.grips.keySet())) {
            if (!canHold(Bukkit.getPlayer(holder))) release(holder);
        }
        if (isHeld()) follow();
        else if (this.tow != null) followTow();
        else if (!this.resting) sink();
        if (this.ticks % HeavyBody.MOVE_TICKS == 0) show();
        if (this.ticks % CHECK_TICKS != 0) return;
        holders().forEach(player -> this.objects.services().hands().drain(player, CHECK_TICKS));
        if (!this.body.isComplete()) {
            leave();
            return;
        }
        this.body.showToPlayers();
        // The ground can be dug away
        if (!isHeld() && this.resting) this.resting = !isFree(this.foot.clone().subtract(new Vector(0, 0.1, 0)));
        if (this.objects.isEnabled() || this.owner.staysWithoutLaser()) this.owner.check(this);
        else leave();
    }

    /** To the middle of where the holders look. */
    private void follow() {
        Vector target = new Vector();
        boolean first = true;
        double lasers = 0;
        double speed = 0;
        for (Map.Entry<UUID, Grip> entry : this.grips.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) continue;
            Location eye = player.getEyeLocation();
            GravityPower power = power(player);
            lasers += power.lasers();
            // A weaker one never slows down the others
            speed = Math.max(speed, power.speed());
            double distance = limit(entry.getValue().distance(), power);
            target.add(eye.getDirection().multiply(distance).add(eye.toVector()));
            if (first) turn(eye.getYaw() + entry.getValue().turn());
            first = false;
        }
        target.multiply(1.0 / this.grips.size()).subtract(new Vector(0, this.kind.height() / 2, 0));
        double step = Math.min(this.kind.speed(lasers) * speed, MAX_SPEED);
        go(HeavyMotion.towards(this.foot, target, step, this::isFree));
        if (this.ticks % BAR_TICKS == 0) tellStatus();
    }

    private void followTow() {
        Tow now = this.tow;
        this.tow = null;
        this.resting = false;
        go(HeavyMotion.towards(this.foot, now.target(), now.speed(), this::isFree));
    }

    /**
     * The beam of a ship pulls it for one tick; without the next call it sinks. Whoever holds it with a laser is stronger. On
     * its region.
     *
     * @param target where the middle of its bottom should be
     * @param speed blocks per tick
     * @param pilot who will have put it down
     */
    public void tow(Location target, double speed, UUID pilot) {
        if (this.removed || isHeld()) return;
        this.lastHolder = pilot;
        this.tow = new Tow(target.toVector(), speed);
    }

    private void turn(float newYaw) {
        if (newYaw != this.yaw) this.moved = true;
        this.yaw = newYaw;
    }

    private void sink() {
        Vector lower = HeavyMotion.sink(this.foot, this::isFree);
        if (lower == this.foot) {
            this.resting = true;
            Location place = location();
            this.world.playSound(place, Sound.BLOCK_NETHERITE_BLOCK_FALL, SoundCategory.BLOCKS, 1f, 0.7f);
            this.world.spawnParticle(
                    Particle.POOF, place, 12, this.kind.width() / 3, 0.05, this.kind.width() / 3, 0.02);
        }
        go(lower);
    }

    private void go(Vector next) {
        if (next == this.foot) return;
        this.foot = next;
        this.moved = true;
    }

    /** Whether it fits there: nothing solid and nothing another region has to say. */
    private boolean isFree(Vector place) {
        return this.objects.isFree(this.world, place, this.kind);
    }

    static BoundingBox box(Vector foot, HeavyKind kind) {
        double half = kind.width() / 2 - GAP;
        return new BoundingBox(
                foot.getX() - half,
                foot.getY() + GAP / 2,
                foot.getZ() - half,
                foot.getX() + half,
                foot.getY() + kind.height() - GAP,
                foot.getZ() + half);
    }

    private void show() {
        if (this.moved) this.body.moveTo(location());
        this.moved = false;
        if (!isHeld()) return;
        Location middle = middle();
        List<Player> bedrock = this.ticks % DUST_TICKS == 0 ? this.body.bedrockViewers() : List.of();
        this.grips.forEach((uuid, grip) -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) return;
            Location eye = player.getEyeLocation();
            grip.beam().show(middle, eye);
            GravityBeam.dust(middle, eye, bedrock);
        });
    }

    private void tellStatus() {
        List<Player> holders = holders();
        double lasers =
                holders.stream().mapToDouble(player -> power(player).lasers()).sum();
        for (Player player : holders) {
            double distance = this.grips.get(player.getUniqueId()).distance();
            this.objects.tellStatus(player, this.kind, distance, lasers);
        }
    }
    // endregion

    // region Leaving
    /** It disappears for good. On its region. */
    public void leave() {
        if (this.removed) return;
        Location middle = middle();
        this.world.spawnParticle(Particle.END_ROD, middle, 40, 0.6, 0.6, 0.6, 0.05);
        this.world.playSound(middle, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.NEUTRAL, 1f, 0.8f);
        vanish();
    }

    /** The same without a sign. On its region. */
    public void vanish() {
        gone();
        this.body.remove();
    }

    /** It is removed or unloaded already. On its region. */
    void gone() {
        if (this.removed) return;
        this.removed = true;
        this.task.cancel();
        for (Map.Entry<UUID, Grip> grip : new ArrayList<>(this.grips.entrySet())) {
            grip.getValue().beam().remove();
            this.objects.services().hands().drop(grip.getKey(), this);
        }
        this.objects.forget(this);
        this.owner.gone(this);
    }

    /** The block it lies on or floats above. */
    public Block ground() {
        return location().subtract(0, 0.5, 0).getBlock();
    }
    // endregion
}
