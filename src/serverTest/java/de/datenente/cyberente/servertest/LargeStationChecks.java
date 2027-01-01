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
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.LobbyExpansion;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The halls and the outer ring of the Space Station, who works there and the ships that land outside. */
final class LargeStationChecks {

    private static final String TRAINING = "lobby_training_hall";
    private static final String OUTER_RING = "lobby_outer_ring";
    private static final List<String> HALLS = List.of("lobby_trade_hall", "lobby_bases_hall", TRAINING, OUTER_RING);

    /** They need the corner of the games. */
    private static final List<String> TERRACE = List.of("lobby_rounds", "lobby_race_way");

    private static final List<String> CLERK_MARKS =
            List.of("lobby_clerk_bank", "lobby_clerk_auction", "lobby_clerk_bases");

    private static final String AUCTION = "auction";

    /** See the blueprints of the halls. */
    private static final Map<String, BlockPos> DESKS = Map.of(
            Npcs.BANK_KIND,
            new BlockPos(-38, 1, 32),
            AUCTION,
            new BlockPos(-32, 1, 38),
            "bases",
            new BlockPos(-32, 1, -32));

    /** In the floor of the training hall. */
    private static final BlockPos BUILT = new BlockPos(32, 0, -32);

    /** See {@code LobbyGenerator}. */
    private static final int FLOOR = 100;

    private static final int INNER_DOCKS = 38;
    private static final int OUTER_DOCKS = 69;

    /** Long enough for a second NPC to come. */
    private static final long SECOND_MILLIS = 5000;

    private final SpaceServerTest server;
    private final Set<Location> held = new HashSet<>();

    LargeStationChecks(SpaceServerTest server) {
        this.server = server;
    }

    // region Parts
    /** Before the lobbies are on, or right after this one is made. */
    void build(String lobby) {
        check("somebody builds in a lobby", () -> {
            Location place = at(SpaceServerTest.world(lobby), BUILT);
            hold(place);
            this.server.at(place, () -> {
                place.getBlock().setType(Material.GOLD_BLOCK);
                return true;
            });
        });
    }

    /** After {@link #build}. */
    void spared(String lobby) {
        check("where a player has built only that hall is missing", () -> {
            World world = SpaceServerTest.world(lobby);
            this.server.built(() -> isFinished(world, OUTER_RING), "no outer ring");
            isTrue(!isFinished(world, TRAINING), "a training hall");
            Location place = at(world, BUILT);
            isTrue(this.server.at(place, () -> place.getBlock().getType()) == Material.GOLD_BLOCK, "his block is gone");
            isWhole(world);
            String line = "No training hall in the space station " + world.getName()
                    + ": something was built there, at 32/" + FLOOR + "/-32";
            isTrue(Files.readString(Path.of("logs/latest.log")).contains(line), "nobody says why");
        });
        check("once nothing stands there the hall comes", () -> {
            World world = SpaceServerTest.world(lobby);
            Location place = at(world, BUILT);
            this.server.at(place, () -> {
                place.getBlock().setType(Material.AIR);
                return true;
            });
            again();
            this.server.built(() -> isFinished(world, TRAINING), "no training hall");
            isWhole(world);
        });
    }

    /** A station from before with its corner of the games: as if nothing of it had ever been built. */
    void update(String lobby) {
        check("a finished station from before gets all of it", () -> {
            World world = SpaceServerTest.world(lobby);
            this.server.built(() -> isFinished(world, TERRACE), "it is not finished");
            this.server.space("disable " + Feature.SPACE_STATION.word());
            takeAway(world);
            this.server.space("enable " + Feature.SPACE_STATION.word());
            this.server.built(() -> isFinished(world, HALLS) && isFinished(world, TERRACE), "parts are missing");
            isWhole(world);
        });
    }

    /** With the races or a game on. */
    void complete(String lobby) {
        check("the station has all of its halls, the outer ring and the terrace", () -> {
            World world = SpaceServerTest.world(lobby);
            this.server.built(() -> isFinished(world, HALLS) && isFinished(world, TERRACE), "parts are missing");
            isWhole(world);
            Location floor = at(world, BUILT);
            isTrue(new BaseChecks(this.server).isProtected(floor), "the hall is not protected");
            isTrue(new BaseChecks(this.server).isProtected(at(world, new BlockPos(0, 0, 63))), "nor is the ring");
        });
    }

