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

import static de.datenente.cyberente.servertest.ServerTestPlugin.DATABASE;
import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.auction.AuctionDatabase;
import de.datenente.cyberente.space.auction.Consignment;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.StationBoard;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Rounds with a stake from the menu to the pot, and the boards of the Space Station. The players are on Bedrock, as their forms can
 * be used here; without a database there is no money, so they play for nothing.
 */
final class RoundChecks {

    private static final long MONEY = 100;

    /** Starting balance and daily reward, which a new player gets soon after joining. */
    private static final long WELCOME = 110;

    private static final String STAKE = "30";
    private static final String WAITS = "Warteraum";

    /** Recipes for the grid in the inventory, as the goal takes them. */
    private static final List<List<Material>> EASY = List.of(
            List.of(Material.OAK_LOG),
            four(Material.OAK_LOG),
            List.of(Material.BIRCH_LOG),
            four(Material.BIRCH_LOG),
            List.of(Material.SPRUCE_LOG),
            four(Material.SPRUCE_LOG),
            four(Material.SAND),
            List.of(Material.DIRT, Material.GRAVEL, Material.GRAVEL, Material.DIRT),
            four(Material.CLAY_BALL),
            List.of(Material.BONE),
            four(Material.STRING),
            List.of(Material.SUGAR_CANE),
            List.of(Material.DANDELION),
            List.of(Material.POPPY),
            List.of(Material.PUMPKIN));

    private final SpaceServerTest server;

    RoundChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static List<Material> four(Material material) {
        return List.of(material, material, material, material);
    }

    private void switchRounds(boolean isOn) throws Exception {
        this.server.space((isOn ? "enable " : "disable ") + Feature.ROUNDS.word());
    }

    /** The word below the command is only known while there are rounds. */
    private boolean hasRounds() throws Exception {
        try {
            return this.server.isUsable("game lucky round");
        } catch (ExecutionException unknown) {
            return false;
        }
    }

