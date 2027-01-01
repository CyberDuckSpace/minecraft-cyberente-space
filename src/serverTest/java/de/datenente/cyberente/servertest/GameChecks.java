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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.GamesCorner;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;
import org.bukkit.persistence.PersistentDataType;

/** {@code /game} and the corner of the lobby where those who lead to the games stand. */
final class GameChecks {

    private static final NamespacedKey NPC = new NamespacedKey("cyberente", "station_npc");
    private static final String BUILT = "test_built_games";
    private static final int FELIX = 0;
    private static final int TILDA = 1;

    /** Long enough for a marker to appear. */
    private static final long MARKER_MILLIS = 1500;

    private final SpaceServerTest server;

    GameChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(String lobby) {
        this.server.check("without a game there is no /game", () -> {
            isTrue(!this.server.isUsable("game"), "usable");
            isTrue(!this.server.isUsable("lucky"), "there is a /lucky");
        });
        this.server.checkMaking("a lobby is made where somebody builds in the place of the corner", () -> {
            this.server.space("enable worlds");
            this.server.answer("worlds generate " + BUILT + " normal space_station");
            Location block = built(18, 100, 30);
            this.server.at(block, () -> {
                block.getBlock().setType(Material.GOLD_BLOCK);
                return true;
            });
        });
        this.server.check("only those whose game is on stand in the corner", () -> {
            this.server.space("enable " + Feature.LUCKY_ISLANDS.word());
            eventually(() -> this.server.isUsable("game"), "no /game");
            host(lobby, FELIX, "felix");
            new BaseMenuChecks(this.server).waits("Felix (Lucky Block)");
            isTrue(
                    !isHost(
                            GamesCorner.places(SpaceServerTest.world(lobby), TILDA)
                                    .getFirst(),
                            "tilda"),
                    "Tilda is there");
        });
        this.server.check("without the resource pack there is no marker over Felix", () -> noMarker(lobby));
        this.server.checkMaking("where somebody has built there is no corner, and Felix stands near the spawn", () -> {
            Location near =
                    GamesCorner.places(SpaceServerTest.world(BUILT), FELIX).getLast();
            this.server.keepLoaded(near, true);
            BaseChecks.patiently(() -> isHost(near, "felix"), "he is not there");
            Location floor = built(15, 100, 39);
            isTrue(this.server.at(floor, () -> floor.getBlock().isEmpty()), "blocks of the corner");
            isTrue(
                    Files.readString(Path.of("logs/latest.log"))
                            .contains("No games corner in the space station "
                                    + SpaceServerTest.world(BUILT).getName()),
                    "nobody says why");
            this.server.answer("worlds delete " + BUILT);
            this.server.space("disable worlds");
        });
        this.server.check("/game shows the games, and who is in none cannot leave", this::overview);
        this.server.check("without a game Felix is gone again", () -> {
            this.server.space("disable " + Feature.LUCKY_ISLANDS.word());
            eventually(() -> !this.server.isUsable("game"), "/game stays");
            Location place =
                    GamesCorner.places(SpaceServerTest.world(lobby), FELIX).getFirst();
            eventually(() -> !isHost(place, "felix"), "he stays");
        });
    }

    private Location built(int x, int y, int z) throws Exception {
        return new Location(this.server.onServer(() -> SpaceServerTest.world(BUILT)), x, y, z);
    }

    private void overview() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Spieler")) {
            player.act(() -> player.player().performCommand("game"));
            eventually(
                    () -> player.act(() -> player.content("ClientboundShowDialogPacket"))
                            .contains("Lucky Block"),
                    "no overview");
            isTrue(
                    !player.act(() -> player.content("ClientboundShowDialogPacket"))
                            .contains("Zufallsrezepte"),
                    "a game that is off");
            player.act(() -> {
                player.forgetPackets();
                return player.player().performCommand("game leave");
            });
            eventually(() -> player.act(player::chat).contains("in keinem Spiel"), "he can leave");
        }
    }

    /** The plugin knows of no pack here. */
    private void noMarker(String lobby) throws Exception {
        Location place = GamesCorner.places(SpaceServerTest.world(lobby), FELIX).getFirst();
        try (TestPlayer player = TestPlayer.joined(this.server, "Gast")) {
            player.teleport(place.clone().subtract(0, 0, 2));
            Thread.sleep(MARKER_MILLIS);
            isTrue(NpcMarkerChecks.parts(player, place).isEmpty(), "a broken model");
        }
    }

    /** @param index of his place, from the west to the east */
    void host(String lobby, int index, String name) throws Exception {
        World world = this.server.onServer(() -> SpaceServerTest.world(lobby));
        Location place = GamesCorner.places(world, index).getFirst();
        world.getChunkAtAsync(place).get();
        this.server.keepLoaded(place, true);
        BaseChecks.patiently(() -> isHost(place, name), name + " is not there");
        Location floor = place.clone().subtract(0, 1, 0);
        isTrue(this.server.at(floor, () -> floor.getBlock().getType().isSolid()), "nothing below " + name);
    }

    private boolean isHost(Location place, String name) throws Exception {
        return this.server.at(
                place,
                () -> place.getNearbyEntitiesByType(Mannequin.class, 1).stream()
                        .anyMatch(figure -> figure.getPersistentDataContainer()
                                .getOrDefault(NPC, PersistentDataType.STRING, "")
                                .startsWith(name)));
    }
}