    /** Keeps its chunk until {@link #leave}. */
    private void hold(Location place) throws Exception {
        this.server.keepLoaded(place, true);
        this.held.add(place);
    }

    /** Other checks need to see worlds go. */
    private void leave() throws Exception {
        for (Location place : this.held) this.server.keepLoaded(place, false);
        this.held.clear();
    }

    private void check(String name, ServerTestPlugin.Check check) {
        this.server.check(name, () -> {
            try {
                check.run();
            } finally {
                leave();
            }
        });
    }

    private void again() throws Exception {
        this.server.space("disable " + Feature.SPACE_STATION.word());
        this.server.space("enable " + Feature.SPACE_STATION.word());
    }

    private boolean isFinished(World lobby, String part) throws Exception {
        return isFinished(lobby, List.of(part));
    }

    private boolean isFinished(World lobby, List<String> parts) throws Exception {
        return this.server.onServer(() -> parts.stream().allMatch(part -> isMarked(lobby, key(part))));
    }

    private static boolean isMarked(World lobby, NamespacedKey key) {
        return Boolean.TRUE.equals(lobby.getPersistentDataContainer().get(key, PersistentDataType.BOOLEAN));
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey("cyberente", name);
    }

    private static Location at(World lobby, BlockPos pos) {
        return new Location(lobby, pos.x() + 0.5, FLOOR + pos.y(), pos.z() + 0.5);
    }

    /** Everything that has come is as in the blueprints, and the rails where nothing has come are there. */
    private void isWhole(World lobby) throws Exception {
        Set<NamespacedKey> parts = this.server.onServer(() -> HALLS.stream()
                .map(LargeStationChecks::key)
                .filter(key -> isMarked(lobby, key))
                .collect(Collectors.toCollection(HashSet::new)));
        this.server.onServer(() -> {
            for (String part : List.of("lobby_rounds", "lobby_race_way", "lobby_games", "lobby_races")) {
                if (isMarked(lobby, key(part))) parts.add(key(part));
            }
            return true;
        });
        Map<BlockPos, String> wanted = blueprint(parts::contains);
        Map<BlockPos, String> without = blueprint(key -> !isLarge(key) && parts.contains(key));
        List<String> wrong = new ArrayList<>();
        for (List<BlockPos> chunk : byChunk(changes(without, wanted))) {
            wrong.addAll(inChunk(lobby, chunk, pos -> {
                Material type = at(lobby, pos).getBlock().getType();
                return type == material(wanted.get(pos)) ? null : pos + " is " + type + ", not " + wanted.get(pos);
            }));
        }
        isTrue(
                wrong.isEmpty(),
                wrong.size() + " wrong blocks: " + wrong.stream().limit(5).toList());
    }

    private interface Step {
        String take(BlockPos pos);
    }

    private List<String> inChunk(World lobby, List<BlockPos> chunk, Step step) throws Exception {
        Location first = at(lobby, chunk.getFirst());
        lobby.getChunkAtAsync(first).get();
        return this.server.at(
                first,
                () -> chunk.stream()
                        .map(step::take)
                        .filter(line -> line != null)
                        .toList());
    }

    private static boolean isLarge(NamespacedKey key) {
        return HALLS.contains(key.getKey()) || TERRACE.contains(key.getKey());
    }

    private static Material material(String block) {
        return block == null ? Material.AIR : Bukkit.createBlockData(block).getMaterial();
    }

    private static Set<BlockPos> changes(Map<BlockPos, String> before, Map<BlockPos, String> after) {
        Set<BlockPos> all = new HashSet<>(before.keySet());
        all.addAll(after.keySet());
        all.removeIf(pos -> material(before.get(pos)) == material(after.get(pos)));
        return all;
    }

    private static List<List<BlockPos>> byChunk(Set<BlockPos> all) {
        Map<List<Integer>, List<BlockPos>> chunks = new HashMap<>();
        for (BlockPos pos : all) {
            chunks.computeIfAbsent(List.of(pos.x() >> 4, pos.z() >> 4), chunk -> new ArrayList<>())
                    .add(pos);
        }
        return List.copyOf(chunks.values());
    }

