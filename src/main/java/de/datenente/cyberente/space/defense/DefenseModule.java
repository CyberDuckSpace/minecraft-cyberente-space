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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.Rockets;
import de.datenente.cyberente.space.defense.Turret.Orders;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.laser.LaserGunner;
import de.datenente.cyberente.space.moon.laser.LaserHead;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Makes the lasers against meteoroids shoot at more: those of the stations at monsters and on the moon at rockets, those of
 * players at what the owner chooses (User, 2027-01-01).
 */
public final class DefenseModule implements LaserGunner {

    /** Of a laser of a player (blocks). */
    public static final int RANGE = 32;

    /** From the tower of a station to the far end of its zone. */
    private static final double STATION_RANGE = 96;

    /** Blocks further than the zone, where the guards begin. */
    private static final int BEYOND = 12;

    private static final int[] AROUND = {0, -BEYOND, BEYOND};

    /**
     * What it needs.
     *
     * @param isProtected a block in a protected zone; from any thread
     * @param partyOf the party of a player
     * @param perPlayer lasers for each player
     */
    public record Services(
            TaskScheduler scheduler,
            Messages messages,
            Menus menus,
            HitRules rules,
            LaserBolts bolts,
            Rockets rockets,
            Predicate<Block> isProtected,
            Function<UUID, Optional<Party>> partyOf,
            Predicate<Player> isVanished,
            BooleanSupplier enabled,
            LaserBattery battery,
            int perPlayer) {}

    private final Services services;
    private final List<TargetKind> kinds = new CopyOnWriteArrayList<>();
    private final LaserOwners owners;
    private final DefenseListener listener;
    private final DefenseMenu menu;

    public DefenseModule(Services services, LaserItem item) {
        this.services = services;
        // Rockets first: there is no second chance
        add(new RocketTargets(services.rockets(), services.scheduler(), services.partyOf()));
        add(new MonsterTargets(services.rules(), services.bolts()));
        add(new PlayerTargets(services.rules(), services.bolts(), services.partyOf(), services.isVanished()));
        this.owners = new LaserOwners(services.scheduler());
        this.listener = new DefenseListener(
                services.messages(),
                item,
                this.owners,
                services.battery(),
                services.enabled(),
                this::usualTargets,
                services.perPlayer());
        this.menu = new DefenseMenu(
                services.menus(), services.messages(), this.kinds, services.battery(), this.listener::charge);
    }

    /** One more kind of targets for all lasers. */
    public void add(TargetKind kind) {
        this.kinds.add(kind);
    }

    /** @param lasers all there are; from now on they shoot */
    public void start(MoonLasers lasers) {
        this.owners.start();
        lasers.arm(this);
    }

    public List<Listener> listeners() {
        return List.of(this.owners, this.listener);
    }

    private Set<String> usualTargets() {
        return this.kinds.stream()
                .filter(TargetKind::isUsual)
                .map(TargetKind::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    // region For the lasers
    @Override
    public boolean worksIn(World world) {
        return this.services.enabled().getAsBoolean() && Planet.of(world).isPresent();
    }

    @Override
    public Runnable watch(Block block, LaserHead head, BooleanSupplier isReady) {
        head.nameBody(this.services.messages().text("laser.item.name"));
        return new Turret(head, () -> {
            if (!worksIn(block.getWorld()) || !isReady.getAsBoolean()) return Optional.empty();
            return LaserData.of(block)
                    .map(laser -> ownOrders(block, head, laser))
                    .orElseGet(() -> stationOrders(block, head));
        });
    }

    private Optional<Orders> ownOrders(Block block, LaserHead head, LaserData laser) {
        if (this.services.battery().isEmpty(laser)) return Optional.empty();
        LaserPost post = new LaserPost(
                head.middle(),
                head.body(),
                laser.owner(),
                RANGE,
                place -> !this.services.isProtected().test(place.getBlock()));
        return Optional.of(new Orders(
                post,
                this.kinds.stream()
                        .filter(kind -> laser.targets().contains(kind.id()))
                        .toList(),
                () -> LaserData.of(block)
                        .ifPresent(now -> this.services.battery().used(now).save(block))));
    }

    /** One that belongs to nobody and stands in a zone. Others from before only shoot at meteoroids. */
    private Optional<Orders> stationOrders(Block block, LaserHead head) {
        if (!this.services.isProtected().test(block)) return Optional.empty();
        World world = block.getWorld();
        LaserPost post = new LaserPost(head.middle(), head.body(), null, STATION_RANGE, this::isAtZone);
        return Optional.of(new Orders(
                post,
                this.kinds.stream().filter(kind -> kind.isForStations(world)).toList(),
                () -> {}));
    }

    private boolean isAtZone(Location place) {
        for (int dx : AROUND) {
            for (int dz : AROUND) {
                Block block =
                        place.getWorld().getBlockAt(place.getBlockX() + dx, place.getBlockY(), place.getBlockZ() + dz);
                if (this.services.isProtected().test(block)) return true;
            }
        }
        return false;
    }

    @Override
    public boolean open(Player player, Block block, Component status, Runnable showRange) {
        LaserData laser = LaserData.of(block).orElse(null);
        if (laser == null || !worksIn(block.getWorld())) return false;
        if (!laser.owner().equals(player.getUniqueId())) {
            this.services.messages().send(player, "defense.not-yours");
            return true;
        }
        this.menu.open(player, block, status, showRange);
        return true;
    }

    @Override
    public int rangeOf(Block block) {
        return LaserData.of(block).isPresent() && worksIn(block.getWorld()) ? RANGE : MoonLasers.RANGE;
    }

    @Override
    public void pack(Block block, ItemStack item) {
        LaserData.of(block).ifPresent(laser -> laser.saveShots(item));
    }
    // endregion
}
