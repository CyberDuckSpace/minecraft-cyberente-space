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

import com.destroystokyo.paper.profile.PlayerProfile;
import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A server whose main world is the Space Station, as the one of Space: {@code -PtestStation}. There is no usual world, and everybody
 * comes to the station who has no other place. The worlds are those of docs/configuration/worlds.md.
 */
final class StationServerChecks {

    /** {@code -PtestStation}. */
    static final boolean CHOSEN = Boolean.getBoolean("servertest.station");

    private static final String LEVEL = "space_station";
    private static final String MOON = "test_moon";
    private static final String MARS = "test_mars";

    /** The main world has this key whatever its folder is called. */
    private static final String MAIN = "overworld";

    /** Inside the hall, not on its dome. */
    private static final double HALL_HEIGHT = 105;

    private final SpaceServerTest server;

    StationServerChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("the main world is the station, from the first start on", () -> {
            isTrue(main().getName().equals(LEVEL), "it is called " + main().getName());
            isTrue(LobbyGenerator.isLobby(main()), "it has the generator " + main().getGenerator());
            this.server.hub(main());
        });
        this.server.check("the nether and the End of the game are not there", this::noOldWorlds);
        this.server.check("nothing of a usual world is generated", this::nothingUsual);
        this.server.check("new players start in the hall", () -> startsInHall());
        this.server.check("moon and Mars are made", this::makesPlanets);
        new PlanetChecks(this.server, new BaseChecks(this.server)).run();
        new BaseMenuChecks(this.server).spaceStation(MAIN);
        this.server.check("the races get their cars", () -> {
            for (Feature feature : List.of(Feature.VEHICLE, Feature.CARS))
                this.server.space("enable " + feature.word());
        });
        new RaceChecks(this.server).switched(MAIN);
        new LuckyChecks(this.server).run(MAIN);
        new RecipeChecks(this.server).run(MAIN);
        LargeStationChecks large = new LargeStationChecks(this.server);
        large.complete(MAIN);
        large.clerks(MAIN);
        large.landing(MAIN, SpaceServerTest.world(MOON));
        this.server.check("/spawn leads into the hall from every world, /back returns", this::travels);
        this.server.check("who dies without a bed wakes up in the hall", () -> dies(false));
        this.server.check("with the station as home new players start in the hall, too", () -> {
            this.server.space("enable " + Feature.SPACE_STATION_HOME.word());
            startsInHall();
        });
        this.server.check("with the station as home who dies wakes up in the bay", () -> {
            this.server.built(() -> this.server.onServer(() -> this.server.hasBay(MAIN)), "no bay");
            dies(true);
            RespawnChecks.everywhere(this.server, main());
        });
        this.server.check("who died falls out of a machine, half blind first", () -> {
            this.server.built(
                    () -> this.server.onServer(() -> this.server.has(MAIN, "lobby_bay_machines")), "no machines");
            RespawnChecks.machine(this.server, main());
        });
        this.server.check("the nether and the End of the game have not come", this::noOldWorlds);
    }

    private static World main() {
        return Bukkit.getWorlds().getFirst();
    }

    // region World
    private void noOldWorlds() {
        for (String old : List.of("the_nether", "the_end")) {
            isTrue(Bukkit.getWorld(NamespacedKey.minecraft(old)) == null, old + " is there");
        }
        isTrue(!Bukkit.getAllowNether() && !Bukkit.getAllowEnd(), "they are allowed");
    }

    private void nothingUsual() throws Exception {
        for (int away : new int[] {100, 400, 3000}) {
            for (int[] side : new int[][] {{1, 0}, {0, 1}, {-1, -1}}) {
                Location place = new Location(main(), side[0] * away, 64, side[1] * away);
                String found = this.server.at(place, () -> {
                    if (!place.getChunk().getStructures().isEmpty()) return "a structure";
                    for (int x = 0; x < 16; x += 5) {
                        for (int z = 0; z < 16; z += 5) {
                            int top = main().getHighestBlockYAt(
                                            (place.getBlockX() & ~15) + x, (place.getBlockZ() & ~15) + z);
                            if (top >= main().getMinHeight()) return "ground at " + top;
                        }
                    }
                    return "";
                });
                isTrue(found.isEmpty(), found + " at " + place.toVector());
            }
        }
    }

    private void makesPlanets() throws Exception {
        for (Feature feature :
                List.of(Feature.SPACE_STATION, Feature.WORLDS, Feature.MOON, Feature.STATION, Feature.MARS)) {
            this.server.space("enable " + feature.word());
        }
        if (!SpaceServerTest.FOLIA) {
            this.server.answer("worlds generate " + MOON + " NORMAL MOON");
            this.server.answer("worlds generate " + MARS + " NORMAL MARS");
        }
        for (String world : List.of(MOON, MARS)) {
            eventually(() -> this.server.onServer(() -> SpaceServerTest.world(world)) != null, world + " is missing");
        }
        for (String warp : List.of("space_station", "moon_station", "moon_pad", "mars_station")) {
            this.server.built(() -> SpaceServerTest.warps().find(warp).isPresent(), "no warp " + warp);
        }
    }
    // endregion

    // region Players
    /** What the game does before a player joins; {@link TestPlayer} only begins after it. */
    private void startsInHall() throws Exception {
        Location roof = new Location(main(), 2.5, 115, -3.5);
        PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), "Neuling");
        PlayerConfigurationConnection connection = (PlayerConfigurationConnection) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {PlayerConfigurationConnection.class},
                (proxy, method, args) -> method.getName().equals("getProfile") ? profile : null);
        AsyncPlayerSpawnLocationEvent event = new AsyncPlayerSpawnLocationEvent(connection, roof, true);
        event.callEvent();
        isTrue(isInHall(event.getSpawnLocation()), "he starts at " + event.getSpawnLocation());
    }

    private static boolean isInHall(Location place) {
        return isInHall(place, 5);
    }

    private static boolean isInHall(Location place, int reach) {
        return place.getWorld().equals(main())
                && place.getY() < HALL_HEIGHT
                && Math.hypot(place.getX(), place.getZ()) < reach;
    }

    private void travels() throws Exception {
        CyberEnte cyberEnte = JavaPlugin.getPlugin(CyberEnte.class);
        isTrue(
                isInHall(this.server.onServer(cyberEnte.getServices().getMainSpawn()::location)),
                "the spawn is somewhere else");
        this.server.answer("cyberente features enable spawn");
        this.server.answer("cyberente features enable back_teleport");
        eventually(() -> this.server.isUsable("spawn") && this.server.isUsable("back"), "no /spawn or no /back");
        try (TestPlayer player = TestPlayer.joined(this.server, "Reisende")) {
            for (String world : List.of(MOON, MARS, "earth", "nether", "end", "verdania")) {
                World there = this.server.onServer(() -> SpaceServerTest.world(world));
                player.teleport(there);
                player.act(() -> player.player().performCommand("spawn"));
                BaseChecks.patiently(() -> isInHall(player.player().getLocation()), "/spawn from " + world);
                player.teleport(player.player().getLocation());
                player.act(() -> player.player().performCommand("back"));
                BaseChecks.patiently(() -> player.player().getWorld().equals(there), "/back does not lead to " + world);
            }
        }
    }

    private void dies(boolean isHome) throws Exception {
        // Folia asks nobody where he wakes up: the game takes a place up to ten blocks away in both directions
        int reach = SpaceServerTest.FOLIA ? 16 : 5;
        for (String world : List.of(MOON, MARS)) {
            try (TestPlayer player = TestPlayer.joined(this.server, "Pechvogel")) {
                player.teleport(this.server.onServer(() -> SpaceServerTest.world(world)));
                player.die();
                player.respawn();
                try {
                    eventually(
                            () -> isHome
                                    ? isInBay(player.player().getLocation())
                                    : isInHall(player.player().getLocation(), reach),
                            "he is somewhere else");
                } catch (AssertionError error) {
                    throw new AssertionError(
                            "died in " + world + ", is at " + player.player().getLocation(), error);
                }
            }
        }
    }

    /** See {@code LobbyBay}: north of the hall. */
    private static boolean isInBay(Location place) {
        return place.getWorld().equals(main()) && place.getY() < HALL_HEIGHT && place.getZ() < -12 && place.getX() > 2;
    }
    // endregion
}