    /** What the plugin takes for a station with these parts. */
    @SuppressWarnings("unchecked")
    private static Map<BlockPos, String> blueprint(Predicate<NamespacedKey> parts) throws Exception {
        Method lobby = LobbyExpansion.class.getDeclaredMethod("lobby", Predicate.class);
        lobby.setAccessible(true);
        return (Map<BlockPos, String>) lobby.invoke(null, parts);
    }

    private void takeAway(World lobby) throws Exception {
        Map<BlockPos, String> before = blueprint(key -> !isLarge(key));
        for (List<BlockPos> chunk : byChunk(changes(blueprint(key -> true), before))) {
            inChunk(lobby, chunk, pos -> {
                String block = before.get(pos);
                at(lobby, pos)
                        .getBlock()
                        .setBlockData(
                                block == null ? Material.AIR.createBlockData() : Bukkit.createBlockData(block), false);
                return null;
            });
        }
        for (String kind : DESKS.keySet()) dismiss(lobby, kind);
        this.server.onServer(() -> {
            for (List<String> marks : List.of(HALLS, TERRACE, CLERK_MARKS)) {
                marks.forEach(mark -> lobby.getPersistentDataContainer().remove(key(mark)));
            }
            return true;
        });
    }
    // endregion

    // region NPCs
    void clerks(String lobby) {
        check("bank, auctioneer and the one for the bases come to their desks, once", () -> {
            World world = SpaceServerTest.world(lobby);
            switchTrade(true);
            eventually(() -> figures(world, "bases").size() == 1, "nobody tells of the bases");
            if (!ServerTestPlugin.DATABASE) return;
            BaseChecks.patiently(
                    () -> figures(world, AUCTION).size() == 1
                            && figures(world, Npcs.BANK_KIND).size() == 1,
                    "not both of them");
            again();
            Thread.sleep(SECOND_MILLIS);
            for (String kind : DESKS.keySet()) isTrue(figures(world, kind).size() == 1, "a second one: " + kind);
        });
        check("where an admin has placed an auctioneer nobody else comes", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            World world = SpaceServerTest.world(lobby);
            dismiss(world, AUCTION);
            Location own = at(world, new BlockPos(3, 1, 3));
            try (TestPlayer admin = TestPlayer.joined(this.server, "Chef")) {
                admin.teleport(own);
                admin.act(() -> {
                    admin.player().addAttachment(this.server, Npcs.PERMISSION, true);
                    return admin.player().performCommand("npc create " + AUCTION);
                });
                eventually(() -> figures(own, AUCTION).size() == 1, "he cannot place one");
                this.server.onServer(() -> {
                    world.getPersistentDataContainer().remove(key("lobby_clerk_auction"));
                    return true;
                });
                again();
                Thread.sleep(SECOND_MILLIS);
                isTrue(figures(world, AUCTION).isEmpty(), "a second one");
            }
            remove(own, AUCTION);
            again();
            BaseChecks.patiently(() -> figures(world, AUCTION).size() == 1, "nobody comes without his");
        });
        check("who clicks at the desk of the bases sees them", () -> {
            World world = SpaceServerTest.world(lobby);
            Location desk = at(world, DESKS.get("bases"));
            try (TestPlayer guest = TestPlayer.joined(this.server, "Gast")) {
                // In front of the counter
                guest.teleport(desk.clone().add(0, 0, 2.6));
                Entity clerk = figures(world, "bases").getFirst();
                guest.act(() -> {
                    guest.forgetPackets();
                    guest.rightClick(clerk);
                    return true;
                });
                eventually(
                        () -> guest.act(() -> guest.content("ClientboundShowDialogPacket"))
                                .contains("Space Station"),
                        "no list");
            }
            switchTrade(false);
        });
    }

    private void switchTrade(boolean isOn) throws Exception {
        List<Feature> features = List.of(Feature.STORAGE, Feature.AUCTION);
        for (Feature feature : isOn ? features : features.reversed()) {
            this.server.space((isOn ? "enable " : "disable ") + feature.word());
        }
    }

    private List<Mannequin> figures(World lobby, String kind) throws Exception {
        return figures(at(lobby, DESKS.get(kind)), kind);
    }

    private List<Mannequin> figures(Location place, String kind) throws Exception {
        hold(place);
        Npcs npcs = JavaPlugin.getPlugin(CyberEnteCore.class).getNpcs();
        return this.server.at(
                place,
                () -> place.getNearbyEntitiesByType(Mannequin.class, 2).stream()
                        .filter(figure ->
                                npcs.kindOf(figure).filter(kind::equals).isPresent())
                        .toList());
    }

    private void dismiss(World lobby, String kind) throws Exception {
        remove(at(lobby, DESKS.get(kind)), kind);
    }

    private void remove(Location place, String kind) throws Exception {
        List<Mannequin> gone = figures(place, kind);
        this.server.at(place, () -> {
            gone.forEach(Entity::remove);
            return true;
        });
    }
    // endregion

    // region Ships
    /** @param from a world from which ships fly to the lobby */
    void landing(String lobby, World from) {
        check("ships land at the outer ring once all inner docks are taken", () -> {
            World world = SpaceServerTest.world(lobby);
            for (Feature feature : List.of(Feature.VEHICLE, Feature.SHIPS))
                this.server.space("enable " + feature.word());
            eventually(() -> SpaceServerTest.extraItems().create("ship_scout").isPresent(), "no ships");
            List<Location> docks = this.server.onServer(() -> {
                // With several stations the pilot is asked which one
                for (World other : List.copyOf(Bukkit.getWorlds())) {
                    if (LobbyGenerator.isLobby(other) && !other.equals(world)) Bukkit.unloadWorld(other, false);
                }
                return LobbyGenerator.docks(world);
            });
            isTrue(docks.size() == 8, "docks: " + docks);
            for (Location dock : docks.subList(0, 4)) isTrue(distance(dock) == INNER_DOCKS, "first " + dock);
            List<Location> taken = new ArrayList<>(docks.subList(0, 4));
            try {
                for (Location dock : taken) place(dock);
                Location landed = flies(world, from);
                taken.add(landed);
                isTrue(distance(landed) == OUTER_DOCKS, "it lands at " + landed);
            } finally {
                for (Location ship : taken) remove(ship);
            }
        });
    }

    private static long distance(Location place) {
        return Math.round(Math.hypot(place.getX() - 0.5, place.getZ() - 0.5));
    }

    private void place(Location place) throws Exception {
        hold(place);
        ItemStack ship = SpaceServerTest.extraItems().create("ship_scout").orElseThrow();
        this.server.at(place, () -> {
            Block floor = place.getBlock().getRelative(BlockFace.DOWN);
            FlagChecks.rightClick(FlagChecks.player(place), ship, floor, BlockFace.UP);
            return true;
        });
        eventually(() -> this.server.roots(place) == 1, "no ship at " + place);
    }

    private void remove(Location ship) throws Exception {
        this.server.at(ship, () -> {
            SpaceServerTest.nearby(ship, Marker.class).forEach(Entity::remove);
            return true;
        });
    }

    /** @return where the ship has landed */
    private Location flies(World lobby, World from) throws Exception {
        // Nothing that other checks have built is above
        Location start = new Location(from, 3000.5, 200, 3000.5);
        hold(start);
        this.server.at(start, () -> {
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    start.clone().add(x, -1, z).getBlock().setType(Material.STONE);
                }
            }
            return true;
        });
        try (TestPlayer pilot = TestPlayer.joined(this.server, "Pilotin")) {
            pilot.teleport(start.clone().add(4, 0, 0));
            place(start);
            // It can be clicked once it stands
            eventually(
                    () -> pilot.act(() ->
                            !start.getNearbyEntitiesByType(Interaction.class, 6).isEmpty()),
                    "it never stands");
            pilot.act(() -> {
                pilot.rightClick(BedrockTapChecks.hitbox(start));
                return true;
            });
            eventually(() -> pilot.act(() -> pilot.player().isInsideVehicle()), "she cannot get in");
            isTrue(pilot.act(() -> pilot.player().performCommand("vehicle fly space_station")), "no command");
            Player player = pilot.player();
            try {
                BaseChecks.patiently(() -> player.getWorld().equals(lobby), "she does not arrive");
            } catch (AssertionError error) {
                throw new AssertionError(player.getLocation() + ": " + pilot.act(pilot::chat), error);
            }
            // A ship that has to wait hovers higher
            BaseChecks.patiently(() -> pilot.act(() -> player.getLocation().getY() < FLOOR + 3), "she does not land");
            return pilot.act(() -> player.getLocation());
        }
    }
    // endregion
}
