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

import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.Residents;
import de.datenente.cyberente.space.town.residents.RoleActions;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/** The ducks of Quakenburg, in a copy of the town in the main world as Folia can make no planets. Nobody is there to see them. */
final class TownResidentChecks {

    /** Far away from everything else in the flat world, in the middle of a chunk. */
    private static final int MIDDLE = 2008;

    private static final int RADIUS = TownBlueprint.RADIUS;

    /** Of the flat world, from its lowest block. */
    private static final int SURFACE = 3;

    /** Of the ducks in the water, from the bottom of its block. */
    private static final double AFLOAT = 0.77;

    private static final long NOON = 6000;
    private static final long MIDNIGHT = 18_000;

    private final SpaceServerTest server;
    private final PaperFoliaTaskScheduler scheduler;
    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final TownBlueprint town = TownBlueprint.create();
    private Location middle;
    private Ducks ducks;

    /** @param scheduler for the ducks; who made it ends it */
    TownResidentChecks(SpaceServerTest server, PaperFoliaTaskScheduler scheduler) {
        this.server = server;
        this.scheduler = scheduler;
    }

    void run() {
        this.server.check("there is a town", this::build);
        RoleActions actions = new RoleActions();
        this.ducks = new Ducks(this.server, this.scheduler, BedrockDuckChecks.VIEWERS, BedrockDuckChecks::hasModels);
        Residents residents =
                new Residents(this.ducks, actions, new DuckSpeech(this.server.texts()), this.enabled::get);
        this.server.getServer().getPluginManager().registerEvents(this.ducks, this.server);
        this.server.getServer().getPluginManager().registerEvents(residents, this.server);
        residents.start();
        this.server.check("all ducks move in, each of them once", () -> {
            residents.moveInto(new TownPlace(this.middle.getWorld().getUID(), floor(), this.town.layout()));
            allAreThere();
        });
        this.server.check("nothing of a duck is saved, and all of it rides on it", this::isWhole);
        this.server.check("ducks walk and swim, and never leave the ground", this::moves);
        this.server.check("a click gets a sentence or what the role does", () -> clicks(actions));
        new BedrockDuckChecks(
                        this.server,
                        this.ducks,
                        new TownPlace(this.middle.getWorld().getUID(), floor(), this.town.layout()))
                .run();
        ChickChecks chicks = new ChickChecks(
                this.server, new TownPlace(this.middle.getWorld().getUID(), floor(), this.town.layout()), this::time);
        chicks.run();
        this.server.check("at night everybody is at home", this::sleeps);
        this.server.check("a duck that was removed comes back", this::comesBack);
        this.server.check("no duck stays when its chunk is unloaded, and none comes twice", this::reloads);
        this.server.check("what an earlier start left behind goes", this::sweeps);
        this.server.check("switched off everybody is gone, the chicks too", () -> {
            chicks.whileSeen(() -> {
                this.enabled.set(false);
                BaseChecks.patiently(() -> marked().isEmpty(), "somebody stays");
            });
            BaseChecks.patiently(() -> marked().isEmpty(), "somebody stays");
            Thread.sleep(2000);
            isTrue(marked().isEmpty(), "somebody comes back");
            this.enabled.set(true);
            allAreThere();
            this.enabled.set(false);
            BaseChecks.patiently(() -> marked().isEmpty(), "somebody stays");
        });
        HandlerList.unregisterAll(this.ducks);
        HandlerList.unregisterAll(residents);
        this.server.check("the town is left", () -> load(false));
    }

    // region Town
    private void build() throws Exception {
        World world = this.server.onServer(() -> {
            World flat = this.server.getServer().getWorlds().getFirst();
            flat.setTime(NOON);
            return flat;
        });
        this.middle = new Location(world, MIDDLE, 0, MIDDLE);
        load(true);
        this.server.at(this.middle, () -> {
            this.middle.setY(world.getMinHeight() + SURFACE);
            clear(world);
            this.town
                    .blocks()
                    .forEach((pos, block) -> this.middle
                            .clone()
                            .add(pos.x(), pos.y(), pos.z())
                            .getBlock()
                            .setBlockData(this.server.getServer().createBlockData(block), false));
            return null;
        });
    }

    /** The world is another one each time, and there may be a village. */
    private void clear(World world) {
        int ground = this.middle.getBlockY();
        for (int x = MIDDLE - RADIUS; x <= MIDDLE + RADIUS; x++) {
            for (int z = MIDDLE - RADIUS; z <= MIDDLE + RADIUS; z++) {
                for (int y = world.getHighestBlockYAt(x, z); y > ground; y--) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
                world.getBlockAt(x, ground, z).setType(Material.GRASS_BLOCK, false);
            }
        }
    }

    private BlockPos floor() {
        return new BlockPos(MIDDLE, this.middle.getBlockY(), MIDDLE);
    }

    private record ChunkPos(int x, int z) {}

