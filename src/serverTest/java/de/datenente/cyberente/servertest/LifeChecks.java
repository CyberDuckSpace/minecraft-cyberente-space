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
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.life.MarsAnimal;
import de.datenente.cyberente.space.life.MonsterKind;
import de.datenente.cyberente.space.life.PlanetAnimal;
import de.datenente.cyberente.space.life.PlanetMonsters;
import de.datenente.cyberente.space.life.VerdaniaAnimal;
import io.papermc.paper.entity.EntitySerializationFlag;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Monsters and animals of moon and Mars as far as they need no player. */
final class LifeChecks {

    /** On the moon it is on the night side. */
    private static final int FAR = 3000;

    private static final int DAY_SIDE = 4000;

    private final SpaceServerTest server;

    LifeChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** Before Mars is switched on, although its monsters and animals are. */
    void withoutMars() {
        this.server.check("nothing of Mars can be called while it is off", () -> {
            isTrue(find("raider").isEmpty() && find("rust_sheep").isEmpty(), "it can");
            for (Feature feature : List.of(Feature.MARS_MONSTERS, Feature.MARS_ANIMALS)) {
                this.server.space("enable " + feature.word());
                eventually(
                        () -> SpaceServerTest.config().contains("\"" + feature.id() + "\": true"),
                        feature.id() + " stays off");
            }
            isTrue(find("raider").isEmpty() && find("rust_sheep").isEmpty(), "it can without Mars");
            for (Feature feature : List.of(Feature.MARS_MONSTERS, Feature.MARS_ANIMALS)) {
                this.server.space("disable " + feature.word());
            }
        });
    }

    /** Moon and Mars are on. */
    void worlds(String moon, String mars) {
        this.server.check("monsters of Mars appear, are marked and go without players", () -> monsters(mars));
        this.server.check("animals of Mars stay what they are in a ship", () -> animals(mars));
        this.server.check("a moon cow wears a suit", () -> suit(moon));
        this.server.check("monsters appear by themselves only on the night side of the moon", () -> sides(moon));
    }

    /** After the checks of the planets: switching Verdania on makes its world. */
    void verdania(String mars) {
        this.server.check("animals of Verdania stay what they are and keep their glow", () -> rare(mars));
    }

    private static Optional<Consumer<Location>> find(String id) {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getSummonables().find(id);
    }

    /** A place far away from everything built, in a chunk that ticks. */
    private Location place(String name) throws Exception {
        return place(name, FAR);
    }

    private Location place(String name, int x) throws Exception {
        World world = Objects.requireNonNull(this.server.onServer(() -> SpaceServerTest.world(name)));
        this.server.onServer(() -> {
            world.setChunkForceLoaded(x >> 4, FAR >> 4, true);
            return null;
        });
        return this.server.at(
                new Location(world, x + 8, 0, FAR + 8),
                () -> world.getHighestBlockAt(x + 8, FAR + 8).getLocation().add(0.5, 1, 0.5));
    }

