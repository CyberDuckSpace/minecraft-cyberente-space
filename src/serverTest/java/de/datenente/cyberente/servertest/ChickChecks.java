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

import static de.datenente.cyberente.servertest.BedrockDuckChecks.PACK;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.Ducks;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;

/** The chicks that walk behind their mothers. In the town of {@link TownResidentChecks}. */
final class ChickChecks {

    /** Sets the time of the world. */
    interface Clock {

        void set(long time) throws Exception;
    }

    private static final String MOTHER = "Mama Hedda";
    private static final int CHICKS = 4;
    private static final Color LEMON = Color.fromRGB(0xFFD94A);
    private static final long NOON = 6000;
    private static final long MIDNIGHT = 18_000;

    /** From the mother to the last one in the row, and some more for one that waits or catches up. */
    private static final double ROW = 7;

    private static final double CHICK_HEIGHT = 0.7;
    private static final double BESIDE = 0.95;

    private final SpaceServerTest server;
    private final TownPlace town;
    private final Clock clock;

    ChickChecks(SpaceServerTest server, TownPlace town, Clock clock) {
        this.server = server;
        this.town = town;
        this.clock = clock;
    }

    void run() {
        this.server.check("chicks are only there while somebody sees their mother, one body each", this::comeAndGo);
        this.server.check("each game and each pack gets its own figure of a chick", this::looks);
        this.server.check("chicks walk behind their mother and never leave the ground", this::walk);
        this.server.check("a click makes a chick peep, and nothing harms it or is pressed by it", this::peep);
        this.server.check("now and then a chick peeps by itself", this::murmurs);
        this.server.check("at night the chicks sit beside their mother", this::sleep);
    }

