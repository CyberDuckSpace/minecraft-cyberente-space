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
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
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
import org.bukkit.util.Vector;

/** A copy of the pond with a cable car of its own, in the main world, as Folia can make no planets. */
final class CablePond {

    /** Far away from everything else in the flat world, in the middle of a chunk. */
    private static final int X = 2008;

    private static final int Z = -1992;

    /** Between two ponds: nothing that happens at one reaches the next. */
    private static final int APART = 1024;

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

    private static final double EAST = 16.5;
    static final double FLOOR = 9;

    private final SpaceServerTest server;
    private final int number;
    private final int z;
    private final AtomicBoolean enabled = new AtomicBoolean();
    private final CableCars cars;
    private Location middle;
    private TownPlace town;

    /** The name of a player who counts as invisible. */
    private volatile String hidden = "";

    /** @param number of the pond, from 0 */
    CablePond(SpaceServerTest server, PaperFoliaTaskScheduler scheduler, int number) {
        this.server = server;
        this.number = number;
        this.z = Z - number * APART;
        this.cars = new CableCars(new CableCars.Services(
                SpaceServerTest.FOLIA,
                server,
                scheduler,
                server.texts(),
                new TownFixtures(scheduler),
                player -> player.getName().equals(ON_BEDROCK),
                player -> player.getName().equals(this.hidden),
                this.enabled::get));
    }

    /** With a gondola that waits in the west. */
    void open() throws Exception {
        build();
        this.enabled.set(true);
        this.cars.start();
        this.town = new TownPlace(
                this.middle.getWorld().getUID(),
                new BlockPos(X, this.middle.getBlockY(), this.z),
                TownBlueprint.create().layout());
        this.server.onServer(() -> {
            this.cars.open(this.town);
            return null;
        });
        waitsAt(CableStation.WEST);
    }

    int number() {
        return this.number;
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
        this.middle = new Location(world, X, world.getMinHeight() + SURFACE, this.z);
        load(true);
        this.server.at(this.middle, () -> {
            for (int x = -LENGTH; x <= LENGTH; x++) {
                for (int z = -WIDTH; z <= WIDTH; z++) {
                    for (int y = 1; y <= HEIGHT; y++) {
                        world.getBlockAt(X + x, this.middle.getBlockY() + y, this.z + z)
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

    Location middle() {
        return this.middle;
    }

    Location place(BlockPos pos) {
        return this.middle.clone().add(pos.x(), pos.y(), pos.z());
    }

    void load(boolean isLoaded) throws Exception {
        World world = this.middle.getWorld();
        List<int[]> chunks = IntStream.rangeClosed((X - LENGTH) >> 4, (X + LENGTH) >> 4)
                .boxed()
                .flatMap(x -> IntStream.rangeClosed((this.z - WIDTH) >> 4, (this.z + WIDTH) >> 4)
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

    <T extends Entity> List<T> parts(Class<T> type) throws Exception {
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
    void waitsAt(CableStation station) throws Exception {
        double x = station == CableStation.WEST ? WEST : EAST;
        BaseChecks.patiently(
                () -> isThere() && Math.abs(offset(carrier()).getX() - x) < 0.05, "it does not wait at " + x);
    }

    void isWhole() throws Exception {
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
    void goWest() throws Exception {
        call(CableStation.WEST.bell());
        waitsAt(CableStation.WEST);
    }

    void set(Location place, Material type) throws Exception {
        this.server.at(place, () -> {
            place.getBlock().setType(type);
            return null;
        });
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