    private void leave(Location place) throws Exception {
        this.server.onServer(() -> {
            place.getWorld().setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, false);
            return null;
        });
    }

    private <T extends Entity> List<T> near(Location place, Class<T> type) throws Exception {
        return this.server.at(place, () -> List.copyOf(place.getWorld().getNearbyEntitiesByType(type, place, 8)));
    }

    private void monsters(String mars) throws Exception {
        this.server.space("enable " + Feature.MARS_MONSTERS.word());
        eventually(() -> find("raider").isPresent(), "still off");
        Location place = place(mars);
        for (MonsterKind kind : MonsterKind.values()) {
            List<Mob> found = this.server.at(place, () -> {
                find(kind.id()).orElseThrow().accept(place);
                return place.getWorld().getNearbyEntitiesByType(Mob.class, place, 4, PlanetMonsters::isOne).stream()
                        .toList();
            });
            isTrue(found.size() == 1, kind + ": " + found);
            Mob mob = found.getFirst();
            this.server.at(place, () -> {
                isTrue(!mob.isPersistent(), kind + " is saved");
                isTrue(mob.customName() != null, kind + " has no name");
                return null;
            });
            // Nobody is near
            eventually(() -> this.server.at(place, () -> !mob.isValid()), kind + " stays");
        }
        this.server.space("disable " + Feature.MARS_MONSTERS.word());
        leave(place);
    }

    private void animals(String mars) throws Exception {
        this.server.space("enable " + Feature.MARS_ANIMALS.word());
        eventually(() -> find("rust_sheep").isPresent(), "still off");
        Location place = place(mars);
        for (MarsAnimal kind : MarsAnimal.values()) stays(kind, place);
        this.server.space("disable " + Feature.MARS_ANIMALS.word());
        leave(place);
    }

    /** Somebody may call them to another world. */
    private void rare(String world) throws Exception {
        this.server.space("enable verdania");
        this.server.space("enable " + Feature.VERDANIA_ANIMALS.word());
        eventually(() -> find("glow_panda").isPresent(), "still off");
        Location place = place(world);
        for (VerdaniaAnimal kind : VerdaniaAnimal.values()) {
            stays(kind, place);
            this.server.at(place, () -> {
                find(kind.id()).orElseThrow().accept(place);
                return null;
            });
            eventually(() -> !near(place, ItemDisplay.class).isEmpty(), kind + " does not glow");
            this.server.at(place, () -> {
                place.getWorld()
                        .getNearbyEntitiesByType(Animals.class, place, 8)
                        .forEach(Entity::remove);
                return null;
            });
            eventually(() -> near(place, ItemDisplay.class).isEmpty(), "the glow of " + kind + " stays behind");
        }
        this.server.space("disable " + Feature.VERDANIA_ANIMALS.word());
        this.server.space("disable verdania");
        leave(place);
    }

    private void stays(PlanetAnimal kind, Location place) throws Exception {
        NamespacedKey key = PlanetAnimal.key(kind.home());
        this.server.at(place, () -> {
            find(kind.id()).orElseThrow().accept(place);
            Animals animal = place.getWorld().getNearbyEntitiesByType(Animals.class, place, 4).stream()
                    .findFirst()
                    .orElseThrow();
            double scale = animal.getAttribute(Attribute.SCALE).getBaseValue();
            // As AnimalItems does it
            byte[] picture = Bukkit.getUnsafe().serializeEntity(animal, EntitySerializationFlag.FORCE);
            animal.remove();
            Entity again = Bukkit.getUnsafe().deserializeEntity(picture, place.getWorld(), false);
            isTrue(again.spawnAt(place, SpawnReason.CUSTOM), kind + " does not come back");
            isTrue(
                    kind.id().equals(again.getPersistentDataContainer().get(key, PersistentDataType.STRING)),
                    kind + " lost its mark");
            isTrue(again.customName() != null, kind + " lost its name");
            isTrue(((Animals) again).getAttribute(Attribute.SCALE).getBaseValue() == scale, kind + " lost its size");
            again.remove();
            return null;
        });
    }

    private void suit(String moon) throws Exception {
        this.server.space("enable cows");
        eventually(() -> find("moon_cow").isPresent(), "still off");
        Location place = place(moon);
        Cow cow = this.server.at(place, () -> {
            find("moon_cow").orElseThrow().accept(place);
            return place.getWorld().getNearbyEntitiesByType(Cow.class, place, 4).stream()
                    .findFirst()
                    .orElseThrow();
        });
        isTrue(
                this.server.at(
                        place,
                        () -> cow.getPassengers().stream()
                                .anyMatch(rider -> rider instanceof ItemDisplay coat
                                        && coat.getItemStack().getType() == Material.WHITE_CONCRETE)),
                "no coat");
        this.server.at(place, () -> {
            cow.remove();
            return null;
        });
        eventually(() -> near(place, ItemDisplay.class).isEmpty(), "the coat stays behind");
        leave(place);
    }

    private void sides(String moon) throws Exception {
        this.server.space("enable " + Feature.MOON_MONSTERS.word());
        Location night = place(moon);
        Location day = place(moon, DAY_SIDE);
        this.server.at(day, () -> {
            isTrue(!isThere(day, SpawnReason.NATURAL), "a creeper by day");
            isTrue(isThere(day, SpawnReason.CUSTOM), "called ones are not touched");
            return null;
        });
        this.server.at(night, () -> {
            isTrue(isThere(night, SpawnReason.NATURAL), "no creeper at night");
            Zombie zombie = night.getWorld().spawn(night, Zombie.class, SpawnReason.NATURAL);
            isTrue(zombie.isValid() && zombie.getHealth() >= 20, "not as strong as usual: " + zombie.getHealth());
            for (int i = 0; i < 5; i++) night.getWorld().spawn(night, Zombie.class, SpawnReason.NATURAL);
            isTrue(!isThere(night, SpawnReason.NATURAL), "a crowd");
            night.getWorld().getNearbyEntitiesByType(Monster.class, night, 8).forEach(Entity::remove);
            return null;
        });
        this.server.space("disable " + Feature.MOON_MONSTERS.word());
        leave(night);
        leave(day);
    }

    private static boolean isThere(Location place, SpawnReason reason) {
        Creeper creeper = place.getWorld().spawn(place, Creeper.class, reason);
        boolean isValid = creeper.isValid();
        creeper.remove();
        return isValid;
    }
}
