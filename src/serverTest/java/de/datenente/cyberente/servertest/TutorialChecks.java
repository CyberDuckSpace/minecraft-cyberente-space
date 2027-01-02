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
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.space.lobby.TutorialPlaces;
import de.datenente.cyberente.space.lobby.TutorialSpot;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.suit.SuitItems;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Villager;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** New players are shown around in the Space Station, and come back as they were, whatever happens. */
final class TutorialChecks {

    private static final String DIALOG = "ClientboundShowDialogPacket";
    private static final String NETWORK = "net.minecraft.network.protocol.common.";
    private static final int BREADS = 16;
    private static final int COINS = 100;

    /** In the order in which they need each other. */
    private static final List<Feature> FEATURES = List.of(
            Feature.SPACE_STATION,
            Feature.SUIT,
            Feature.VEHICLE,
            Feature.CARS,
            Feature.MOON,
            Feature.MARS,
            Feature.EARTH,
            Feature.VERDANIA,
            Feature.MISSIONS,
            Feature.TUTORIAL);

    private static final List<String> HALLS = List.of("lobby_bases_hall", "lobby_training_hall");

    private final SpaceServerTest server;
    /** Others need the rest later. */
    private final List<Feature> wasOff = new ArrayList<>();

    TutorialChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        check("without the tutorial nobody is told about it", this::isOff);
        check("its station is there", this::prepare);
        check("who has played before only gets a hint, once", this::hintsOnce);
        check("a new player sees everything from his first join on and gets his pack", this::showsEverything);
        check("who sees it again gets nothing twice", this::givesOnce);
        check("who leaves out stops gets the pack once he has made up for them", this::packNeedsAll);
        check("a side tutorial is one stop, and the main one goes on where it was", this::teachesMore);
        check("each side tutorial has a task of its own, and nothing of it stays", this::doesSideTasks);
        check("without room the pack waits, also after a disconnect", this::packWaits);
        check("a click asks before a stop is skipped, a hit before the end", this::asks);
        check("/tutorial cancel ends it at once, and its menu has a button for it", this::cancels);
        check("who leaves in the middle of a flight is back as he was", this::leavesInFlight);
        check("who is taken to another world stays there and can play", this::goesAway);
        check("who cancels it in a flight is back where he was", this::cancelsInFlight);
        check("who dies in a flight can play again and loses nothing", this::dies);
        check("stops that are not there are left out", this::leavesOut);
        check("on Bedrock nobody flies, and a tap offers both", this::bedrock);
        if (SpaceServerTest.FOLIA)
            this.server.skip("when the server stops everybody is back", "Folia moves nobody then");
        else check("when the server stops everybody is back", this::stops);
        check("the tutorial is switched off again", this::switchOff);
    }

    private void check(String name, ServerTestPlugin.Check check) {
        this.server.check(name, check);
    }

    // region Switches
    private void isOff() throws Exception {
        isTrue(!this.server.isUsable("tutorial"), "there is a /tutorial");
        try (TestPlayer old = TestPlayer.joined(this.server, "TutorialOld", OLD)) {
            Thread.sleep(1500);
            isTrue(!chat(old).contains("/tutorial"), chat(old));
        }
    }

    private static final UUID OLD = UUID.randomUUID();

    private void prepare() throws Exception {
        String config = SpaceServerTest.config();
        for (Feature feature : FEATURES) {
            if (config.contains("\"" + feature.id() + "\": true")) continue;
            this.wasOff.addFirst(feature);
            this.server.space("enable " + feature.word());
        }
        World lobby = lobby();
        this.server.built(
                () -> this.server.onServer(() -> HALLS.stream()
                        .allMatch(hall -> Boolean.TRUE.equals(
                                lobby.getPersistentDataContainer().get(key(hall), PersistentDataType.BOOLEAN)))),
                "the halls are missing");
        for (TutorialSpot spot : TutorialSpot.values()) {
            Location place = spot.guide(lobby);
            lobby.getChunkAtAsync(place).get();
            isTrue(this.server.at(place, () -> spot.isFree(lobby)), spot + " is not free");
        }
    }

    private void switchOff() throws Exception {
        try (TestPlayer guest = starting("TutorialLast")) {
            eventually(() -> chat(guest).contains("Willkommen an Bord"), "nobody greets");
            for (Feature feature : this.wasOff) this.server.space("disable " + feature.word());
            eventually(() -> chat(guest).contains("Das Tutorial ist zu Ende"), "it goes on");
            eventually(() -> isFree(guest), "he is not released");
        }
    }

    private World lobby() throws Exception {
        return this.server.onServer(() -> LobbyHome.lobby().orElseThrow());
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey("cyberente", name);
    }
    // endregion

    // region Everything
    private void hintsOnce() throws Exception {
        try (TestPlayer old = TestPlayer.joined(this.server, "TutorialOld", OLD)) {
            eventually(() -> chat(old).contains("/tutorial"), "no hint");
            Thread.sleep(6000);
            isTrue(!chat(old).contains("Willkommen an Bord"), "it starts by itself");
            old.quit();
            old.join();
            Thread.sleep(1500);
            isTrue(!chat(old).contains("/tutorial"), "the hint comes again");
        }
    }

    private static final UUID RECRUIT = UUID.randomUUID();

    private void showsEverything() throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, "TutorialNew", RECRUIT);
                TestPlayer other = watcher()) {
            Location before = place(guest);
            eventually(() -> chat(guest).contains("Willkommen an Bord, Rekrut"), "it does not start");
            isTrue(guest.act(() -> guest.player().getWorld().equals(lobbyNow())), "he is not in the station");
            other.teleport(TutorialSpot.ORION.guest(lobby()));
            flies(guest, other);
            finds(guest);
            dresses(guest, other);
            drives(guest);
            // Everybody gets some when he comes for the first time
            long had = ServerTestPlugin.DATABASE ? balance(guest) : 0;
            BaseChecks.patiently(() -> chat(guest).contains("Tutorial geschafft"), "it never ends");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, before);
            hasPack(guest);
            if (!ServerTestPlugin.DATABASE) return;
            eventually(() -> chat(guest).contains("F\u00FCrs Tutorial"), "nobody tells of the money");
            isTrue(balance(guest) == had + COINS, "money: " + had + ", then " + balance(guest));
            eventually(
                    () -> JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions().accepted(guest.id()).stream()
                            .anyMatch(run -> run.mission().id().equals("moon_crystal")),
                    "he has no mission");
        }
    }

    private TestPlayer watcher() throws Exception {
        TestPlayer other = TestPlayer.joined(this.server, "TutorialWatcher", OLD);
        other.act(() -> {
            other.player().setGameMode(GameMode.CREATIVE);
            return true;
        });
        return other;
    }

    /** Through an entity that is only there for him. */
    private void flies(TestPlayer guest, TestPlayer other) throws Exception {
        eventually(() -> camera(guest).isPresent(), "no flight");
        Entity camera = guest.act(() -> guest.player().getSpectatorTarget());
        isTrue(camera instanceof ItemDisplay, "he looks through " + camera);
        isTrue(!other.act(() -> other.player().canSee(camera)), "others see the camera");
        Location stand = TutorialSpot.ORION.guest(lobby());
        eventually(() -> figures(stand).size() == 1, "he does not see himself");
        Mannequin figure = figures(stand).getFirst();
        isTrue(guest.act(() -> guest.player().canSee(figure)), "his figure is hidden from him");
        isTrue(!other.act(() -> other.player().canSee(figure)), "others see his figure");
        Location first = place(guest);
        eventually(() -> place(guest).distance(first) > 20, "it does not move");
        BaseChecks.patiently(() -> guest.act(() -> guest.player().getGameMode() == GameMode.SURVIVAL), "it never ends");
        isTrue(place(guest).distance(stand) < 1, "he is at " + place(guest));
        isTrue(guest.act(() -> !camera.isValid()), "the camera stays");
        eventually(() -> figures(stand).isEmpty(), "his figure stays");
    }

    private List<Mannequin> figures(Location place) throws Exception {
        return this.server.at(place, () -> List.copyOf(place.getNearbyEntitiesByType(Mannequin.class, 0.5)));
    }

    private Optional<Entity> camera(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.player().getGameMode() == GameMode.SPECTATOR
                ? Optional.ofNullable(guest.player().getSpectatorTarget())
                : Optional.empty());
    }

    private void finds(TestPlayer guest) throws Exception {
        eventually(() -> chat(guest).contains("Aufgabe: \u00D6ffne mit /menu"), "no task with the menu");
        command(guest, "menu");
        press(guest, "Tutorial");
        eventually(() -> chat(guest).contains("Sehr gut"), "it does not count");
    }

    private void dresses(TestPlayer guest, TestPlayer other) throws Exception {
        BaseChecks.patiently(() -> chat(guest).contains("geliehenen Raumanzug"), "no task with the suit");
        World lobby = lobby();
        List<Villager> lunas = guest.act(() -> guides(TutorialSpot.MOON_GROUND.guide(lobby)));
        isTrue(lunas.size() == 1, "Luna: " + lunas.size());
        isTrue(guest.act(() -> guest.player().canSee(lunas.getFirst())), "he does not see her");
        isTrue(!other.act(() -> other.player().canSee(lunas.getFirst())), "others see her, too");
        guest.act(() -> {
            isTrue(lent(guest) == 4, "lent: " + lent(guest));
            guest.player().getInventory().setHeldItemSlot(0);
            guest.player().dropItem(true);
            isTrue(lent(guest) == 4, "he can throw it away");
            List<ItemStack> armor = new ArrayList<>();
            for (ItemStack item : guest.player().getInventory().getStorageContents()) {
                if (SuitItems.isSuit(item)) armor.add(item.clone());
            }
            guest.player().getInventory().clear();
            armor.sort((one, two) -> slot(one) - slot(two));
            guest.player().getInventory().setArmorContents(armor.toArray(ItemStack[]::new));
            return true;
        });
        BaseChecks.patiently(() -> chat(guest).contains("Ares, vom Mars"), "it does not count");
    }

    private static int slot(ItemStack armor) {
        return switch (armor.getType().getEquipmentSlot()) {
            case FEET -> 0;
            case LEGS -> 1;
            case CHEST -> 2;
            default -> 3;
        };
    }

    private void drives(TestPlayer guest) throws Exception {
        BaseChecks.patiently(() -> chat(guest).contains("Steig in das orange Auto"), "no task with the car");
        List<Location> lots = TutorialSpot.carLots(lobby());
        eventually(() -> guest.act(() -> car(lots).isPresent()), "no car");
        guest.act(() -> {
            guest.rightClick(car(lots).orElseThrow());
            return true;
        });
        eventually(() -> guest.act(() -> guest.player().isInsideVehicle()), "he cannot get in");
        BaseChecks.patiently(() -> chat(guest).contains("Das war deine Ausbildung"), "it does not count");
        eventually(() -> guest.act(() -> car(lots).isEmpty()), "the car stays");
    }

    private static Optional<Interaction> car(List<Location> lots) {
        return lots.stream()
                .flatMap(lot -> lot.getNearbyEntitiesByType(Interaction.class, 1.5).stream())
                .findFirst();
    }

    private static List<Villager> guides(Location place) {
        return List.copyOf(place.getNearbyEntitiesByType(Villager.class, 0.5));
    }

    private static int lent(TestPlayer guest) {
        return (int) Arrays.stream(guest.player().getInventory().getContents())
                .filter(Gear::isGear)
                .count();
    }

    private static void hasPack(TestPlayer guest) throws Exception {
        guest.act(() -> {
            ItemStack[] items = guest.player().getInventory().getContents();
            long suits = Arrays.stream(items).filter(SuitItems::isSuit).count();
            isTrue(suits == 4 && lent(guest) == 0, "suits: " + suits + ", lent: " + lent(guest));
            int breads = guest.count(ItemStack.of(Material.BREAD));
            isTrue(breads == BREADS, "breads: " + breads);
            return true;
        });
    }

    private static long balance(TestPlayer guest) throws Exception {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getMoney()
                .orElseThrow()
                .balance(guest.id())
                .get();
    }
    // endregion

    // region Pack
    private void givesOnce() throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, "TutorialNew", RECRUIT)) {
            long had = ServerTestPlugin.DATABASE ? balance(guest) : 0;
            command(guest, "tutorial");
            press(guest, "Abschluss");
            eventually(() -> chat(guest).contains("Tutorial geschafft"), "it does not end");
            eventually(() -> isFree(guest), "he is not released");
            isTrue(!chat(guest).contains("Startpaket"), "another pack");
            hasPack(guest);
            if (ServerTestPlugin.DATABASE) isTrue(balance(guest) == had, "money: " + had + ", then " + balance(guest));
        }
    }

    private void packNeedsAll() throws Exception {
        try (TestPlayer guest = knowing("TutorialLazy")) {
            command(guest, "tutorial");
            press(guest, "Abschluss");
            eventually(() -> chat(guest).contains("Es fehlen: Ankunft, Rundflug"), "nobody tells what is missing");
            isTrue(!chat(guest).contains("Abschluss"), "the stop he was at is missing: " + chat(guest));
            eventually(() -> isFree(guest), "he is not released");
            isTrue(guest.act(() -> guest.count(ItemStack.of(Material.BREAD))) == 0, "he has the pack");
            sawAll(guest);
            command(guest, "tutorial");
            press(guest, "Abschluss");
            eventually(() -> guest.act(() -> guest.count(ItemStack.of(Material.BREAD))) > 0, "no pack");
            hasPack(guest);
        }
    }

    private void teachesMore() throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, "TutorialMore");
                TestPlayer other = TestPlayer.joined(this.server, "TutorialMoreTwo")) {
            other.teleport(TutorialSpot.MOON_MODEL.guest(lobby()));
            guest.act(() -> {
                guest.player().getPersistentDataContainer().set(key("tutorial"), PersistentDataType.STRING, "suit");
                return true;
            });
            Location before = place(guest);
            command(guest, "tutorial");
            press(guest, "Nebentutorial Mond");
            BaseChecks.patiently(() -> chat(guest).contains("Das ist mein Mond"), "Luna says nothing");
            BaseChecks.patiently(() -> chat(guest).contains("geliehenen Bergbau-Laser"), "no task");
            mines(guest, other);
            BaseChecks.patiently(() -> chat(guest).contains("noch mehr zu lernen"), "it does not end");
            isTrue(!chat(guest).contains("Startpaket"), "he hears of the pack");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, before);
            command(guest, "tutorial");
            eventually(() -> dialog(guest).contains("Weitermachen: Der Raumanzug"), "he cannot go on there");
        }
    }

    private void doesSideTasks() throws Exception {
        try (TestPlayer guest = knowing("TutorialTasks");
                TestPlayer other = TestPlayer.joined(this.server, "TutorialOther")) {
            other.teleport(TutorialSpot.MOON_MODEL.guest(lobby()));
            side(guest, "Mond", "geliehenen Bergbau-Laser", () -> mines(guest, other));
            side(guest, "Mars", "geliehenen Waffe", () -> {
                for (Entity target : onlyFor(guest, TutorialPlaces.TARGETS)) {
                    guest.act(() -> {
                        Location eyes = guest.player().getEyeLocation();
                        eyes.setDirection(target.getBoundingBox().getCenter().subtract(eyes.toVector()));
                        guest.player().setRotation(eyes.getYaw(), eyes.getPitch());
                        guest.player()
                                .getServer()
                                .getPluginManager()
                                .callEvent(new PlayerInteractEvent(
                                        guest.player(),
                                        Action.LEFT_CLICK_AIR,
                                        guest.player().getInventory().getItemInMainHand(),
                                        null,
                                        BlockFace.SELF,
                                        EquipmentSlot.HAND));
                        return true;
                    });
                    Thread.sleep(400);
                }
            });
            side(guest, "Erde", "versteckt sich eine Ente", () -> click(guest, TutorialPlaces.HIDEOUTS));
            side(guest, "Verdania", "leuchtenden Blumen", () -> click(guest, TutorialPlaces.PLANTS));
        }
    }

    private void mines(TestPlayer guest, TestPlayer other) throws Exception {
        isTrue(guest.act(() -> lent(guest)) == 1, "nothing is lent");
        Entity crystal = onlyFor(guest, TutorialPlaces.CRYSTAL).getFirst();
        isTrue(!other.act(() -> other.player().canSee(crystal)), "others can click it");
        for (int i = 0; i < 5; i++) {
            guest.act(() -> {
                guest.hit(crystal);
                return true;
            });
            Thread.sleep(400);
        }
    }

    private void side(TestPlayer guest, String world, String task, ServerTestPlugin.Check work) throws Exception {
        forget(guest);
        command(guest, "tutorial");
        press(guest, "Nebentutorial " + world);
        BaseChecks.patiently(() -> chat(guest).contains(task), world + ": no task");
        work.run();
        eventually(() -> chat(guest).contains("Sehr gut"), world + ": it does not count");
        BaseChecks.patiently(() -> chat(guest).contains("noch mehr zu lernen"), world + ": it does not end");
        isTrue(!chat(guest).contains("Ich warte auf dich"), world + ": he may not look around");
        eventually(() -> isFree(guest), world + ": he is not released");
        isTrue(guest.act(() -> lent(guest)) == 0, world + ": he keeps what was lent");
        for (TutorialPlaces places : TutorialPlaces.values()) {
            eventually(() -> privateOnes(places).isEmpty(), world + ": something stays at " + places);
        }
    }

    private void click(TestPlayer guest, TutorialPlaces places) throws Exception {
        for (Entity thing : onlyFor(guest, places)) {
            guest.teleport(thing.getLocation().add(1, 0, 0));
            guest.act(() -> {
                guest.rightClick(thing);
                return true;
            });
            Thread.sleep(400);
        }
    }

    private List<Entity> onlyFor(TestPlayer guest, TutorialPlaces places) throws Exception {
        eventually(() -> !privateOnes(places).isEmpty(), "nothing at " + places);
        Thread.sleep(500);
        List<Entity> found = privateOnes(places);
        for (Entity one : found) {
            isTrue(guest.act(() -> guest.player().canSee(one)), "he cannot click it at " + places);
        }
        return found;
    }

    /** What takes the clicks: an interaction, or the carrier of a duck. */
    private List<Entity> privateOnes(TutorialPlaces places) throws Exception {
        List<Entity> found = new ArrayList<>();
        for (Location corner : places.in(lobby())) {
            Location middle = corner.add(0.5, 0.5, 0.5);
            found.addAll(this.server.at(
                    middle,
                    () -> middle.getNearbyEntities(0.8, 0.8, 0.8).stream()
                            .filter(one -> one instanceof Interaction || one instanceof Chicken)
                            .filter(one -> !one.isVisibleByDefault())
                            .toList()));
        }
        return found;
    }

    private static void sawAll(TestPlayer guest) throws Exception {
        List<String> stops = List.of("welcome", "station", "menu", "suit", "vehicle", "farewell");
        guest.act(() -> {
            guest.player()
                    .getPersistentDataContainer()
                    .set(key("tutorial_seen"), PersistentDataType.LIST.strings(), stops);
            return true;
        });
    }

    private void packWaits() throws Exception {
        try (TestPlayer guest = knowing("TutorialFull")) {
            sawAll(guest);
            guest.act(() -> {
                ItemStack[] stones = new ItemStack[36];
                Arrays.fill(stones, ItemStack.of(Material.STONE, 64));
                guest.player().getInventory().setStorageContents(stones);
                return true;
            });
            command(guest, "tutorial");
            press(guest, "Abschluss");
            eventually(() -> chat(guest).contains("sobald du Platz im Inventar hast"), "nobody tells him");
            isTrue(guest.act(() -> guest.count(ItemStack.of(Material.STONE, 64))) == 36 * 64, "stones are gone");
            eventually(() -> isFree(guest), "he is not released");
            guest.quit();
            guest.join();
            guest.act(() -> {
                guest.player().getInventory().clear();
                return true;
            });
            eventually(() -> guest.act(() -> guest.count(ItemStack.of(Material.BREAD))) > 0, "the pack is lost");
            hasPack(guest);
        }
    }

    /** Somebody who can choose where it begins. */
    private TestPlayer knowing(String name) throws Exception {
        TestPlayer guest = TestPlayer.joined(this.server, name);
        guest.act(() -> {
            guest.player().getPersistentDataContainer().set(key("tutorial"), PersistentDataType.STRING, "");
            return true;
        });
        return guest;
    }
    // endregion

    // region Guide
    private TestPlayer starting(String name) throws Exception {
        TestPlayer guest = knowing(name);
        command(guest, "tutorial");
        press(guest, "Von Anfang an");
        return guest;
    }

    private void asks() throws Exception {
        try (TestPlayer guest = starting("TutorialAsk")) {
            Location before = place(guest);
            eventually(() -> chat(guest).contains("Willkommen an Bord"), "nobody greets");
            guest.arrived();
            Entity orion = guest.act(
                            () -> guides(TutorialSpot.ORION.guide(guest.player().getWorld())))
                    .getFirst();
            forget(guest);
            guest.act(() -> {
                guest.rightClick(orion);
                return true;
            });
            eventually(() -> dialog(guest).contains("Halt \u00FCberspringen: Ankunft"), "no question to skip");
            isTrue(!dialog(guest).contains("Missionen von"), "his missions open as well");
            press(guest, "\u00DCberspringen");
            eventually(() -> camera(guest).isPresent(), "the next stop does not come");
            // Sneaking in a real game
            guest.act(() -> {
                guest.player().setSpectatorTarget(null);
                return true;
            });
            eventually(() -> guest.act(() -> guest.player().getGameMode() == GameMode.SURVIVAL), "the flight goes on");
            forget(guest);
            guest.act(() -> {
                guest.hit(orion);
                return true;
            });
            eventually(() -> dialog(guest).contains("wirklich abbrechen"), "no question to stop");
            press(guest, "Abbrechen");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, before);
            command(guest, "tutorial");
            eventually(() -> dialog(guest).contains("Weitermachen: Rundflug"), "he cannot go on there");
        }
    }

    private void cancels() throws Exception {
        try (TestPlayer guest = starting("TutorialCancel")) {
            Location before = place(guest);
            eventually(() -> chat(guest).contains("Willkommen an Bord"), "nobody greets");
            command(guest, "tutorial");
            eventually(() -> guest.act(() -> button(guest, "Abbrechen")).isPresent(), "no button to cancel");
            command(guest, "tutorial cancel");
            eventually(() -> chat(guest).contains("Das Tutorial ist zu Ende"), "it goes on");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, before);
            command(guest, "tutorial cancel");
            eventually(() -> chat(guest).contains("in keinem Tutorial"), "nobody tells that there is none");
        }
    }

    private void bedrock() throws Exception {
        try (BedrockPlayer guest = BedrockPlayer.joined(this.server, "TutorialPhone")) {
            TestPlayer client = guest.client();
            Location before = place(client);
            BaseChecks.patiently(
                    () -> {
                        isTrue(
                                client.act(() -> guest.player().getGameMode() == GameMode.SURVIVAL),
                                "he is in another game mode");
                        return chat(client).contains("Das ist die Space Station");
                    },
                    "it does not start");
            isTrue(place(client).distance(TutorialSpot.ORION.guest(lobby())) < 1, "he is at " + place(client));
            Entity orion = client.act(
                            () -> guides(TutorialSpot.ORION.guide(guest.player().getWorld())))
                    .getFirst();
            guest.forget();
            client.act(() -> {
                client.hit(orion);
                return true;
            });
            guest.form("Diesen Halt \u00FCberspringen").press("Abbrechen");
            guest.form("wirklich abbrechen").press("Abbrechen");
            eventually(() -> isFree(client), "he is not released");
            isBack(client, before);
        }
    }
    // endregion

    // region In the middle
    private void leavesInFlight() throws Exception {
        try (TestPlayer guest = inFlight("TutorialGone", GameMode.CREATIVE)) {
            guest.quit();
            guest.join();
            eventually(() -> plays(guest, GameMode.CREATIVE), "he does not play as before");
            isTrue(guest.act(() -> guest.player().getAllowFlight()), "he cannot fly");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, START);
            eventually(() -> chat(guest).contains("geht weiter mit: Rundflug"), "no hint");
        }
    }

    private static final Location START = new Location(Bukkit.getWorlds().getFirst(), 40.5, 200, 40.5, 90, 10);

    /** From a place in the air of the main world, where he stands on a block. */
    private TestPlayer inFlight(String name, GameMode mode) throws Exception {
        TestPlayer guest = knowing(name);
        try {
            Location floor = START.clone().subtract(0, 1, 0);
            floor.getWorld().getChunkAtAsync(floor).get();
            this.server.at(floor, () -> {
                floor.getBlock().setType(Material.STONE);
                return true;
            });
            guest.teleport(START);
            guest.act(() -> {
                guest.player().setGameMode(mode);
                return true;
            });
            command(guest, "tutorial");
            press(guest, "Rundflug");
            eventually(() -> camera(guest).isPresent(), "no flight");
            return guest;
        } catch (Exception | AssertionError failure) {
            guest.close();
            throw failure;
        }
    }

    private static boolean plays(TestPlayer guest, GameMode mode) throws Exception {
        return guest.act(() -> guest.player().getGameMode() == mode);
    }

    /** The way back from the flight comes first, then the way home. */
    private void cancelsInFlight() throws Exception {
        try (TestPlayer guest = inFlight("TutorialCancel", GameMode.SURVIVAL)) {
            command(guest, "tutorial cancel");
            eventually(() -> isFree(guest), "he is not released");
            isBack(guest, START);
            eventually(() -> plays(guest, GameMode.SURVIVAL), "he is still a spectator");
            Thread.sleep(1500);
            isBack(guest, START);
        }
    }

    private void goesAway() throws Exception {
        try (TestPlayer guest = inFlight("TutorialAway", GameMode.SURVIVAL)) {
            Location away = START.clone().add(0.3, 0, 0.3);
            guest.act(() -> {
                guest.player().setSpectatorTarget(null);
                return true;
            });
            guest.teleport(away);
            eventually(() -> isFree(guest), "he is not released");
            eventually(
                    () -> guest.act(() -> guest.player().getGameMode() == GameMode.SURVIVAL),
                    "he is still a spectator");
            Thread.sleep(1500);
            isTrue(place(guest).distance(away) < 0.1, "he is at " + place(guest));
        }
    }

    private void dies() throws Exception {
        try (TestPlayer guest = inFlight("TutorialDead", GameMode.SURVIVAL)) {
            guest.act(() -> {
                guest.player().getInventory().addItem(ItemStack.of(Material.DIAMOND, 3));
                return true;
            });
            guest.die();
            guest.respawn();
            eventually(() -> isFree(guest), "he is not released");
            eventually(() -> plays(guest, GameMode.SURVIVAL), "he is still a spectator");
            isTrue(guest.act(() -> lent(guest)) == 0, "he has lent things");
        }
    }

    private void stops() throws Exception {
        try (TestPlayer guest = inFlight("TutorialStop", GameMode.CREATIVE)) {
            this.server.onServer(() -> {
                Field module = CyberEnteSpace.class.getDeclaredField("tutorial");
                module.setAccessible(true);
                TestPlayer.call(module.get(JavaPlugin.getPlugin(CyberEnteSpace.class)), "close", false);
                isTrue(guest.player().getLocation().distance(START) < 0.5, "he is not back");
                return true;
            });
            // Core still runs here, so it ends the flight a moment later
            eventually(() -> plays(guest, GameMode.CREATIVE), "he is still a spectator");
            isTrue(place(guest).distance(START) < 0.5, "the flight has taken him away again");
            isTrue(isFree(guest), "he is not released");
        }
    }

    private void leavesOut() throws Exception {
        World lobby = lobby();
        NamespacedKey training = key("lobby_training_hall");
        Location moon = TutorialSpot.MOON_MODEL.guide(lobby);
        mark(lobby, training, false);
        lobby.getChunkAtAsync(moon).get();
        this.server.at(moon, () -> {
            moon.getBlock().setType(Material.STONE);
            return true;
        });
        this.server.space("disable " + Feature.MARS.word());
        try (TestPlayer guest = knowing("TutorialHole")) {
            command(guest, "tutorial");
            eventually(() -> dialog(guest).contains("Nebentutorial Mond"), "no choice");
            isTrue(!dialog(guest).contains("Der Raumanzug"), "a stop without its hall");
            isTrue(!dialog(guest).contains("Nebentutorial Mars"), "a stop while Mars is off");
            press(guest, "Nebentutorial Mond");
            eventually(() -> chat(guest).contains("noch mehr zu lernen"), "it does not go on");
            isTrue(!chat(guest).contains("Das ist mein Mond"), "Luna is in the stone");
        } finally {
            this.server.space("enable " + Feature.MARS.word());
            mark(lobby, training, true);
            this.server.at(moon, () -> {
                moon.getBlock().setType(Material.AIR);
                return true;
            });
        }
    }

    private void mark(World lobby, NamespacedKey part, boolean isFinished) throws Exception {
        this.server.onServer(() -> {
            lobby.getPersistentDataContainer().set(part, PersistentDataType.BOOLEAN, isFinished);
            return true;
        });
    }
    // endregion

    // region Player
    private static World lobbyNow() {
        return LobbyHome.lobby().orElseThrow();
    }

    private static Location place(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.player().getLocation());
    }

    private static void isBack(TestPlayer guest, Location before) throws Exception {
        Location now = place(guest);
        isTrue(
                now.getWorld().equals(before.getWorld()) && now.distance(before) < 2,
                "he is at " + now + ", not at " + before);
    }

    /** Nothing of the tutorial is left on him. */
    private static boolean isFree(TestPlayer guest) throws Exception {
        return guest.act(() -> List.of("tutorial_home_world", "tutorial_home_place", "tutorial_mode").stream()
                .noneMatch(mark -> guest.player().getPersistentDataContainer().has(key(mark))));
    }

    private static String chat(TestPlayer guest) throws Exception {
        return guest.act(guest::chat);
    }

    private static String dialog(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.content(DIALOG));
    }

    private static void forget(TestPlayer guest) throws Exception {
        guest.act(() -> {
            guest.forgetPackets();
            return true;
        });
    }

    private static void command(TestPlayer guest, String command) throws Exception {
        forget(guest);
        guest.act(() -> guest.player().performCommand(command));
    }

    /** Waits for a dialog with this button and clicks it. */
    private static void press(TestPlayer guest, String button) throws Exception {
        eventually(() -> guest.act(() -> button(guest, button)).isPresent(), "no button " + button);
        guest.act(() -> {
            Object action =
                    ((Optional<?>) TestPlayer.call(button(guest, button).orElseThrow(), "action")).orElseThrow();
            Object click = ((Optional<?>) TestPlayer.call(action, "createAction", Map.of())).orElseThrow();
            Object packet = TestPlayer.create(
                    NETWORK + "ServerboundCustomClickActionPacket",
                    TestPlayer.call(click, "id"),
                    TestPlayer.call(click, "payload"));
            guest.forgetPackets();
            TestPlayer.call(guest.listener(), "handleCustomClickAction", packet);
            return true;
        });
    }

    /** Of the newest dialog. On his thread. */
    private static Optional<Object> button(TestPlayer guest, String label) throws ReflectiveOperationException {
        Object newest = null;
        for (Object sent : guest.packets().toList()) {
            if (sent.getClass().getSimpleName().equals(DIALOG)) newest = sent;
        }
        if (newest == null) return Optional.empty();
        Object dialog = TestPlayer.call(TestPlayer.call(newest, "dialog"), "value");
        List<Object> buttons = new ArrayList<>();
        if (dialog.getClass().getSimpleName().equals("ConfirmationDialog")) {
            buttons.add(TestPlayer.call(dialog, "yesButton"));
            buttons.add(TestPlayer.call(dialog, "noButton"));
        } else {
            buttons.addAll((List<?>) TestPlayer.call(dialog, "actions"));
        }
        for (Object button : buttons) {
            Object text = TestPlayer.call(TestPlayer.call(button, "button"), "label");
            if (((String) TestPlayer.call(text, "getString")).contains(label)) return Optional.of(button);
        }
        return Optional.empty();
    }
    // endregion
}