    private static MoneyService money() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();
    }

    // region Rounds
    /** Two of them, with the same money. */
    private final class Pair implements AutoCloseable {

        private final BedrockPlayer host;
        private final BedrockPlayer guest;

        private Pair(String host, String guest) throws Exception {
            this.host = BedrockPlayer.joined(RoundChecks.this.server, host);
            this.guest = BedrockPlayer.joined(RoundChecks.this.server, guest);
            if (!DATABASE) return;
            for (BedrockPlayer player : List.of(this.host, this.guest)) {
                UUID id = player.client().id();
                eventually(() -> await(money().balance(id)) >= WELCOME, "no money to begin with");
                await(money().set(id, MONEY, "test"));
            }
        }

        /** Through all menus. */
        private void start(String game, String goal) throws Exception {
            String command = "game " + game + " round";
            this.host.command(command);
            this.host.form("Gerade wartet keine Runde").press("Runde öffnen");
            this.host.form("Wer gewinnt?").press(goal);
            if (DATABASE) {
                this.host.form("Jeder zahlt beim Start").press("Einsatz eingeben");
                this.host.form("Space Coins von jedem").type("text", STAKE).press("Weiter");
            }
            this.host.form(WAITS);
            this.guest.command(command);
            this.guest.form("Runde von " + this.host.player().getName()).press("Runde von");
            this.guest.form("startet die Runde");
            this.host.command(command);
            this.host.form(WAITS).press("Starten");
        }

        /** Until the go. */
        private void arrive(World world) throws Exception {
            for (BedrockPlayer player : List.of(this.host, this.guest)) {
                eventually(() -> player.player().getWorld().equals(world), "he does not get there");
                player.client().arrived();
            }
            this.host.reads("Ziel:");
        }

        private void have(long host, long guest) throws Exception {
            if (!DATABASE) return;
            long[] now = new long[2];
            try {
                eventually(
                        () -> {
                            now[0] = await(money().balance(this.host.client().id()));
                            now[1] = await(money().balance(this.guest.client().id()));
                            return now[0] == host && now[1] == guest;
                        },
                        "");
            } catch (AssertionError late) {
                throw new AssertionError("they have " + now[0] + " and " + now[1]);
            }
        }

        @Override
        public void close() throws Exception {
            this.host.close();
            this.guest.close();
        }
    }

    /** While the islands are on. */
    void lucky(World world) {
        this.server.check("there are no rounds until they are switched on", () -> {
            try (BedrockPlayer player = BedrockPlayer.joined(this.server, "Rundenlos")) {
                isTrue(!hasRounds(), "they are there");
                switchRounds(true);
                eventually(this::hasRounds, "no /game lucky round");
                player.command("game lucky round");
                player.form("Gerade wartet keine Runde");
            }
        });
        this.server.check("the last one in Lucky Block gets the pot", () -> {
            try (Pair pair = new Pair("Letzter", "Erster")) {
                pair.start("lucky", "Wer zuletzt");
                pair.have(70, 70);
                pair.arrive(world);
                pair.guest.client().die();
                pair.host.reads("Letzter gewinnt die Runde");
                pair.have(130, 70);
                pair.guest.client().respawn();
            }
        });
        this.server.check("against each other all begin with empty hands and have their things back afterwards", () -> {
            try (Pair pair = new Pair("Reicher", "Armer")) {
                for (BedrockPlayer player : List.of(pair.host, pair.guest)) {
                    enters(player, world);
                    gives(player, OWN);
                }
                pair.start("lucky", "Wer zuletzt");
                pair.host.reads("sicher weggelegt");
                pair.host.reads("Ziel:");
                for (BedrockPlayer player : List.of(pair.host, pair.guest)) has(player, OWN, 0);
                gives(pair.host, FOUND);
                gives(pair.guest, FOUND);
                pair.guest.client().quit();
                pair.host.reads("Reicher gewinnt die Runde");
                pair.guest.client().join();
                // A test player joins in the main world
                enters(pair.guest, world);
                for (BedrockPlayer player : List.of(pair.host, pair.guest)) {
                    has(player, OWN, OWN.getAmount());
                    has(player, FOUND, 0);
                }
            }
        });
        this.server.check("who dies with empty hands has his own things again", () -> {
            try (Pair pair = new Pair("Lebender", "Toter")) {
                enters(pair.guest, world);
                gives(pair.guest, OWN);
                pair.start("lucky", "Wer zuletzt");
                pair.arrive(world);
                gives(pair.guest, FOUND);
                pair.guest.client().die();
                pair.host.reads("Lebender gewinnt die Runde");
                pair.guest.client().respawn();
                has(pair.guest, OWN, OWN.getAmount());
                has(pair.guest, FOUND, 0);
            }
        });
        this.server.check("who plays for himself keeps his things and what he finds", () -> {
            try (Pair pair = new Pair("Sammler", "Gegner")) {
                enters(pair.host, world);
                gives(pair.host, OWN);
                pair.start("lucky", "Die meisten");
                pair.arrive(world);
                gives(pair.host, FOUND);
                pair.guest.client().quit();
                pair.host.reads("Sammler gewinnt");
                has(pair.host, OWN, OWN.getAmount());
                has(pair.host, FOUND, FOUND.getAmount());
            }
        });
        this.server.check("a round without enough players gives all stakes back", () -> {
            try (Pair pair = new Pair("Bleiber", "Geher")) {
                pair.start("lucky", "Zuerst auf");
                pair.have(70, 70);
                pair.guest.client().quit();
                pair.host.reads("es fehlen Mitspieler");
                pair.have(100, 100);
            }
        });
        this.server.check("the first one on the island gets the pot", () -> {
            try (Pair pair = new Pair("Laeufer", "Steher")) {
                pair.start("lucky", "Zuerst auf");
                pair.arrive(world);
                String task = pair.host.chat();
                String[] place = task.substring(task.indexOf("bei ") + 4, task.indexOf(" stehen"))
                        .split(" / ");
                Location island =
                        new Location(world, Integer.parseInt(place[0]) + 0.5, 101, Integer.parseInt(place[1]) + 0.5);
                island.getWorld().getChunkAtAsync(island).get();
                island.setY(this.server.at(island, () -> world.getHighestBlockYAt(island) + 1));
                pair.host.client().teleport(island);
                pair.guest.reads("Laeufer gewinnt die Runde");
                pair.have(130, 70);
            }
        });
        this.server.check("switching the rounds off gives all stakes back", () -> {
            try (Pair pair = new Pair("Hoffer", "Warter")) {
                pair.start("lucky", "Die meisten");
                pair.arrive(world);
                pair.have(70, 70);
                switchRounds(false);
                pair.host.reads("abgeschaltet");
                pair.have(100, 100);
            }
        });
    }

    private static final ItemStack OWN = ItemStack.of(Material.DIAMOND, 7);
    private static final ItemStack FOUND = ItemStack.of(Material.EMERALD, 5);

    /** To the islands, until he has his items of there. */
    private static void enters(BedrockPlayer player, World world) throws Exception {
        player.command("game lucky");
        eventually(() -> player.player().getWorld().equals(world), "he does not get there");
        player.client().arrived();
        PlayModes modes = JavaPlugin.getPlugin(CyberEnteCore.class).getPlayModes();
        eventually(() -> modes.of(player.player()).equals(modes.of(world)), "he still has other items");
    }

    private static void gives(BedrockPlayer player, ItemStack item) throws Exception {
        player.client().act(() -> {
            player.player().getInventory().addItem(item.clone());
            return true;
        });
    }

    private static void has(BedrockPlayer player, ItemStack item, int amount) throws Exception {
        eventually(
                () -> player.client().act(() -> player.client().count(item)) == amount,
                player.player().getName() + " has not " + amount + " of " + item.getType());
    }

    /** While they are on, in the world with random recipes. */
    void recipes(World world) {
        this.server.check("who crafts the announced item first gets the pot", () -> {
            switchRounds(true);
            try (Pair pair = new Pair("Bastler", "Sucher")) {
                pair.start("recipes", "Zuerst den");
                pair.arrive(world);
                RecipeGameChecks.hasItemsOfThere(pair.host.client());
                CraftingHand hand = new CraftingHand(pair.host.client(), world.getBlockAt(0, 0, 0));
                for (List<Material> recipe : EASY) pair.host.client().act(() -> craft(hand, recipe));
                pair.guest.reads("Bastler gewinnt die Runde");
                pair.have(130, 70);
            } finally {
                switchRounds(false);
            }
        });
    }

    private static boolean craft(CraftingHand hand, List<Material> recipe) throws ReflectiveOperationException {
        hand.clear();
        hand.open(false);
        Map<Integer, ItemStack> grid = new HashMap<>();
        for (Material material : recipe) grid.put(grid.size() + 1, ItemStack.of(material));
        hand.lay(grid);
        isTrue(hand.result().isPresent(), "no recipe of the inventory: " + recipe);
        hand.click(CraftingHand.Click.shift(CraftingHand.RESULT));
        return true;
    }
    // endregion

    // region Boards
    /** Once the lobby has its terrace and halls. */
    void boards(String name) {
        this.server.check("the terrace has a board with the open rounds, and a click leads to them", () -> {
            World lobby = SpaceServerTest.world(name);
            Location place = StationBoard.Place.ROUNDS.in(lobby);
            this.server.keepLoaded(place, true);
            try (BedrockPlayer player = reader(place, "Leser")) {
                eventually(() -> sign(place).contains("Bald"), "the sign says there are rounds: " + sign(place));
                isTrue(things(place, TextDisplay.class).isEmpty(), "a board without rounds");
                this.server.space("enable " + Feature.LUCKY_ISLANDS.word());
                switchRounds(true);
                shows(place, "Gerade wartet keine Runde");
                eventually(() -> !sign(place).contains("Bald"), "the sign still says: " + sign(place));
                click(player, place);
                player.form("Gerade wartet keine Runde").press("Runde öffnen");
                player.form("Wer gewinnt?").press("Wer zuletzt");
                if (DATABASE) player.form("Jeder zahlt beim Start").press("Ohne Einsatz");
                player.form(WAITS);
                shows(place, "Wer zuletzt übrig bleibt (1/16)");
                player.command("game leave");
                player.reads("Du wartest nicht mehr");
            } finally {
                switchRounds(false);
                this.server.space("disable " + Feature.LUCKY_ISLANDS.word());
            }
            goes(place);
            this.server.keepLoaded(place, false);
        });
        if (!DATABASE) return;
        this.server.check("the trade hall has a board with the newest offers, and a click opens the auction", () -> {
            Location place = StationBoard.Place.OFFERS.in(SpaceServerTest.world(name));
            AuctionDatabase offers = offers();
            Consignment offer = Consignment.create(
                    UUID.randomUUID(), "Seller", ItemStack.of(Material.DIAMOND, 3), 1234, TradeWorld.BASE);
            this.server.keepLoaded(place, true);
            switchAuction(true);
            try (BedrockPlayer player = reader(place, "Kunde")) {
                eventually(() -> await(offers.put(offer)), "no offer");
                shows(place, "1.234");
                click(player, place);
                player.form("Auktionshaus");
            } finally {
                await(offers.remove(offer.id()));
                switchAuction(false);
            }
            goes(place);
            this.server.keepLoaded(place, false);
        });
    }

    private void switchAuction(boolean isOn) throws Exception {
        List<Feature> features = List.of(Feature.STORAGE, Feature.AUCTION);
        for (Feature feature : isOn ? features : features.reversed()) {
            this.server.space((isOn ? "enable " : "disable ") + feature.word());
        }
    }

    /** In front of the board. */
    private BedrockPlayer reader(Location board, String name) throws Exception {
        BedrockPlayer player = BedrockPlayer.joined(this.server, name);
        player.client().teleport(board.clone().add(board.getDirection().multiply(2.5)));
        return player;
    }

    private void click(BedrockPlayer player, Location board) throws Exception {
        List<Interaction> clicks = things(board, Interaction.class);
        isTrue(clicks.size() >= 4, "only " + clicks.size() + " places to click");
        player.forget();
        player.client().act(() -> {
            player.tap(clicks.get(clicks.size() / 2));
            return true;
        });
    }

    private <T extends Entity> List<T> things(Location board, Class<T> type) throws Exception {
        return this.server.at(
                board,
                () -> List.copyOf(board.getNearbyEntitiesByType(type, 2.9).stream()
                        .filter(Entity::isValid)
                        .toList()));
    }

    private void shows(Location board, String text) throws Exception {
        String[] shown = {""};
        try {
            BaseChecks.patiently(
                    () -> {
                        List<TextDisplay> boards = things(board, TextDisplay.class);
                        shown[0] = this.server.at(
                                board,
                                () -> boards.stream()
                                        .map(one -> PlainTextComponentSerializer.plainText()
                                                .serialize(one.text()))
                                        .collect(Collectors.joining(" || ")));
                        return boards.size() == 1 && shown[0].contains(text);
                    },
                    "");
        } catch (AssertionError late) {
            throw new AssertionError("no \"" + text + "\" on the board: " + shown[0]);
        }
    }

    private void goes(Location board) throws Exception {
        BaseChecks.patiently(
                () -> things(board, TextDisplay.class).isEmpty()
                        && things(board, Interaction.class).isEmpty(),
                "the board stays");
    }

    /** That of the terrace, above its board. */
    private String sign(Location board) throws Exception {
        return this.server.at(board, () -> {
            Sign sign = (Sign) board.clone().add(0, 4, 0).getBlock().getState();
            return sign.getSide(Side.FRONT).lines().stream()
                    .map(PlainTextComponentSerializer.plainText()::serialize)
                    .collect(Collectors.joining(" "));
        });
    }

    /** Of the plugin itself. */
    private static AuctionDatabase offers() throws ReflectiveOperationException {
        for (Object listener : Arrays.stream(
                        PlayerInteractEntityEvent.getHandlerList().getRegisteredListeners())
                .map(registered -> (Object) registered.getListener())
                .filter(StationBoard.class::isInstance)
                .toList()) {
            Object content = value(listener, "content");
            if (content.getClass().getSimpleName().equals("OffersBoard"))
                return (AuctionDatabase) value(content, "database");
        }
        throw new AssertionError("no board for offers");
    }

    private static Object value(Object owner, String name) throws ReflectiveOperationException {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }
    // endregion
}
