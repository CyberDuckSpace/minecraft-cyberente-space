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

import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.DuckActor;
import de.datenente.cyberente.space.town.residents.DuckBody;
import de.datenente.cyberente.space.town.residents.DuckWalk;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.town.residents.Routes;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.EquipmentSlot;

/** Which figure of a duck somebody sees, by his game and his resource pack. In the town of {@link TownResidentChecks}. */
final class BedrockDuckChecks {

    /** Who has the pack says so with his name: there is no client and no Geyser. */
    static final String PACK = "Pack";

    static final NpcViewers VIEWERS =
            new NpcViewers(player -> isOnBedrock(player), BedrockDuckChecks::hasModels, player -> false);

    private static final String INVENTOR = "workshop";
    private static final String START = "tour_hall";
    private static final String TARGET = "workshop";
    private static final double SPEED = 2;
    private static final double NEAR = 0.7;

    /** How far the figure may be behind a duck on its way. */
    private static final double BEHIND = 0.4;

    private final SpaceServerTest server;
    private final Ducks ducks;
    private final TownPlace town;

    /** Steps between two looks of a duck for its viewers. */
    private static final int PHASES = 5;

    private static final int ROUNDS = 6;

    BedrockDuckChecks(SpaceServerTest server, Ducks ducks, TownPlace town) {
        this.server = server;
        this.ducks = ducks;
        this.town = town;
    }

    static boolean hasModels(Player player) {
        return player.getName().startsWith(PACK);
    }

    private static boolean isOnBedrock(Player player) {
        return player.getUniqueId().getMostSignificantBits() == 0;
    }

    void run() {
        this.server.check("each game and each pack gets its own figure of a duck", this::looks);
        this.server.check("a duck for one Bedrock player walks, and nothing of it stays", this::walks);
        this.server.check("a duck that ends while it looks around leaves no figure behind", this::ends);
    }

    private Location place(String spot) {
        return this.town.at(this.town.layout().spot(spot).orElseThrow()).orElseThrow();
    }

    private static List<Entity> parts(Location place) {
        return List.copyOf(place.getWorld()
                .getNearbyEntities(
                        place,
                        NEAR,
                        3,
                        NEAR,
                        part -> part.getPersistentDataContainer().has(Ducks.MARK)));
    }

    /** What somebody sees of the ducks here, without the carrier that takes the clicks. */
    private static List<Entity> seen(TestPlayer guest, Location place) throws Exception {
        return guest.act(() -> parts(place).stream()
                .filter(part -> guest.player().canSee(part))
                .filter(part -> !(part instanceof Chicken) || !part.isInvisible())
                .toList());
    }

    private static long count(List<Entity> parts, Class<? extends Entity> type) {
        return parts.stream().filter(type::isInstance).count();
    }

