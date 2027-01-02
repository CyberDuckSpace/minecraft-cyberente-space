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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.build.CableCar;
import de.datenente.cyberente.space.town.build.LetterBoxes;
import de.datenente.cyberente.space.town.build.Refit;
import de.datenente.cyberente.space.town.build.Refit.Change;
import de.datenente.cyberente.space.town.cable.CableStation;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Interaction;

/** A finished town as Space 2.7.0 has built it, with cabins of blocks to look at, gets the cable car. */
final class TownRefitChecks {

    private static final String EARTH = "earth";
    private static final String TOWN = "quakenburg_town";
    private static final NamespacedKey MARK = new NamespacedKey("cyberente", "quakenburg_cable_car");

    /** What came later. */
    private static final List<NamespacedKey> LATER = Stream.of("quakenburg_cable_ledge", "quakenburg_letter_boxes")
            .map(name -> new NamespacedKey("cyberente", name))
            .toList();

    /** In the red cabin, as a player with /build may have changed it. */
    private static final String TOUCHED = "red";

    private static final List<String> OLD_SIGN = List.of("", "Teichbahn", "Heute nur", "zum Anschauen");

    private final SpaceServerTest server;
    private final BaseChecks bases;
    private final List<Refit> refits = CableCar.refits();

    TownRefitChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    void run() throws Exception {
        this.server.built(this::isMarked, "a new town has no cable car");
        goBack();
        Change touched = touched().changes().getFirst();
        set(touched, Material.DIAMOND_BLOCK.createBlockData());

        switchOn();
        for (Refit refit : this.refits) {
            boolean isTouched = refit.equals(touched());
            List<Change> untouched = refit.changes().stream()
                    .filter(change -> !change.equals(touched))
                    .toList();
            are(untouched, isTouched ? Change::before : Change::now);
        }
        isTrue(type(touched) == Material.DIAMOND_BLOCK, "what a player has built is gone");
        for (BlockPos sign : signs().toList()) {
            List<String> text = text(sign);
            isTrue(text.stream().noneMatch(OLD_SIGN.getLast()::equals), "the sign still says " + text);
        }

        // As it was built again: now it can go, and the rest stays as it is
        set(touched, data(touched.before()));
        unmark(MARK);
        switchOn();
        for (Refit refit : this.refits) are(refit.changes(), Change::now);
        Location dock = place(new BlockPos(-15, 9, 4));
        // As if somebody was near
        load(dock, true);
        BaseChecks.patiently(() -> isThere(dock), "no gondola");
        load(dock, false);
    }

    void goOn() throws Exception {
        List<Refit> later = Stream.concat(CableCar.ledges().stream(), LetterBoxes.refits().stream())
                .toList();
        for (Refit refit : later) are(refit.changes(), Change::now);
        this.server.space("disable duck_town");
        for (Refit refit : later) {
            each(refit.changes(), (change, block) -> block.setBlockData(data(change.before()), false));
        }
        for (NamespacedKey mark : LATER) unmark(mark);
        switchOn();
        for (Refit refit : later) are(refit.changes(), Change::now);
        for (Refit refit : this.refits) are(refit.changes(), Change::now);
    }

    private Refit touched() {
        return this.refits.stream()
                .filter(refit -> refit.name().contains(TOUCHED))
                .findFirst()
                .orElseThrow();
    }

    /** To what 2.7.0 has built. */
    private void goBack() throws Exception {
        this.server.space("disable duck_town");
        for (Refit refit : this.refits) {
            each(refit.changes(), (change, block) -> block.setBlockData(data(change.before()), false));
        }
        for (BlockPos sign : signs().toList()) {
            at(sign, place -> {
                Sign state = (Sign) place.getBlock().getState();
                for (int i = 0; i < OLD_SIGN.size(); i++) {
                    state.getSide(Side.FRONT).line(i, Component.text(OLD_SIGN.get(i)));
                }
                return state.update();
            });
        }
        unmark(MARK);
    }

    private void switchOn() throws Exception {
        this.server.space("disable duck_town");
        this.server.space("enable duck_town");
        this.server.built(this::isMarked, "the cable car is not built");
    }

    // region World
    private boolean isMarked() throws Exception {
        World earth = earth();
        return this.server.onServer(() -> Stream.concat(Stream.of(MARK), LATER.stream())
                .allMatch(mark -> earth.getPersistentDataContainer().has(mark)));
    }

    private void unmark(NamespacedKey mark) throws Exception {
        World earth = earth();
        this.server.onServer(() -> {
            isTrue(earth.getPersistentDataContainer().has(mark), "another key for the mark");
            earth.getPersistentDataContainer().remove(mark);
            return null;
        });
    }

    private static Stream<BlockPos> signs() {
        return Stream.of(CableStation.values()).flatMap(station -> station.signs().stream());
    }

    private List<String> text(BlockPos pos) throws Exception {
        return at(
                pos,
                place -> ((Sign) place.getBlock().getState())
                        .getSide(Side.FRONT).lines().stream()
                                .map(PlainTextComponentSerializer.plainText()::serialize)
                                .toList());
    }

    private void are(List<Change> changes, Function<Change, String> wanted) throws Exception {
        each(changes, (change, block) -> {
            BlockData present = block.getBlockData();
            String right = wanted.apply(change);
            isTrue(present.equals(data(right)), right + " is " + present.getAsString() + " at " + change.pos());
        });
    }

    /** All blocks of a chunk in one tick. */
    private void each(List<Change> changes, BiConsumer<Change, Block> action) throws Exception {
        Location middle = place(new BlockPos(0, 0, 0));
        Map<List<Integer>, List<Change>> chunks = changes.stream().collect(Collectors.groupingBy(change -> {
            Location place = at(middle, change.pos());
            return List.of(place.getBlockX() >> 4, place.getBlockZ() >> 4);
        }));
        for (List<Change> chunk : chunks.values()) {
            at(chunk.getFirst().pos(), first -> {
                chunk.forEach(
                        change -> action.accept(change, at(middle, change.pos()).getBlock()));
                return null;
            });
        }
    }

    private static Location at(Location middle, BlockPos pos) {
        return middle.clone().add(pos.x(), pos.y(), pos.z());
    }

    private Material type(Change change) throws Exception {
        return at(change.pos(), place -> place.getBlock().getType());
    }

    private void set(Change change, BlockData data) throws Exception {
        at(change.pos(), place -> {
            place.getBlock().setBlockData(data, false);
            return null;
        });
    }

    private BlockData data(String block) {
        return this.server.getServer().createBlockData(block);
    }

    private void load(Location place, boolean isLoaded) throws Exception {
        this.server.onServer(() -> {
            place.getWorld().setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, isLoaded);
            return null;
        });
    }

    private boolean isThere(Location dock) throws Exception {
        return this.server.at(
                dock,
                () -> dock.getWorld().getNearbyEntitiesByType(Interaction.class, dock, 3).stream()
                        .anyMatch(box -> box.getPersistentDataContainer().has(TownFixtures.MARK)));
    }

    private <T> T at(BlockPos pos, Function<Location, T> action) throws Exception {
        Location place = place(pos);
        // Loads the chunk
        this.bases.isProtected(place);
        return this.server.at(place, () -> action.apply(place));
    }

    private Location place(BlockPos pos) throws Exception {
        int[] mark = this.bases.mark(EARTH, TOWN);
        return new Location(earth(), mark[0] + pos.x(), mark[1] + pos.y(), mark[2] + pos.z());
    }

    private World earth() throws Exception {
        return this.server.onServer(() -> SpaceServerTest.world(EARTH));
    }
    // endregion
}
