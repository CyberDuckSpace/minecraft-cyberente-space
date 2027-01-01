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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.items.ExtraRegistry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.meteor.MeteorShowers;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** What lives on the planets: monsters and animals of Mars, animals of Verdania, monsters and showers of meteoroids on the moon. */
public final class LifeModule {

    /** Around the place of a mission are only its own opponents (blocks). */
    private static final double MISSION_DISTANCE = 72;

    /** What the module needs from the rest of the plugin. */
    public record Services(
            Plugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationZone zone,
            HitRules rules,
            MissionBoard missions) {}

    public LifeModule(Services services, LifeConfig config, Meteoroids meteoroids) {
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        Features features = services.features();
        LootLimit loot = new LootLimit(config.lootPerHour(), System::currentTimeMillis);

        BooleanSupplier onMars = features.when(Feature.MARS_MONSTERS);
        BooleanSupplier onMoon = features.when(Feature.MOON_MONSTERS);
        BooleanSupplier isHostile = () -> onMars.getAsBoolean() || onMoon.getAsBoolean();
        // Somebody can also call them to another world
        Predicate<World> hasMonsters = world -> (switch (Planet.of(world).orElse(null)) {
                    case MARS -> onMars;
                    case MOON -> onMoon;
                    case null, default -> isHostile;
                })
                .getAsBoolean();
        RoamingMonsters monsters = new RoamingMonsters(
                scheduler,
                messages,
                config,
                loot,
                new Prey(services.zone()),
                services.rules(),
                new LaserBolts(services.plugin(), scheduler, services.core().getBedrockPacks()),
                hasMonsters);
        MonsterSpawner spawner = new MonsterSpawner(
                scheduler,
                messages,
                config.monsters(),
                monsters,
                services.zone(),
                (player, place) -> isMission(services.missions(), player, place),
                hasMonsters);
        spawner.start();

        BooleanSupplier hasAnimals = features.when(Feature.MARS_ANIMALS);
        PlanetAnimals marsAnimals = new PlanetAnimals(
                List.of(MarsAnimal.values()),
                scheduler,
                messages,
                config.animals(),
                config.animalLoot(),
                loot,
                hasAnimals);
        marsAnimals.start();
        BooleanSupplier hasRareAnimals = features.when(Feature.VERDANIA_ANIMALS);
        PlanetAnimals verdaniaAnimals = new PlanetAnimals(
                List.of(VerdaniaAnimal.values()),
                scheduler,
                messages,
                config.verdania(),
                config.verdaniaLoot(),
                loot,
                hasRareAnimals);
        verdaniaAnimals.start();
        AnimalLooks looks = new AnimalLooks(new AnimalLook.Services(
                services.plugin(),
                scheduler,
                services.core().getBedrockPlayers(),
                services.core().getResourcePackPlayers()::hasPack));

        BooleanSupplier isStormy = features.when(Feature.METEOR_SHOWERS);
        MeteorShowers showers = new MeteorShowers(scheduler, messages, meteoroids, config.showers(), isStormy);
        showers.start();

        MoonMonsters moon = new MoonMonsters(config.moonMonstersNear(), onMoon);
        for (Listener listener : List.of(monsters, marsAnimals, verdaniaAnimals, looks, moon)) {
            services.plugin().getServer().getPluginManager().registerEvents(listener, services.plugin());
        }

        ExtraRegistry<Consumer<Location>> summonables = services.core().getSummonables();
        for (MonsterKind kind : MonsterKind.values()) {
            summonables.add(kind.id(), isHostile, place -> monsters.spawn(kind, place));
        }
        for (MarsAnimal animal : MarsAnimal.values()) {
            summonables.add(animal.id(), hasAnimals, place -> animal.spawn(place, messages));
        }
        for (VerdaniaAnimal animal : VerdaniaAnimal.values()) {
            summonables.add(animal.id(), hasRareAnimals, place -> animal.spawn(place, messages));
        }
        summonables.add("meteor_shower", isStormy, place -> scheduler.runGlobal(() -> showers.begin(place.getWorld())));
    }

    private static boolean isMission(MissionBoard missions, Player player, Location place) {
        return missions.tracked(player.getUniqueId())
                .flatMap(assignment -> assignment.place(place.getWorld()))
                .filter(goal -> place.getWorld().equals(goal.getWorld()))
                .filter(goal -> Math.hypot(goal.getX() - place.getX(), goal.getZ() - place.getZ()) < MISSION_DISTANCE)
                .isPresent();
    }
}