    private static Stream<ChunkPos> chunks() {
        int from = (MIDDLE - RADIUS) >> 4;
        int to = (MIDDLE + RADIUS) >> 4;
        return IntStream.rangeClosed(from, to)
                .boxed()
                .flatMap(x -> IntStream.rangeClosed(from, to).mapToObj(z -> new ChunkPos(x, z)));
    }

    private void load(boolean isLoaded) throws Exception {
        World world = this.middle.getWorld();
        this.server.onServer(() -> {
            chunks().forEach(chunk -> world.setChunkForceLoaded(chunk.x(), chunk.z(), isLoaded));
            return null;
        });
        BaseChecks.patiently(
                () -> this.server.onServer(
                        () -> chunks().allMatch(chunk -> world.isChunkLoaded(chunk.x(), chunk.z()) == isLoaded)),
                "the chunks do not follow");
    }
    // endregion

    // region Ducks
    private List<Entity> marked() throws Exception {
        return this.server.at(
                this.middle,
                () -> List.copyOf(this.middle
                        .getWorld()
                        .getNearbyEntities(
                                this.middle,
                                RADIUS,
                                RADIUS,
                                RADIUS,
                                entity -> entity.getPersistentDataContainer().has(Ducks.MARK))));
    }

    /** Those that carry a duck. */
    private List<Chicken> carriers() throws Exception {
        return marked().stream()
                .filter(Chicken.class::isInstance)
                .map(Chicken.class::cast)
                .toList();
    }

    private void allAreThere() throws Exception {
        int all = Townsfolk.values().length;
        BaseChecks.patiently(() -> carriers().size() >= all, "somebody is missing");
        Thread.sleep(2500);
        isTrue(carriers().size() == all, "there are " + carriers().size());
        long markers = List.of(Townsfolk.values()).stream()
                .filter(who -> who.role() != ResidentRole.CITIZEN)
                .count();
        long layers = List.of(Townsfolk.values()).stream()
                .mapToInt(who -> who.look().layers().size())
                .sum();
        int displays = marked().size() - all;
        isTrue(displays == markers + layers, displays + " displays");
    }

    private void isWhole() throws Exception {
        List<Entity> all = marked();
        this.server.at(this.middle, () -> {
            for (Entity part : all) {
                isTrue(!part.isPersistent(), part.getType() + " is saved");
                if (part instanceof ItemDisplay) {
                    Entity carrier = part.getVehicle();
                    isTrue(carrier instanceof Chicken, "a display rides on " + carrier);
                    Vector seat = part.getLocation()
                            .toVector()
                            .subtract(carrier.getLocation().toVector());
                    // As in DuckBody, or the ducks would float
                    isTrue(seat.distance(new Vector(0, 1.4, -0.2)) < 0.02, "a display is at " + seat);
                } else {
                    double height = part.getBoundingBox().getHeight();
                    isTrue(Math.abs(height - 1.4) < 0.01, "the carrier has " + height + " blocks");
                }
            }
            return null;
        });
    }

    private void moves() throws Exception {
        Map<UUID, Vector> start = places();
        long end = System.nanoTime() + 90_000_000_000L;
        int walkers = 0;
        boolean isSwimming = false;
        while (walkers < 6 || !isSwimming) {
            isTrue(System.nanoTime() < end, walkers + " have walked, swimming: " + isSwimming);
            Thread.sleep(200);
            Map<UUID, Vector> now = places();
            walkers = (int) now.entrySet().stream()
                    .filter(duck -> start.containsKey(duck.getKey())
                            && start.get(duck.getKey()).distance(duck.getValue()) > 1)
                    .count();
            for (Vector place : now.values()) isSwimming |= Math.abs(place.getY() - this.middle.getY() - AFLOAT) < 0.02;
            List<String> wrong = describe(this::isMisplaced);
            isTrue(wrong.isEmpty(), wrong.toString());
        }
    }

    /** Inside of something or in the air. */
    private boolean isMisplaced(Entity duck) {
        Location feet = duck.getLocation();
        boolean isInside = feet.clone().add(0, 0.6, 0).getBlock().getType().isOccluding()
                || feet.clone().add(0, 1.3, 0).getBlock().getType().isOccluding();
        boolean isFloating = feet.clone().subtract(0, 0.7, 0).getBlock().isEmpty()
                && feet.getBlock().isEmpty();
        return isInside || isFloating;
    }

    /** Who it is, where, and what is around it from below to above. */
    private List<String> describe(Predicate<Entity> which) throws Exception {
        List<Chicken> ducks = carriers();
        return this.server.at(
                this.middle,
                () -> ducks.stream()
                        .filter(which)
                        .map(duck -> {
                            Location place = duck.getLocation();
                            List<Material> column = IntStream.rangeClosed(-2, 2)
                                    .mapToObj(y -> place.clone()
                                            .add(0, y, 0)
                                            .getBlock()
                                            .getType())
                                    .toList();
                            String name = duck.getPassengers().stream()
                                    .map(Entity::customName)
                                    .filter(Objects::nonNull)
                                    .map(PlainTextComponentSerializer.plainText()::serialize)
                                    .collect(Collectors.joining());
                            Vector from = place.toVector().subtract(this.middle.toVector());
                            return name + " at " + from + ", rides on " + duck.getVehicle() + ", moves "
                                    + duck.getVelocity() + ", blocks " + column;
                        })
                        .toList());
    }