    private void looks() throws Exception {
        Location place = place(INVENTOR);
        Location beside = place.clone().add(1, 0, 0);
        try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, PACK + "Bedrock");
                BedrockPlayer old = BedrockPlayer.joined(this.server, "OldBedrock");
                TestPlayer java = TestPlayer.joined(this.server, PACK + "Java");
                TestPlayer plain = TestPlayer.joined(this.server, "PlainJava")) {
            for (TestPlayer guest : List.of(bedrock.client(), old.client(), java, plain)) guest.teleport(beside);
            eventually(
                    () -> {
                        List<Entity> figure = seen(bedrock.client(), place);
                        return figure.size() == 3
                                && count(figure, ArmorStand.class) == 2
                                && count(figure, TextDisplay.class) == 1;
                    },
                    "no model on Bedrock");
            for (TestPlayer guest : List.of(old.client(), plain)) {
                eventually(
                        () -> {
                            List<Entity> figure = seen(guest, place);
                            return figure.size() == 1 && count(figure, Chicken.class) == 1;
                        },
                        "no chicken without the pack");
            }
            eventually(
                    () -> {
                        List<Entity> figure = seen(java, place);
                        // The inventor is one model, with the marker
                        return figure.size() == 2 && count(figure, ItemDisplay.class) == 2;
                    },
                    "not the displays on Java");
            bedrock.client().act(() -> {
                isInPlace(place);
                return true;
            });
            taps(bedrock, place);
        }
        eventually(
                () -> this.server.at(
                        place,
                        () -> count(parts(place), ArmorStand.class) == 0
                                && count(parts(place), TextDisplay.class) == 0
                                && count(parts(place), Chicken.class) == 1),
                "a figure stays for nobody");
    }

    private static void isInPlace(Location place) {
        for (Entity part : parts(place)) {
            if (!(part instanceof ArmorStand stand)) continue;
            isTrue(stand.isMarker() && stand.isInvisible() && !stand.isPersistent(), "it is in the way");
            isTrue(!stand.isInsideVehicle(), "Geyser would seat it at another height");
            isTrue(stand.getLocation().distance(place) < 0.02, "it is at " + stand.getLocation());
            String model = stand.getEquipment()
                    .getItem(EquipmentSlot.HEAD)
                    .getItemMeta()
                    .getItemModel()
                    .getKey();
            isTrue(List.of("duck/bedrock/zahnrad", "town/marker/workshop").contains(model), "it wears " + model);
        }
    }

    /** On the invisible chicken, as the stand has no box. */
    private void taps(BedrockPlayer guest, Location place) throws Exception {
        guest.forget();
        guest.client().act(() -> {
            Entity carrier = parts(place).stream()
                    .filter(part -> part instanceof Chicken && part.isInvisible())
                    .findFirst()
                    .orElseThrow();
            isTrue(guest.player().canSee(carrier), "there is nothing to tap");
            guest.tap(carrier);
            return true;
        });
        guest.reads("Professor Zahnrad: ");
    }

    // region Walk
    /** As for a tour. */
    private void walks() throws Exception {
        Location place = place(START);
        Spot start = this.town.layout().spot(START).orElseThrow();
        try (BedrockPlayer guest = BedrockPlayer.joined(this.server, PACK + "Guest");
                BedrockPlayer other = BedrockPlayer.joined(this.server, PACK + "Other")) {
            guest.client().teleport(place.clone().add(1, 0, 0));
            other.client().teleport(place.clone().add(1, 0, 0));
            AtomicBoolean mayWalk = new AtomicBoolean();
            AtomicInteger ends = new AtomicInteger();
            DuckBody body = this.server.at(place, () -> {
                DuckBody.Person person = new DuckBody.Person(
                        Component.text("Guide"),
                        Townsfolk.FRIDOLIN.look(),
                        Townsfolk.FRIDOLIN.role().marker(),
                        player -> {});
                DuckBody made = DuckBody.spawn(
                        this.ducks,
                        person,
                        place,
                        player -> player.getUniqueId().equals(guest.client().id()),
                        true);
                made.appearTo(guest.player());
                Routes routes = new Routes(this.town.layout());
                DuckWalk walk = new DuckWalk(this.town, routes, start, place, SPEED);
                walk.goTo(this.town.layout().spot(TARGET).orElseThrow(), Routes.ON_FOOT);
                DuckActor actor = new DuckActor(this.ducks, made, walk, 0);
                made.live(task -> actor.play(mayWalk.get()), ends::incrementAndGet);
                return made;
            });
            try {
                follows(guest, other, body, mayWalk);
            } finally {
                body.remove();
            }
            eventually(() -> body.isGone() && ends.get() == 1, "it has ended " + ends + " times");
        }
    }

    /** Each of them looks for its viewers in another tick, so one of them does it in the tick it ends in. */
    private void ends() throws Exception {
        Location place = place(START);
        try (BedrockPlayer guest = BedrockPlayer.joined(this.server, PACK + "Guest")) {
            guest.client().teleport(place.clone().add(1, 0, 0));
            for (int round = 0; round < ROUNDS; round++) {
                List<DuckBody> bodies = this.server.at(
                        place,
                        () -> IntStream.range(0, PHASES)
                                .mapToObj(this::standing)
                                .toList());
                eventually(
                        () -> this.server.at(place, () -> count(parts(place), ArmorStand.class) >= 2 * PHASES),
                        "no figures");
                // Of two ticks only one is a step
                Thread.sleep(50 * (round % 2));
                bodies.forEach(DuckBody::remove);
                eventually(() -> bodies.stream().allMatch(DuckBody::isGone), "a duck stays");
            }
        }
        BaseChecks.patiently(
                () -> this.server.at(place, () -> count(parts(place), ArmorStand.class) == 0),
                "a figure stays without its duck");
    }

    /** @param phase steps it is ahead */
    private DuckBody standing(int phase) {
        Location place = place(START);
        DuckBody.Person person = new DuckBody.Person(
                Component.text("Guide"),
                Townsfolk.FRIDOLIN.look(),
                Townsfolk.FRIDOLIN.role().marker(),
                player -> {});
        DuckBody body = DuckBody.spawn(this.ducks, person, place, player -> true, false);
        Spot start = this.town.layout().spot(START).orElseThrow();
        DuckWalk walk = new DuckWalk(this.town, new Routes(this.town.layout()), start, place, SPEED);
        DuckActor actor = new DuckActor(this.ducks, body, walk, 0);
        for (int i = 0; i < phase; i++) actor.play(false);
        body.live(task -> actor.play(false), () -> {});
        return body;
    }

    private static void follows(BedrockPlayer guest, BedrockPlayer other, DuckBody body, AtomicBoolean mayWalk)
            throws Exception {
        eventually(() -> figure(guest, body) != null, "he does not see his duck");
        isTrue(figure(other, body) == null, "somebody else sees it");
        isTrue(leg(guest, body) == 0, "it does not stand");
        mayWalk.set(true);
        eventually(() -> leg(guest, body) == 15, "it does not waddle");
        Location before = guest.client().act(body::place);
        eventually(() -> guest.client().act(() -> body.place().distance(before) > 1.5), "the duck does not get on");
        mayWalk.set(false);
        eventually(() -> leg(guest, body) == 0, "it does not stop");
        eventually(
                () -> {
                    ArmorStand stand = figure(guest, body);
                    return stand != null
                            && guest.client().act(() -> stand.getLocation().distance(body.place()) < 0.02);
                },
                "the figure is somewhere else");
        List<Entity> parts = seenAround(guest, body);
        isTrue(count(parts, ArmorStand.class) == 2 && count(parts, TextDisplay.class) == 1, "it has " + parts);
        body.remove();
        eventually(() -> guest.client().act(() -> parts.stream().noneMatch(Entity::isValid)), "something stays");
    }

    private static List<Entity> seenAround(BedrockPlayer guest, DuckBody body) throws Exception {
        return guest.client()
                .act(() -> parts(body.place()).stream()
                        .filter(part -> guest.player().canSee(part))
                        .filter(part -> !(part instanceof Chicken))
                        .toList());
    }

    /** The one of Fridolin that somebody sees, never far from the duck. */
    private static ArmorStand figure(BedrockPlayer guest, DuckBody body) throws Exception {
        return guest.client()
                .act(() -> parts(body.place()).stream()
                        .filter(ArmorStand.class::isInstance)
                        .map(ArmorStand.class::cast)
                        .filter(stand -> guest.player().canSee(stand))
                        .filter(stand -> stand.getLocation().distance(body.place()) < BEHIND)
                        .filter(stand -> "duck/bedrock/fridolin"
                                .equals(stand.getEquipment()
                                        .getItem(EquipmentSlot.HEAD)
                                        .getItemMeta()
                                        .getItemModel()
                                        .getKey()))
                        .findFirst()
                        .orElse(null));
    }

    /** What the pack gets to know, -1 without a figure; while it quacks, it is something else. */
    private static int leg(BedrockPlayer guest, DuckBody body) throws Exception {
        ArmorStand stand = figure(guest, body);
        return stand == null
                ? -1
                : guest.client().act(() -> (int) stand.getLeftLegRotations().z());
    }
    // endregion
}
