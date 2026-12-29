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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Planet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Small herds of {@link MarsAnimal}s appear near players. Everything that makes them special is saved with the animal, so
 * they stay what they are in a ship and as an item. Without the switch no new ones come.
 */
final class MarsAnimals implements Listener {

    private static final long PERIOD_TICKS = 60 * 20L;

    private static final double MIN_DISTANCE = 20;
    private static final double MAX_DISTANCE = 36;
    private static final double CROWD_RADIUS = 48;
    private static final int REGION_CHUNKS = 4;
    private static final int MIN_HERD = 2;
    private static final int MAX_HERD = 3;
    private static final int HERD_SPREAD = 3;

    /** Its value is {@link MarsAnimal#id}. */
    private static final NamespacedKey KEY = SpaceKeys.of("mars_animal");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final LifeConfig.Animals settings;
    private final Map<MarsAnimal, List<Loot>> tables;
    private final LootLimit loot;
    private final BooleanSupplier enabled;

    MarsAnimals(
            TaskScheduler scheduler,
            Messages messages,
            LifeConfig.Animals settings,
            Map<MarsAnimal, List<Loot>> tables,
            LootLimit loot,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.settings = settings;
        this.tables = tables;
        this.loot = loot;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    if (!this.enabled.getAsBoolean()) return;
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> tryNear(player), null);
                    }
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    static Optional<MarsAnimal> kindOf(Entity entity) {
        return Optional.ofNullable(entity.getPersistentDataContainer().get(KEY, PersistentDataType.STRING))
                .flatMap(MarsAnimal::of);
    }

    // region Appearing
    private void tryNear(Player player) {
        World world = player.getWorld();
        if (Planet.of(world).filter(Planet.MARS::equals).isEmpty()) return;
        if (!Boolean.TRUE.equals(world.getGameRuleValue(GameRules.SPAWN_MOBS))) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextInt(Loot.CERTAIN) >= this.settings.chance()) return;
        Location middle = player.getLocation();
        if (!Bukkit.isOwnedByCurrentRegion(middle, REGION_CHUNKS)) return;
        int near = world.getNearbyEntitiesByType(
                        Animals.class,
                        middle,
                        CROWD_RADIUS,
                        animal -> kindOf(animal).isPresent())
                .size();
        int herd = random.nextInt(MIN_HERD, MAX_HERD + 1);
        if (near + herd > this.settings.maxNearPlayer()) return;
        double angle = random.nextDouble(2 * Math.PI);
        double distance = random.nextDouble(MIN_DISTANCE, MAX_DISTANCE);
        int x = (int) Math.floor(middle.getX() + Math.cos(angle) * distance);
        int z = (int) Math.floor(middle.getZ() + Math.sin(angle) * distance);
        MarsAnimal kind = MarsAnimal.values()[random.nextInt(MarsAnimal.values().length)];
        for (int animal = 0; animal < herd; animal++) {
            int besideX = x + random.nextInt(-HERD_SPREAD, HERD_SPREAD + 1);
            int besideZ = z + random.nextInt(-HERD_SPREAD, HERD_SPREAD + 1);
            Planet.MARS.ground(world, besideX, besideZ).ifPresent(ground -> spawn(kind, ground));
        }
    }

    /** On the region of the place, in any world. */
    Animals spawn(MarsAnimal kind, Location place) {
        return place.getWorld().spawn(place, kind.type(), animal -> make(animal, kind));
    }

    private void make(Animals animal, MarsAnimal kind) {
        animal.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, kind.id());
        animal.customName(this.messages.text(kind.nameKey()));
        kind.dress(animal);
    }
    // endregion

    /** The young are of the same kind, if both parents are. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        MarsAnimal kind = kindOf(event.getMother()).orElse(null);
        if (kind == null || kindOf(event.getFather()).orElse(null) != kind) return;
        if (event.getEntity() instanceof Animals young) make(young, kind);
    }

    /** What it leaves besides the usual. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        MarsAnimal kind = kindOf(event.getEntity()).orElse(null);
        Player killer = event.getEntity().getKiller();
        if (kind == null || killer == null || !(event.getEntity() instanceof Animals animal) || !animal.isAdult()) {
            return;
        }
        if (!this.loot.take(killer.getUniqueId())) return;
        Loot.drop(this.tables.get(kind), event);
    }
}
