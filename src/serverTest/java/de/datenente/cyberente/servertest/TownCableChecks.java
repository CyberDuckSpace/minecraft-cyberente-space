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
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.cable.CableCars;
import de.datenente.cyberente.space.town.cable.CableStation;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * The cable car over a copy of the pond in the main world, as Folia can make no planets.
 * Nobody is there, see {@link TownRideChecks} for players.
 */
final class TownCableChecks {

    /** Far away from everything else in the flat world, in the middle of a chunk. */
    private static final int X = 2008;

    private static final int Z = -1992;

    /** Of the pond and the stations. */
    private static final int LENGTH = 24;

    private static final int WIDTH = 14;

    private static final int HEIGHT = 15;

    /** Of the flat world, from its lowest block. */
    private static final int SURFACE = 3;

    /** The name of the player who counts as one on Bedrock. */
    static final String ON_BEDROCK = "CableBedrock";

    /** The gondola waits so far from the middle of the town, at this height. */
    static final double WEST = -15.5;

    static final double EAST = 16.5;
    static final double FLOOR = 9;

    private final SpaceServerTest server;
    private final AtomicBoolean enabled = new AtomicBoolean();
    private Location middle;
    private CableCars cars;
    private TownPlace town;

    /** The name of a player who counts as invisible. */
    private volatile String hidden = "";

    TownCableChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
        this.cars = new CableCars(new CableCars.Services(
                SpaceServerTest.FOLIA,
                this.server,
                scheduler,
                this.server.texts(),
                new TownFixtures(scheduler),
                player -> player.getName().equals(ON_BEDROCK),
                player -> player.getName().equals(this.hidden),
                this.enabled::get));
        this.server.check("a gondola waits at the pond, all of it is there and nothing is saved", () -> {
            build();
            this.enabled.set(true);
            this.cars.start();
            BlockPos floor = new BlockPos(X, this.middle.getBlockY(), Z);
            this.town = new TownPlace(
                    this.middle.getWorld().getUID(),
                    floor,
                    TownBlueprint.create().layout());
            this.server.onServer(() -> {
                this.cars.open(this.town);
                return null;
            });
            waitsAt(WEST);
            isWhole();
        });
        this.server.check("a sign and a bell call the gondola, it flies smoothly over the pond", this::comes);
        this.server.check("nobody else can sit in it, and nobody can break it", this::isSafe);
        this.server.check("without a part of it the whole gondola comes again", this::comesBack);
        this.server.check("something in the way stops it", this::isBlocked);
        this.server.check("no gondola stays when its chunk is unloaded, and none comes twice", this::reloads);
        this.server.check("what an earlier start left of a gondola goes", this::sweeps);
        this.server.check(
                "there is never more than one board with the best times",
                () -> new TownBoardChecks(this.server, this).run(scheduler));
        this.server.check("people ride, get out, leave and come back, and always stand on a platform", () -> {
            // Folia has no real players without a client
            if (!ServerTestPlugin.DATABASE || SpaceServerTest.FOLIA) return;
            goWest();
            new TownRideChecks(this.server, this).run();
        });
        this.server.check("without the town there is no gondola", () -> {
            this.enabled.set(false);
            BaseChecks.patiently(() -> parts().isEmpty(), "something stays");
            Thread.sleep(2000);
            isTrue(parts().isEmpty(), "something comes back");
            load(false);
        });
        scheduler.shutdown();
    }

    CableCars cars() {
        return this.cars;
    }

    TownPlace town() {
        return this.town;
    }

    void hide(String name) {
        this.hidden = name;
    }

    boolean isEnabled() {
        return this.enabled.get();
    }

    void enable(boolean isOn) {
        this.enabled.set(isOn);
    }

    // region Pond
    private void build() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        this.middle = new Location(world, X, world.getMinHeight() + SURFACE, Z);
        load(true);
        this.server.at(this.middle, () -> {
            for (int x = -LENGTH; x <= LENGTH; x++) {
                for (int z = -WIDTH; z <= WIDTH; z++) {
                    for (int y = 1; y <= HEIGHT; y++) {
                        world.getBlockAt(X + x, this.middle.getBlockY() + y, Z + z)
                                .setType(Material.AIR, false);
                    }
                }
            }
            TownBlueprint.create().blocks().forEach((pos, block) -> {
                if (Math.abs(pos.x()) > LENGTH || Math.abs(pos.z()) > WIDTH) return;
                place(pos).getBlock().setBlockData(this.server.getServer().createBlockData(block), false);
            });
            return null;
        });
    }

    Location place(BlockPos pos) {
        return this.middle.clone().add(pos.x(), pos.y(), pos.z());
    }

    void load(boolean isLoaded) throws Exception {
        World world = this.middle.getWorld();
        List<int[]> chunks = IntStream.rangeClosed((X - LENGTH) >> 4, (X + LENGTH) >> 4)
                .boxed()
                .flatMap(x -> IntStream.rangeClosed((Z - WIDTH) >> 4, (Z + WIDTH) >> 4)
                        .mapToObj(z -> new int[] {x, z}))
                .toList();
        this.server.onServer(() -> {
            chunks.forEach(chunk -> world.setChunkForceLoaded(chunk[0], chunk[1], isLoaded));
            return null;
        });
        BaseChecks.patiently(
                () -> this.server.onServer(() ->
                        chunks.stream().allMatch(chunk -> world.isChunkLoaded(chunk[0], chunk[1]) == isLoaded)),
                "the chunks do not follow");
    }
    // endregion

    // region Gondola
    /** All entities of the gondola. */
    List<Entity> parts() throws Exception {
        return this.server.at(
                this.middle,
                () -> List.copyOf(this.middle
                        .getWorld()
                        .getNearbyEntities(
                                this.middle,
                                LENGTH * 2,
                                LENGTH * 2,
                                LENGTH * 2,
                                entity -> entity.getPersistentDataContainer().has(TownFixtures.MARK)
                                        && !(entity instanceof TextDisplay))));
    }

    private <T extends Entity> List<T> parts(Class<T> type) throws Exception {
        return parts().stream().filter(type::isInstance).map(type::cast).toList();
    }

    /** The pig in the middle: it carries the displays. */
    Pig carrier() throws Exception {
        List<Pig> pigs = parts(Pig.class);
        List<Pig> carriers = this.server.at(
                this.middle,
                () -> pigs.stream()
                        .filter(pig -> pig.getPassengers().stream().anyMatch(BlockDisplay.class::isInstance))
                        .toList());
        isTrue(carriers.size() == 1, carriers.size() + " gondolas");
        return carriers.getFirst();
    }

    boolean isThere() throws Exception {
        return !parts(Interaction.class).isEmpty();
    }

    /** From the middle of the town. */
    Vector offset(Entity entity) throws Exception {
        return this.server.at(this.middle, entity::getLocation).toVector().subtract(this.middle.toVector());
    }

    /** Hangs still there, and one can click it. */
    void waitsAt(double x) throws Exception {
        BaseChecks.patiently(
                () -> isThere() && Math.abs(offset(carrier()).getX() - x) < 0.05, "it does not wait at " + x);
    }

    private void isWhole() throws Exception {
        Thread.sleep(2500);
        isTrue(parts(Pig.class).size() == 5, parts(Pig.class).size() + " pigs");
        isTrue(parts(Minecart.class).size() == 4, parts(Minecart.class).size() + " carts");
        isTrue(parts(Interaction.class).size() == 1, parts(Interaction.class).size() + " boxes");
        Pig carrier = carrier();
        List<BlockDisplay> displays = parts(BlockDisplay.class);
        List<Entity> all = parts();
        this.server.at(this.middle, () -> {
            isTrue(displays.size() > 10 && carrier.getPassengers().containsAll(displays), "a display flies alone");
            for (Entity part : all) isTrue(!part.isPersistent(), part.getType() + " is saved");
            return null;
        });
        Vector place = offset(carrier);
        isTrue(Math.abs(place.getY() - FLOOR) < 0.05 && Math.abs(place.getZ() - 4.5) < 0.05, "it is at " + place);
    }

    private void comes() throws Exception {
        String here = call(CableStation.WEST.signs().getFirst());
        isTrue(here.contains("ist da"), "said " + here);
        Thread.sleep(3000);
        waitsAt(WEST);
        String comes = call(CableStation.EAST.bell());
        isTrue(comes.contains("kommt"), "said " + comes);
        List<Moment> way = new CopyOnWriteArrayList<>();
        ScheduledTask watch = watch(carrier(), way);
        waitsAt(EAST);
        watch.cancel();
        double before = WEST;
        for (Moment now : way) {
            double step = now.place().getX() - before;
            isTrue(step > -0.01 && step < 0.5, "from " + before + " to " + now.place());
            isTrue(Math.abs(now.place().getY() - FLOOR) < 0.1, "it is at " + now.place());
            isTrue(Math.abs(now.place().getZ() - 4.5) < 0.1, "it is at " + now.place());
            isTrue(now.toSeats() < 1.1, "a seat is " + now.toSeats() + " away at " + now.place());
            before = now.place().getX();
        }
        isTrue(way.size() > 240, "only " + way.size() + " ticks");
        call(CableStation.WEST.signs().getLast());
        waitsAt(WEST);
    }

    /**
     * Of a ride.
     *
     * @param toSeats the largest distance between a seat and the middle
     */
    private record Moment(Vector place, double toSeats) {}

    /** In every tick. */
    private ScheduledTask watch(Pig carrier, List<Moment> way) throws Exception {
        List<Pig> pigs = parts(Pig.class);
        return carrier.getScheduler()
                .runAtFixedRate(
                        this.server,
                        task -> {
                            Location place = carrier.getLocation();
                            double toSeats = pigs.stream()
                                    .mapToDouble(pig -> pig.getLocation().distance(place))
                                    .max()
                                    .orElseThrow();
                            way.add(new Moment(place.toVector().subtract(this.middle.toVector()), toSeats));
                        },
                        null,
                        1,
                        1);
    }

    /** Clicks a block of the cable car, and what the answer is. */
    String call(BlockPos pos) throws Exception {
        StringBuilder said = new StringBuilder();
        Player player = player(said);
        this.server.at(place(pos), () -> {
            // The other listeners want a complete player
            this.cars.onUse(new PlayerInteractEvent(
                    player, Action.RIGHT_CLICK_BLOCK, null, place(pos).getBlock(), BlockFace.UP, EquipmentSlot.HAND));
            return null;
        });
        BaseChecks.patiently(() -> !said.isEmpty(), "no answer");
        return said.toString();
    }

    private static Player player(StringBuilder said) {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (self, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> "Nobody";
                    case "sendMessage" -> {
                        said.append(PlainTextComponentSerializer.plainText().serialize((Component) args[0]));
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    /** Also after a check that failed. */
    private void goWest() throws Exception {
        call(CableStation.WEST.bell());
        waitsAt(WEST);
    }

    private void isSafe() throws Exception {
        goWest();
        List<Pig> pigs = parts(Pig.class);
        this.server.at(this.middle, () -> {
            Pig stranger = this.middle.getWorld().spawn(place(CableStation.WEST.bell()), Pig.class);
            for (Pig pig : pigs) {
                isTrue(!pig.addPassenger(stranger), "a pig rides");
                pig.damage(1000);
                isTrue(pig.isValid() && pig.getHealth() > 0, "it is dead");
            }
            stranger.remove();
            return null;
        });
        waitsAt(WEST);
    }

    private void comesBack() throws Exception {
        goWest();
        for (Class<? extends Entity> type : List.of(BlockDisplay.class, Interaction.class, Minecart.class)) {
            replaces(parts(type).getFirst());
        }
        replaces(carrier());
        isWhole();
    }

    private void replaces(Entity part) throws Exception {
        List<Entity> before = parts();
        this.server.at(this.middle, () -> {
            part.remove();
            return null;
        });
        BaseChecks.patiently(
                () -> parts().stream().noneMatch(before::contains), "the rest stays without " + part.getType());
        waitsAt(WEST);
    }

    private void isBlocked() throws Exception {
        goWest();
        Location stone = place(new BlockPos(0, 10, 4));
        set(stone, Material.STONE);
        String blocked = call(CableStation.EAST.bell());
        isTrue(blocked.contains("im Weg"), "said " + blocked);
        Thread.sleep(4000);
        waitsAt(WEST);
        set(stone, Material.AIR);
        call(CableStation.EAST.bell());
        waitsAt(EAST);
        call(CableStation.WEST.bell());
        waitsAt(WEST);
    }

    private void set(Location place, Material type) throws Exception {
        this.server.at(place, () -> {
            place.getBlock().setType(type);
            return null;
        });
    }

    private void reloads() throws Exception {
        goWest();
        List<Entity> before = parts();
        load(false);
        BaseChecks.patiently(() -> before.stream().noneMatch(Entity::isValid), "the gondola is not unloaded");
        load(true);
        waitsAt(WEST);
        isWhole();
        isTrue(parts().stream().noneMatch(before::contains), "something was saved");
    }

    private void sweeps() throws Exception {
        Pig old = this.server.at(
                this.middle,
                () -> this.middle
                        .getWorld()
                        .spawn(
                                place(CableStation.EAST.bell()),
                                Pig.class,
                                pig -> pig.getPersistentDataContainer()
                                        .set(TownFixtures.MARK, PersistentDataType.STRING, "before")));
        BaseChecks.patiently(() -> this.server.at(this.middle, () -> !old.isValid()), "it stays");
        isWhole();
    }
    // endregion

    /** Of the seats, those people sit on. */
    Stream<Pig> seats() throws Exception {
        Pig carrier = carrier();
        return parts(Pig.class).stream().filter(pig -> !pig.equals(carrier));
    }

    Interaction box() throws Exception {
        return parts(Interaction.class).getFirst();
    }
}