    /** Somebody stands beside a mother, and her chicks are there. */
    void whileSeen(ThrowingRunnable action) throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, PACK + "Java")) {
            goTo(guest);
            eventually(() -> chicks().size() == CHICKS, "no chicks");
            action.run();
        }
    }

    interface ThrowingRunnable {

        void run() throws Exception;
    }

    // region Ducks
    private <T> T at(Callable<T> action) throws Exception {
        return this.server.at(middle(), action);
    }

    private Location middle() {
        return this.town.at(this.town.layout().spot("hall").orElseThrow()).orElseThrow();
    }

    private List<Entity> marked() {
        int radius = this.town.layout().radius() + 50;
        return List.copyOf(middle().getWorld()
                .getNearbyEntities(
                        middle(),
                        radius,
                        radius,
                        radius,
                        part -> part.getPersistentDataContainer().has(Ducks.MARK)));
    }

    private Chicken mother() throws Exception {
        return at(() -> marked().stream()
                .filter(part -> part.customName() != null
                        && PlainTextComponentSerializer.plainText()
                                .serialize(part.customName())
                                .equals(MOTHER))
                .map(Entity::getVehicle)
                .filter(Chicken.class::isInstance)
                .map(Chicken.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no " + MOTHER)));
    }

    private static boolean isCarrier(Entity part) {
        return part instanceof Chicken chicken && chicken.isInvisible();
    }

    /** What takes the clicks. */
    private static boolean isChick(Entity part) {
        return isCarrier(part) && Math.abs(part.getBoundingBox().getHeight() - CHICK_HEIGHT) < 0.01;
    }

    /** Those of this mother; the other families may be somewhere else. */
    private List<Chicken> chicks() throws Exception {
        Chicken mother = mother();
        return at(() -> near(mother));
    }

    private List<Chicken> near(Chicken mother) {
        return marked().stream()
                .filter(ChickChecks::isChick)
                .filter(chick -> chick.getLocation().distance(mother.getLocation()) < ROW)
                .filter(ChickChecks::isOfHers)
                .map(Chicken.class::cast)
                .toList();
    }

    /** By the color. */
    private static boolean isOfHers(Entity chick) {
        return chick.getPassengers().stream()
                .filter(ItemDisplay.class::isInstance)
                .map(display -> ((ItemDisplay) display).getItemStack().getItemMeta())
                .anyMatch(look -> look.getCustomModelDataComponent().getColors().contains(LEMON));
    }

    private static String modelOf(Entity carrier) {
        return carrier.getPassengers().stream()
                .filter(ItemDisplay.class::isInstance)
                .map(display ->
                        ((ItemDisplay) display).getItemStack().getItemMeta().getItemModel())
                .map(model -> model.getKey())
                .findFirst()
                .orElse("");
    }

    private void goTo(TestPlayer guest) throws Exception {
        Chicken mother = mother();
        guest.teleport(at(() -> mother.getLocation().add(1.5, 0.5, 0)));
    }
    // endregion

    private void comeAndGo() throws Exception {
        this.clock.set(MIDNIGHT);
        isAtHome();
        eventually(() -> at(() -> marked().stream().noneMatch(ChickChecks::isChick)), "chicks for nobody");
        int before = at(() -> marked().size());
        whileSeen(() -> {
            Thread.sleep(2000);
            List<Chicken> chicks = chicks();
            isTrue(chicks.size() == CHICKS, "there are " + chicks.size());
            at(() -> {
                for (Chicken chick : chicks) {
                    isTrue(!chick.isPersistent() && chick.isInvulnerable(), "it is saved or can be hurt");
                    isTrue(chick.getPassengers().size() == 1, "it carries " + chick.getPassengers());
                    Entity display = chick.getPassengers().getFirst();
                    isTrue(!display.isPersistent() && display.customName() == null, "it is saved or has a name");
                    Vector seat = display.getLocation()
                            .toVector()
                            .subtract(chick.getLocation().toVector());
                    // As in DuckSize, or the chicks would float
                    isTrue(seat.distance(new Vector(0, 0.7, -0.1)) < 0.02, "it is at " + seat);
                }
                return null;
            });
            Chicken first = chicks.getFirst();
            at(() -> {
                first.remove();
                return null;
            });
            eventually(() -> chicks().size() == CHICKS && !chicks().contains(first), "a removed one stays away");
        });
        BaseChecks.patiently(() -> at(() -> marked().size()) == before, "something stays for nobody");
    }

    private void looks() throws Exception {
        try (TestPlayer java = TestPlayer.joined(this.server, PACK + "Java");
                TestPlayer plain = TestPlayer.joined(this.server, "PlainJava");
                BedrockPlayer bedrock = BedrockPlayer.joined(this.server, PACK + "Bedrock");
                BedrockPlayer old = BedrockPlayer.joined(this.server, "OldBedrock")) {
            for (TestPlayer guest : List.of(java, plain, bedrock.client(), old.client())) goTo(guest);
            eventually(
                    () -> seen(
                                    java,
                                    ItemDisplay.class,
                                    part -> modelOf(part.getVehicle()).equals("duck/chick"))
                            == CHICKS,
                    "no model on Java");
            isTrue(seen(java, Chicken.class, part -> !isCarrier(part)) == 0, "a chicken with the pack");
            eventually(
                    () -> seen(
                                    bedrock.client(),
                                    ArmorStand.class,
                                    part -> ((ArmorStand) part)
                                            .getEquipment()
                                            .getHelmet()
                                            .getItemMeta()
                                            .getItemModel()
                                            .getKey()
                                            .equals("duck/bedrock/chick_lemon"))
                            == CHICKS,
                    "no model on Bedrock");
            isTrue(seen(bedrock.client(), TextDisplay.class, part -> true) == 1, "a chick has a name");
            for (TestPlayer guest : List.of(plain, old.client())) {
                eventually(
                        () -> seen(
                                        guest,
                                        Chicken.class,
                                        part -> !isCarrier(part)
                                                && !((Chicken) part).isAdult()
                                                && ((Chicken) part).getAgeLock()
                                                && part.customName() == null)
                                == CHICKS,
                        "no chick of the game without the pack");
            }
        }
    }

    private interface Which {

        boolean test(Entity part);
    }

    /** How many of these somebody sees close to the mother. */
    private long seen(TestPlayer guest, Class<? extends Entity> type, Which which) throws Exception {
        Chicken mother = mother();
        return at(() -> marked().stream()
                .filter(type::isInstance)
                .filter(part -> part.getLocation().distance(mother.getLocation()) < 3)
                .filter(part -> guest.player().canSee(part))
                .filter(which::test)
                .count());
    }

    private void walk() throws Exception {
        this.clock.set(NOON);
        try (TestPlayer guest = TestPlayer.joined(this.server, PACK + "Java")) {
            goTo(guest);
            Chicken mother = mother();
            Vector start = at(() -> mother.getLocation().toVector());
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
            int inRow = 0;
            while (inRow < 10) {
                isTrue(System.nanoTime() < end, "only " + inRow + " times in a row");
                Thread.sleep(200);
                inRow += at(() -> isInRow(mother, start)) ? 1 : 0;
                if (at(() -> mother.getLocation().distance(guest.player().getLocation())) > 20) goTo(guest);
            }
        }
    }

    private boolean isInRow(Chicken mother, Vector start) {
        List<Chicken> chicks = near(mother);
        for (Chicken chick : chicks) {
            Location feet = chick.getLocation();
            isTrue(!feet.clone().add(0, 0.5, 0).getBlock().getType().isOccluding(), "in a wall: " + feet);
            boolean isInTheAir = feet.getBlock().isEmpty()
                    && feet.clone().subtract(0, 0.8, 0).getBlock().isEmpty();
            isTrue(!isInTheAir, "in the air: " + feet);
        }
        if (chicks.size() != CHICKS || mother.getLocation().toVector().distance(start) < 8) return false;
        List<Double> behind = chicks.stream()
                .map(chick -> chick.getLocation().distance(mother.getLocation()))
                .sorted(Comparator.naturalOrder())
                .toList();
        // Around a corner it is less than along the way
        for (int i = 0; i < CHICKS; i++) if (behind.get(i) > 1.3 + i * 0.65) return false;
        return behind.getFirst() > 0.7 && behind.getLast() > 2;
    }

    private void peep() throws Exception {
        this.clock.set(MIDNIGHT);
        isAtHome();
        try (TestPlayer guest = TestPlayer.joined(this.server, PACK + "Java")) {
            goTo(guest);
            eventually(() -> chicks().size() == CHICKS, "no chicks");
            BaseChecks.patiently(() -> isAsleep(), "they do not sit");
            Chicken chick = chicks().getFirst();
            guest.act(() -> {
                guest.rightClick(chick);
                return true;
            });
            eventually(() -> List.of(7, 8).contains(at(() -> frame(chick))), "its bill stays shut");
            eventually(() -> at(() -> frame(chick)) == 9, "it does not sit down again");
            at(() -> {
                chick.damage(5, guest.player());
                isTrue(
                        chick.getHealth()
                                == chick.getAttribute(Attribute.MAX_HEALTH).getValue(),
                        "it is hurt");
                return null;
            });
            plate(chick);
        }
    }

    /** By day. Ducks quack lower, and a click is louder. */
    private void murmurs() throws Exception {
        this.clock.set(NOON);
        try (TestPlayer guest = TestPlayer.joined(this.server, PACK + "Java")) {
            goTo(guest);
            guest.act(() -> {
                guest.forgetPackets();
                return true;
            });
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(150);
            Chicken mother = mother();
            while (!guest.act(() -> hasHeardAMurmur(guest))) {
                isTrue(System.nanoTime() < end, "nothing to hear");
                Thread.sleep(500);
                if (at(() -> mother.getLocation().distance(guest.player().getLocation())) > 10) goTo(guest);
            }
        }
    }

    private static boolean hasHeardAMurmur(TestPlayer guest) throws ReflectiveOperationException {
        for (Object sent : guest.packets().toList()) {
            if (!sent.getClass().getSimpleName().equals("ClientboundSoundPacket")) continue;
            float volume = (float) TestPlayer.call(sent, "getVolume");
            float pitch = (float) TestPlayer.call(sent, "getPitch");
            if (volume < 0.3 && pitch >= 1.7) return true;
        }
        return false;
    }

    /** A plate below it stays up. */
    private void plate(Chicken chick) throws Exception {
        Block block = at(() -> {
            Block feet = chick.getLocation().getBlock();
            feet.setType(Material.STONE_PRESSURE_PLATE);
            return feet;
        });
        try {
            for (int i = 0; i < 10; i++) {
                Thread.sleep(100);
                isTrue(at(() -> block.getBlockPower()) == 0, "it presses the plate");
            }
        } finally {
            at(() -> {
                block.setType(Material.AIR);
                return null;
            });
        }
    }

    /** What the pack shows. */
    private static int frame(Chicken chick) {
        ItemDisplay display = (ItemDisplay) chick.getPassengers().getFirst();
        return Math.round(display.getItemStack()
                        .getItemMeta()
                        .getCustomModelDataComponent()
                        .getFloats()
                        .getFirst()
                * 16);
    }

    private void sleep() throws Exception {
        this.clock.set(MIDNIGHT);
        isAtHome();
        whileSeen(() -> BaseChecks.patiently(() -> isAsleep(), "they are not beside her"));
        this.clock.set(NOON);
        BaseChecks.patiently(
                () -> at(() -> marked().stream().noneMatch(ChickChecks::isChick)), "chicks stay for nobody");
    }

    private boolean isAsleep() throws Exception {
        Chicken mother = mother();
        return at(() -> {
            List<Chicken> chicks = near(mother);
            return chicks.size() == CHICKS
                    && chicks.stream()
                            .allMatch(chick -> frame(chick) == 9
                                    && Math.abs(chick.getLocation().distance(mother.getLocation()) - BESIDE) < 0.05);
        });
    }

    private void isAtHome() throws Exception {
        List<Location> doors = this.town.layout().spots(Kind.DOOR).stream()
                .map(door -> this.town.at(door).orElseThrow())
                .toList();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        Chicken mother = mother();
        while (at(() -> doors.stream().noneMatch(door -> door.distance(mother.getLocation()) < 0.1))) {
            isTrue(System.nanoTime() < end, "she does not go home");
            Thread.sleep(200);
        }
    }
}