    private Map<UUID, Vector> places() throws Exception {
        List<Chicken> ducks = carriers();
        return this.server.at(this.middle, () -> {
            Map<UUID, Vector> places = new HashMap<>();
            ducks.forEach(
                    duck -> places.put(duck.getUniqueId(), duck.getLocation().toVector()));
            return places;
        });
    }

    private Chicken at(String spot) throws Exception {
        Location place = place(this.town.layout().spot(spot).orElseThrow());
        return carriers().stream()
                .filter(duck -> duck.getLocation().distance(place) < 0.5)
                .findFirst()
                .orElseThrow(() -> new AssertionError("nobody is at " + spot));
    }

    private Location place(Spot spot) {
        BlockPos feet = spot.feet();
        return this.middle.clone().add(feet.x() + 0.5, feet.y(), feet.z() + 0.5);
    }

    private void clicks(RoleActions actions) throws Exception {
        List<String> said = new CopyOnWriteArrayList<>();
        Player player = player(said);
        click(player, at("hall"));
        isTrue(said.size() == 1 && said.getFirst().startsWith("Bürgermeisterin Mathilde: "), "said " + said);
        AtomicInteger missions = new AtomicInteger();
        actions.set(ResidentRole.MISSIONS, visitor -> missions.incrementAndGet());
        click(player, at("hall"));
        isTrue(missions.get() == 1 && said.size() == 1, missions + " missions, said " + said);
    }

    private void click(Player player, Entity duck) throws Exception {
        boolean isCancelled = this.server.at(this.middle, () -> {
            PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, duck, EquipmentSlot.HAND);
            // The other listeners want a complete player
            this.ducks.onInteract(event);
            return event.isCancelled();
        });
        isTrue(isCancelled, "the click does something to the chicken");
    }

    /** Only as much of a player as the ducks need for a talk. */
    private Player player(List<String> said) {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (self, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getLocation" -> this.middle.clone();
                    case "sendMessage" -> {
                        said.add(PlainTextComponentSerializer.plainText().serialize((Component) args[0]));
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private void sleeps() throws Exception {
        time(MIDNIGHT);
        long citizens = Stream.of(Townsfolk.values())
                .filter(who -> who.role() == ResidentRole.CITIZEN)
                .count();
        List<Vector> doors = this.town.layout().spots(Kind.DOOR).stream()
                .map(door -> place(door).toVector())
                .toList();
        long end = System.nanoTime() + 120_000_000_000L;
        while (atHome(doors) != citizens) {
            if (System.nanoTime() > end) {
                throw new AssertionError(
                        atHome(doors) + " are at home: " + describe(duck -> !isAt(doors, duck.getLocation())));
            }
            Thread.sleep(200);
        }
        time(NOON);
    }

    private long atHome(List<Vector> doors) throws Exception {
        List<Vector> ducks = List.copyOf(places().values());
        return doors.stream()
                .filter(door -> ducks.stream().anyMatch(duck -> duck.distance(door) < 0.1))
                .count();
    }

    private static boolean isAt(List<Vector> doors, Location duck) {
        return doors.stream().anyMatch(door -> door.distance(duck.toVector()) < 0.1);
    }

    void time(long time) throws Exception {
        this.server.onServer(() -> {
            // No monsters for the players of other checks
            this.middle.getWorld().setSpawnFlags(false, true);
            this.middle.getWorld().setTime(time);
            return null;
        });
    }

    private void comesBack() throws Exception {
        Chicken mayor = at("hall");
        Chicken inventor = at("workshop");
        Entity display =
                this.server.at(this.middle, () -> inventor.getPassengers().getFirst());
        this.server.at(this.middle, () -> {
            mayor.remove();
            display.remove();
            return null;
        });
        BaseChecks.patiently(() -> !carriers().contains(mayor), "the duck is still there");
        allAreThere();
        at("hall");
        at("workshop");
    }

    private void reloads() throws Exception {
        List<Chicken> before = carriers();
        load(false);
        BaseChecks.patiently(() -> before.stream().allMatch(Entity::isDead), "the ducks are not unloaded");
        load(true);
        allAreThere();
        List<Chicken> after = carriers();
        isTrue(after.stream().noneMatch(before::contains), "somebody was saved");
    }

    private void sweeps() throws Exception {
        Pig old = this.server.at(
                this.middle,
                () -> this.middle
                        .getWorld()
                        .spawn(
                                place(this.town.layout().spot("tour_hall").orElseThrow()),
                                Pig.class,
                                pig -> pig.getPersistentDataContainer()
                                        .set(Ducks.MARK, PersistentDataType.STRING, "before")));
        BaseChecks.patiently(() -> this.server.at(this.middle, () -> !old.isValid()), "it stays");
    }
    // endregion
}
