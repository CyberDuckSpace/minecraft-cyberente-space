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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The missions and the market of the finished town, with a real player who clicks the ducks. */
final class TownMissionChecks {

    private static final String ERRANDS = "quakenburg_errands";
    private static final String LETTERS = "quakenburg_letters";
    private static final String FEATHERS = "quakenburg_feathers";
    private static final String RACE = "quakenburg_race";
    private static final String REPAIRS = "quakenburg_repairs";
    private static final List<String> ALL =
            List.of("quakenburg_tea", "quakenburg_guests", ERRANDS, LETTERS, FEATHERS, RACE, REPAIRS);

    /** Where the ducks stand that may have a parcel. */
    private static final Map<ResidentRole, String> POSTS = Map.of(
            ResidentRole.SHOP, "stall_1",
            ResidentRole.HARBOUR, "harbour_1",
            ResidentRole.WORKSHOP, "workshop",
            ResidentRole.MISSIONS, "hall");

    private final SpaceServerTest server;
    private final World earth;
    private final int[] middle;
    private final TownLayout layout = TownBlueprint.create().layout();
    private final CyberEnteSpace space = JavaPlugin.getPlugin(CyberEnteSpace.class);
    private final Missions missions = this.space.getMissions();

    /** @param middle of the town, on its ground */
    TownMissionChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.earth = earth;
        this.middle = middle;
    }

    void run() throws Exception {
        this.server.space("enable shop");
        eventually(() -> ALL.stream().allMatch(id -> mission(id).task().isOpen()), "a mission of the town is closed");
        if (!ServerTestPlugin.DATABASE) return;
        this.server.space("enable missions");
        this.server.space("enable station_shops");
        try (TestPlayer guest = TestPlayer.joined(this.server, "TownGuest")) {
            guest.teleport(spot(TownBlueprint.ARRIVAL));
            sells(guest);
            errand(guest);
            letters(guest);
            feathers(guest);
            repairs(guest);
            race(guest);
            pays(guest);
        } finally {
            this.server.space("disable station_shops");
            this.server.space("disable missions");
            this.server.space("disable shop");
        }
        eventually(() -> !mission("quakenburg_tea").task().isOpen(), "tea without a shop");
    }

    // region Help
    private Mission mission(String id) {
        return this.missions.find(id).orElseThrow(() -> new AssertionError("no mission " + id));
    }

    private Location spot(String id) {
        return place(this.layout.spot(id).orElseThrow().feet());
    }

    private Location place(BlockPos pos) {
        return new Location(
                this.earth, this.middle[0] + pos.x() + 0.5, this.middle[1] + pos.y(), this.middle[2] + pos.z() + 0.5);
    }

    private void accept(TestPlayer guest, String id) throws Exception {
        eventually(
                () -> await(this.missions.give(guest.id(), mission(id))) == MissionResult.DONE
                        || this.missions.tracked(guest.id()).isPresent(),
                id + " is not accepted");
        eventually(() -> tracked(guest).filter(id::equals).isPresent(), id + " is not tracked");
    }

    private Optional<String> tracked(TestPlayer guest) {
        return this.missions.tracked(guest.id()).map(now -> now.mission().id());
    }

    private Assignment step(TestPlayer guest) {
        return this.missions.tracked(guest.id()).orElseThrow();
    }

    /** Waits until the step after this one, or the end of the stage. */
    private void counted(TestPlayer guest, Assignment before) throws Exception {
        eventually(
                () -> this.missions
                        .tracked(guest.id())
                        .filter(now -> now.stepId().equals(before.stepId()))
                        .isEmpty(),
                before.mission().id() + " is not counted");
    }

    private static Object call(Object target, String name, Object... values) throws Exception {
        Method method = Arrays.stream(target.getClass().getDeclaredMethods())
                .filter(found -> found.getName().equals(name) && found.getParameterCount() == values.length)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no method " + name));
        method.setAccessible(true);
        return method.invoke(target, values);
    }

    // endregion

    /** Only its own goods. */
    private void sells(TestPlayer guest) throws Exception {
        ShopModule shop = (ShopModule) field("shop");
        guest.act(() -> {
            guest.forgetPackets();
            shop.openMarket(guest.player());
            return true;
        });
        eventually(() -> dialog(guest).contains("Entenmarkt"), "no market");
        isTrue(!guest.act(() -> dialog(guest)).contains("Raumschiffe"), "the goods of a station");
    }

    /** Players on Java get the menus as dialogs. */
    private static String dialog(TestPlayer guest) throws Exception {
        return guest.content("ClientboundShowDialogPacket");
    }

    private Object field(String name) throws Exception {
        var field = CyberEnteSpace.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(this.space);
    }

    // region Missions
    private void errand(TestPlayer guest) throws Exception {
        accept(guest, ERRANDS);
        Assignment step = step(guest);
        ResidentRole sender = clicks(guest).orElseThrow(() -> new AssertionError("nobody has a parcel"));
        isTrue(guest.act(() -> count(guest, Material.PAPER)) == 1, "no parcel");
        ResidentRole receiver = clicks(guest).orElseThrow(() -> new AssertionError("nobody takes the parcel"));
        isTrue(sender != receiver, "back to " + sender);
        counted(guest, step);
        eventually(() -> guest.act(() -> count(guest, Material.PAPER)) == 0, "the parcel stays");
    }

    /** Clicks all ducks with a post until one has something to do with parcels. */
    private Optional<ResidentRole> clicks(TestPlayer guest) throws Exception {
        TownVisitChecks visit = new TownVisitChecks(this.server, this.earth, this.middle);
        int before = guest.act(() -> count(guest, Material.PAPER));
        for (Map.Entry<ResidentRole, String> post : POSTS.entrySet()) {
            visit.click(guest, post.getValue());
            Thread.sleep(200);
            if (guest.act(() -> count(guest, Material.PAPER)) != before) return Optional.of(post.getKey());
        }
        return Optional.empty();
    }

    private static int count(TestPlayer guest, Material material) {
        return Arrays.stream(guest.player().getInventory().getContents())
                .filter(item -> item != null && item.getType() == material)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    /** One of them, and not into a wrong letter box. */
    private void letters(TestPlayer guest) throws Exception {
        accept(guest, LETTERS);
        Assignment step = step(guest);
        Location box = step.place(this.earth).orElseThrow();
        Location wrong = this.layout.spots(TownLayout.Kind.LETTER_BOX).stream()
                .map(spot -> place(spot.feet()))
                .filter(place -> !place.getBlock().equals(box.getBlock()))
                .findFirst()
                .orElseThrow();
        guest.teleport(spot("hall"));
        guest.act(() -> {
            // She gives the letters to whoever has none
            this.missions.visit(guest.player(), Leader.MATHILDE, () -> true);
            return true;
        });
        eventually(() -> guest.act(() -> count(guest, Material.PAPER)) == step.missing(), "no letters");
        for (Location place : List.of(wrong, box)) {
            guest.teleport(place.clone().add(0, -1, 0));
            guest.act(() -> {
                guest.rightClick(place.getBlock());
                return true;
            });
            if (place == wrong) isTrue(step(guest).stepId().equals(step.stepId()), "into a wrong letter box");
        }
        counted(guest, step);
        isTrue(guest.act(() -> count(guest, Material.PAPER)) == step.missing() - 1, "the letter is not in the box");
        guest.act(() -> {
            guest.player().getInventory().clear();
            return true;
        });
        // Otherwise it goes on by itself as soon as another mission is over
        isTrue(await(this.missions.cancel(guest.id(), mission(LETTERS))) == MissionResult.DONE, "the letters go on");
        eventually(() -> tracked(guest).isEmpty(), "the letters are still there");
    }

    private void feathers(TestPlayer guest) throws Exception {
        accept(guest, FEATHERS);
        while (tracked(guest).filter(FEATHERS::equals).isPresent()) {
            Assignment step = step(guest);
            Optional<?> hidden = (Optional<?>) call(step.mission().task(), "hidden", step, this.earth);
            Location place = (Location) hidden.orElseThrow();
            guest.teleport(place);
            eventually(
                    () -> this.server.at(place, () -> !feathers(place).isEmpty()), "no feather at " + place.toVector());
            this.server.at(place, () -> {
                Item feather = feathers(place).getFirst();
                isTrue(!feather.isVisibleByDefault() && !feather.isPersistent(), "everybody sees it");
                PlayerAttemptPickupItemEvent pickup = new PlayerAttemptPickupItemEvent(guest.player(), feather, 0);
                isTrue(!pickup.callEvent(), "it goes into the inventory");
                isTrue(!feather.isValid(), "it is still there");
                return true;
            });
            counted(guest, step);
        }
    }

    /** On the region of the place. */
    private static List<Item> feathers(Location place) {
        return SpaceServerTest.nearby(place, Item.class).stream()
                .filter(item -> item.getItemStack().getType() == Material.FEATHER)
                .toList();
    }

    /** Without letters and parcels: another mission goes on, and somebody may hand them out again. */
    private static long parts(TestPlayer guest) {
        return Arrays.stream(guest.player().getInventory().getContents())
                .filter(item -> item != null && item.getType() == Material.PAPER)
                .filter(item -> Gear.run(item).isEmpty())
                .count();
    }

    private void repairs(TestPlayer guest) throws Exception {
        accept(guest, REPAIRS);
        Assignment step = step(guest);
        Location place = step.place(this.earth).orElseThrow();
        guest.teleport(place);
        guest.act(() -> {
            guest.player().getInventory().clear();
            guest.rightClick(place.getBlock().getRelative(0, -1, 0));
            return true;
        });
        isTrue(step(guest).stepId().equals(step.stepId()), "repaired with nothing");
        guest.act(() -> {
            for (String part : List.of("brass_gear", "brass_gear", "copper_spring", "clockwork")) {
                guest.player()
                        .getInventory()
                        .addItem(SpaceServerTest.extraItems().create(part).orElseThrow());
            }
            isTrue(count(guest, Material.PAPER) == 4, "no parts");
            guest.rightClick(place.getBlock().getRelative(0, -1, 0));
            isTrue(count(guest, Material.PAPER) == 0, "the parts stay");
            return true;
        });
        counted(guest, step);
        isTrue(guest.act(() -> parts(guest)) == 0, "the parts are back");
        repairsForNothing(guest);
    }

    /** In creative mode, with its switch: both places of the next stage. */
    private void repairsForNothing(TestPlayer guest) throws Exception {
        this.server.space("enable free_missions");
        // The reward of the stage before comes first
        eventually(
                () -> guest.act(() -> {
                    this.missions.visit(guest.player(), Leader.MATHILDE, () -> true);
                    return count(guest, Material.REDSTONE) > 0;
                }),
                "no reward");
        accept(guest, REPAIRS);
        for (int i = 0; i < 2; i++) {
            // For a moment after a step there is none
            eventually(() -> tracked(guest).filter(REPAIRS::equals).isPresent(), "the stage is over");
            Assignment step = step(guest);
            Location place = step.place(this.earth).orElseThrow();
            guest.teleport(place);
            guest.act(() -> {
                guest.player().addAttachment(this.server, CreativeFree.PERMISSION, true);
                guest.player().setGameMode(GameMode.CREATIVE);
                guest.rightClick(place.getBlock().getRelative(0, -1, 0));
                guest.player().setGameMode(GameMode.SURVIVAL);
                return true;
            });
            counted(guest, step);
        }
        this.server.space("disable free_missions");
    }

    private void race(TestPlayer guest) throws Exception {
        accept(guest, RACE);
        Assignment step = step(guest);
        Location jetty = spot("jetty_1");
        guest.teleport(jetty);
        new PondRaceChecks(this.server, this.earth, this.middle).lap(guest, jetty);
        counted(guest, step);
        eventually(() -> guest.act(guest::chat).contains("neue Bestzeit"), "no best time");
        BaseChecks.patiently(() -> board(jetty).contains("TownGuest"), "it is not on the board");
    }

    private String board(Location jetty) throws Exception {
        return this.server.at(
                jetty,
                () -> jetty.getWorld().getNearbyEntitiesByType(TextDisplay.class, jetty, 16).stream()
                        .filter(display -> display.getPersistentDataContainer().has(TownFixtures.MARK))
                        .map(TextDisplay::text)
                        .map(PlainTextComponentSerializer.plainText()::serialize)
                        .collect(Collectors.joining()));
    }

    /** Four rewards are due, one for each visit. */
    private void pays(TestPlayer guest) throws Exception {
        for (Material reward : List.of(Material.BREAD, Material.REDSTONE)) {
            eventually(
                    () -> guest.act(() -> {
                        this.missions.visit(guest.player(), Leader.MATHILDE, () -> true);
                        return count(guest, reward) > 0;
                    }),
                    "no " + reward);
        }
    }
    // endregion
}
