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
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.vacuum.Vacuum;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** No air on the moon: the warning, the lent helmet, and that it kills only once. */
final class VacuumChecks {

    private static final String WARNING = "Keine Luft!";

    /** Far outside of every zone. */
    private static final int FAR = 1500;

    private static final int HIGH = 200;

    /** Over the roof of the station, still in its zone. */
    private static final int ABOVE = 25;

    private final SpaceServerTest server;
    private final World moon;
    private final World lobby;

    VacuumChecks(SpaceServerTest server, World moon, World lobby) {
        this.server = server;
        this.moon = moon;
        this.lobby = lobby;
    }

    void run() {
        Location far = new Location(this.moon, FAR, HIGH, FAR);
        this.server.check("without the switch nobody needs a suit on the moon", () -> {
            isTrue(!this.server.answer("cyberente help moon").contains("Leihhelm"), "there is help");
            try (TestPlayer player = TestPlayer.joined(this.server, "Atmer")) {
                player.teleport(far);
                // The greeting of the moon comes from the same task
                eventually(() -> player.act(player::chat).contains("Erfolgreich in"), "no greeting");
                isTrue(!player.act(() -> wearsHelmet(player.player())), "a helmet is lent");
            }
        });
        this.server.check("the switch warns outside and lends a helmet, which goes back at the end", () -> {
            this.server.space("enable " + Feature.VACUUM.word());
            try (TestPlayer player = TestPlayer.joined(this.server, "Atmer")) {
                player.teleport(far);
                eventually(() -> player.act(() -> wearsHelmet(player.player())), "no helmet is lent");
                takeOff(player);
                eventually(() -> player.act(player::titles).contains(WARNING), "no warning without a helmet");
                player.teleport(this.lobby);
                eventually(
                        () -> player.act(() -> !player.player().getInventory().contains(Material.LEATHER_HELMET)),
                        "the helmet stays");
            }
        });
        this.server.check("in the station there is a warning, and its people lend a helmet", this::askLuna);
        this.server.check("the air runs out, but nobody dies of it twice in a row", () -> suffocate(far));
        this.server.check("the switch goes off again", () -> {
            this.server.space("disable " + Feature.VACUUM.word());
            isTrue(!this.server.answer("cyberente help moon").contains("Leihhelm"), "there is still help");
        });
    }

    private void askLuna() throws Exception {
        this.server.space("enable missions");
        int[] middle = this.server.onServer(() -> this.moon
                .getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
        Location above = new Location(this.moon, middle[0] + 0.5, middle[1] + ABOVE, middle[2] + 0.5);
        // See StationBlueprint
        Location luna = new Location(this.moon, middle[0] + 5.5, middle[1] + 1, middle[2] - 4.5);
        try (TestPlayer player = TestPlayer.joined(this.server, "Besucher")) {
            player.teleport(above);
            eventually(() -> player.act(player::titles).contains(WARNING), "no warning in the zone");
            isTrue(!player.act(() -> wearsHelmet(player.player())), "a helmet is lent without asking");
            player.teleport(luna.clone().add(0, 0, 1.5));
            eventually(
                    () -> player.act(() -> {
                        for (Villager person : luna.getNearbyEntitiesByType(Villager.class, 1))
                            player.rightClick(person);
                        return wearsHelmet(player.player());
                    }),
                    "Luna lends no helmet");
        }
        this.server.space("disable missions");
    }

    /** With rules of its own, so it takes not so long. */
    private void suffocate(Location far) throws Exception {
        this.server.space("disable " + Feature.VACUUM.word());
        Vacuum vacuum = new Vacuum(this.server.texts(), () -> true, place -> false, new Vacuum.Settings(2, 1));
        Bukkit.getPluginManager().registerEvents(vacuum, this.server);
        try (TestPlayer player = TestPlayer.joined(this.server, "Taucher")) {
            player.teleport(far);
            player.act(() -> {
                Player body = player.player();
                body.setGameMode(GameMode.SURVIVAL);
                body.setInvulnerable(false);
                // As when his client has accepted the teleport: until then nothing hurts
                TestPlayer.call(player.handle(), "hasChangedDimension");
                int full = body.getRemainingAir();
                vacuum.update(body, false);
                body.setNoDamageTicks(0);
                isTrue(body.getRemainingAir() == full, "the air runs out at once");
                vacuum.update(body, false);
                isTrue(body.getRemainingAir() == full / 2, "air: " + body.getRemainingAir());
                player.tick();
                isTrue(body.getRemainingAir() <= full / 2, "the game gives the air back");
                vacuum.update(body, true);
                vacuum.update(body, false);
                vacuum.update(body, false);
                isTrue(body.getHealth() == 20, "hurt too early: " + body.getHealth());
                vacuum.update(body, false);
                isTrue(body.getHealth() == 18, "not hurt: " + body.getHealth());
                body.setNoDamageTicks(0);
                body.setHealth(1);
                vacuum.update(body, false);
                isTrue(body.isDead(), "still alive");
                return true;
            });
            player.respawn();
            player.teleport(far);
            player.act(() -> {
                Player body = player.player();
                body.setInvulnerable(false);
                // As when his client has accepted the teleport: until then nothing hurts
                TestPlayer.call(player.handle(), "hasChangedDimension");
                for (int second = 0; second < 6; second++) vacuum.update(body, false);
                isTrue(body.getHealth() == 20, "hurt again after the death");
                return true;
            });
        } finally {
            HandlerList.unregisterAll(vacuum);
        }
    }

    private static boolean wearsHelmet(Player player) {
        ItemStack helmet = player.getInventory().getHelmet();
        return SuitItems.pieceOf(helmet) == SuitPiece.HELMET;
    }

    private static void takeOff(TestPlayer player) throws Exception {
        player.act(() -> {
            ItemStack helmet = player.player().getInventory().getHelmet();
            player.player().getInventory().setHelmet(null);
            player.player().getInventory().setItem(20, helmet);
            return true;
        });
    }
}
