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
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.stationchest.ChestDatabase;
import de.datenente.cyberente.space.stationchest.ChestOrder;
import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import de.datenente.cyberente.space.stationchest.PageKey;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;
import org.hibernate.Session;

/** The window of the chest all players of a station share, with a player who is faster than the database. */
final class StationChestWindowChecks {

    private static final ItemStack DIAMOND = ItemStack.of(Material.DIAMOND);
    private static final ItemStack DIRT = ItemStack.of(Material.DIRT);
    private static final String TABLE = "space_station_chest";
    private static final String GROUP = "test";

    /** The clicks are done in the tick after. */
    private static final int SOME_TICKS = 300;

    private final SpaceServerTest server;
    private final Location chest;
    private final Object desk;
    private final ChestDatabase database;

    /** @param chest where a player can reach it */
    StationChestWindowChecks(SpaceServerTest server, Location chest) throws Exception {
        this.server = server;
        this.chest = chest;
        Object module = read(read(JavaPlugin.getPlugin(CyberEnteSpace.class), "trade"), "stationChest");
        this.desk = read(module, "desk");
        this.database = (ChestDatabase) read(this.desk, "database");
    }

    private static Object read(Object owner, String name) throws ReflectiveOperationException {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    void run() throws Exception {
        this.server.space("enable storage");
        this.server.space("enable " + Feature.STATION_CHEST.word());
        try (TestPlayer guest = TestPlayer.joined(this.server, "ChestGuest")) {
            this.server.check("fast clicks in a station chest are seen at once and done in turn", () -> fast(guest));
            this.server.check("a station chest shows the truth after a refused click", () -> refused(guest));
            this.server.check("a station chest without its database keeps what is on the way", () -> failing(guest));
            this.server.check("only some see the history of a station chest", () -> history(guest));
            this.server.check("waiting clicks end with the window of a station chest", () -> leaves(guest));
        } finally {
            this.server.space("disable " + Feature.STATION_CHEST.word());
            this.server.space("disable storage");
        }
    }

    private void history(TestPlayer guest) throws Exception {
        String button = "Verlauf";
        isTrue(!menu(guest).contains(button), "everybody sees the history");
        PermissionAttachment right =
                guest.act(() -> guest.player().addAttachment(this.server, "cyberente.storage.history", true));
        isTrue(menu(guest).contains(button), "no history with the permission");
        guest.act(() -> {
            right.remove();
            return true;
        });
    }

    /** What the chest itself shows. */
    private String menu(TestPlayer guest) throws Exception {
        String dialog = "ClientboundShowDialogPacket";
        guest.teleport(this.chest.clone().add(0.5, 1, 0.5));
        guest.act(() -> {
            guest.forgetPackets();
            guest.rightClick(this.chest.getBlock());
            return true;
        });
        eventually(() -> guest.act(() -> guest.got(dialog)), "no menu");
        return guest.act(() -> guest.content(dialog));
    }

    // region Help
    /** With diamonds and dirt in the first slots, in front of a new page. */
    private PageKey opened(TestPlayer guest, int diamonds, int dirt) throws Exception {
        guest.teleport(this.chest.clone().add(0.5, 1, 0.5));
        PageKey page = new PageKey("test:" + UUID.randomUUID(), 1);
        guest.act(() -> {
            guest.player().getInventory().clear();
            guest.player().getInventory().setItem(0, DIAMOND.asQuantity(diamonds));
            guest.player().getInventory().setItem(1, DIRT.asQuantity(dirt));
            return true;
        });
        open(guest, page);
        return page;
    }

    private void open(TestPlayer guest, PageKey page) throws Exception {
        Method open = this.desk
                .getClass()
                .getDeclaredMethod("open", Player.class, PageKey.class, Component.class, Location.class);
        open.setAccessible(true);
        // The window of another page is there until the new one comes, and clicks in it still count
        Inventory before = guest.act(guest::window);
        guest.act(() -> open.invoke(this.desk, guest.player(), page, Component.text("test"), this.chest));
        eventually(
                () -> guest.act(
                        () -> guest.window().getSize() == 54 && !guest.window().equals(before)),
                "no window");
    }

    private void put(PageKey page, ItemStack item) throws Exception {
        ChestOrder order = new ChestOrder(UUID.randomUUID(), GROUP, page, Kind.PUT, 0, item);
        await(this.database.trade(UUID.randomUUID(), "Other", order));
    }

    private int saved(PageKey page, ItemStack item) throws Exception {
        return Arrays.stream(await(this.database.view(page)).orElseThrow().items())
                .filter(item::isSimilar)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    /** What is in the window and in the own inventory. */
    private record Seen(int chestDiamonds, int chestDirt, int ownDiamonds, int ownDirt) {}

    private static Seen look(TestPlayer guest) throws Exception {
        return guest.act(() -> {
            Inventory window = guest.window();
            return new Seen(
                    TestPlayer.count(window, DIAMOND),
                    TestPlayer.count(window, DIRT),
                    guest.count(DIAMOND),
                    guest.count(DIRT));
        });
    }

    private static void sees(TestPlayer guest, Seen expected) throws Exception {
        Seen[] last = new Seen[1];
        try {
            eventually(() -> expected.equals(last[0] = look(guest)), "");
        } catch (AssertionError late) {
            throw new AssertionError(last[0] + " instead of " + expected, late);
        }
    }

    /** As another server that is busy with this page: nobody else gets an answer about it before {@link #close}. */
    private final class Busy implements AutoCloseable {

        private final CountDownLatch isOver = new CountDownLatch(1);
        private final CompletableFuture<?> work;

        /** @param last done at the end; null for nothing */
        private Busy(PageKey page, String last) throws Exception {
            CompletableFuture<Boolean> isBusy = new CompletableFuture<>();
            this.work = StationChestWindowChecks.this.database.supplyAsync("keep a page busy", session -> {
                change(session, "UPDATE " + TABLE + " SET paid = paid + 1 WHERE base = :base", page);
                isBusy.complete(true);
                try {
                    isTrue(this.isOver.await(30, TimeUnit.SECONDS), "nobody ends it");
                } catch (InterruptedException stopped) {
                    throw new IllegalStateException(stopped);
                }
                if (last != null) change(session, last, page);
                return true;
            });
            await(isBusy);
        }

        private static void change(Session session, String sql, PageKey page) {
            is(
                    1,
                    session.createNativeMutationQuery(sql)
                            .setParameter("base", page.base())
                            .executeUpdate(),
                    "changed pages");
        }

        @Override
        public void close() throws Exception {
            this.isOver.countDown();
            await(this.work);
        }
    }
    // endregion

    private void fast(TestPlayer guest) throws Exception {
        PageKey page = opened(guest, 10, 5);
        try (Busy busy = new Busy(page, null)) {
            guest.act(() -> {
                guest.click(guest.ownSlot(0));
                guest.shiftClick(guest.ownSlot(1));
                return true;
            });
            // The diamonds are shown already, the dirt waits where it is
            sees(guest, new Seen(10, 0, 0, 5));
            guest.act(() -> {
                guest.click(0);
                return true;
            });
            Thread.sleep(SOME_TICKS);
            is(new Seen(10, 0, 0, 5), look(guest));
        }
        // All three, one after the other
        sees(guest, new Seen(0, 5, 10, 0));
        is(0, saved(page, DIAMOND), "diamonds in the database");
        is(5, saved(page, DIRT), "dirt in the database");
        is(3, await(this.database.history(page.base())).size(), "entries in the history");
        try (Busy busy = new Busy(page, null)) {
            guest.act(() -> {
                guest.click(1);
                return true;
            });
            // Out of the chest for the eye, but nobody has it before the database says so
            sees(guest, new Seen(0, 0, 10, 0));
            Thread.sleep(SOME_TICKS);
            is(new Seen(0, 0, 10, 0), look(guest));
        }
        sees(guest, new Seen(0, 0, 10, 5));
    }

    /** Somebody on another server takes all of it first. */
    private void refused(TestPlayer guest) throws Exception {
        PageKey page = opened(guest, 10, 5);
        guest.act(() -> {
            guest.player().closeInventory();
            guest.forgetPackets();
            return true;
        });
        put(page, DIAMOND.asQuantity(20));
        open(guest, page);
        sees(guest, new Seen(20, 0, 10, 5));
        String empty = "UPDATE " + TABLE + " SET contents = NULL, stacks = 0, version = version + 1 WHERE base = :base";
        try (Busy busy = new Busy(page, empty)) {
            guest.act(() -> {
                guest.click(0);
                guest.click(guest.ownSlot(1));
                return true;
            });
            sees(guest, new Seen(0, 0, 10, 5));
        }
        // The click after it still counts
        sees(guest, new Seen(0, 5, 10, 0));
        isTrue(guest.act(guest::chat).contains("schneller"), "nobody says why");
        is(5, saved(page, DIRT), "dirt in the database");
    }

    private void rename(String from, String to) throws Exception {
        await(this.database.supplyAsync(
                "rename a table",
                session -> session.createNativeMutationQuery("RENAME TABLE " + from + " TO " + to)
                        .executeUpdate()));
    }

    private void failing(TestPlayer guest) throws Exception {
        PageKey page = opened(guest, 10, 5);
        this.server.expectErrors(page.base());
        rename(TABLE, TABLE + "_away");
        try {
            guest.act(() -> {
                guest.forgetPackets();
                guest.click(guest.ownSlot(0));
                guest.click(guest.ownSlot(1));
                return true;
            });
            eventually(() -> guest.act(guest::chat).contains("Nichts geht verloren"), "nobody says it");
            // The diamonds are on their way, and the next click is forgotten
            sees(guest, new Seen(0, 0, 0, 5));
        } finally {
            rename(TABLE + "_away", TABLE);
        }
        // He tries it again, with a click on nothing
        guest.act(() -> {
            guest.click(guest.ownSlot(5));
            return true;
        });
        sees(guest, new Seen(10, 0, 0, 5));
        is(10, saved(page, DIAMOND), "diamonds in the database");
        is(0, saved(page, DIRT), "dirt in the database");
    }

    @FunctionalInterface
    private interface Way {
        void leave() throws Exception;
    }

    private void leaves(TestPlayer guest) throws Exception {
        // It is there already: the database adds no page next to one that is busy
        PageKey other = opened(guest, 0, 0);
        List<Way> ways = List.of(
                () -> guest.act(() -> {
                    guest.player().closeInventory();
                    return true;
                }),
                // Another page
                () -> open(guest, other),
                () -> {
                    guest.quit();
                    guest.join();
                },
                () -> {
                    guest.die();
                    guest.respawn();
                });
        for (Way way : ways) {
            PageKey page = opened(guest, 10, 5);
            try (Busy busy = new Busy(page, null)) {
                guest.act(() -> {
                    guest.click(guest.ownSlot(0));
                    guest.click(guest.ownSlot(1));
                    return true;
                });
                sees(guest, new Seen(10, 0, 0, 5));
                way.leave();
            }
            eventually(() -> saved(page, DIAMOND) == 10, "the diamonds do not arrive");
            Thread.sleep(SOME_TICKS);
            is(0, saved(page, DIRT), "dirt in the database, way " + ways.indexOf(way));
            is(0, guest.act(() -> guest.count(DIAMOND)), "diamonds come back");
        }
    }
}
