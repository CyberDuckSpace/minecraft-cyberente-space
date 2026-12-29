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
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.vehicles.ShipItems;
import de.datenente.cyberente.space.vehicles.ShipKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The levels of weapons and ships as they are saved in the items. Nobody is there to buy them. */
final class UpgradeChecks {

    private static final String HELP = "Traktorstrahl aufrüsten";

    private final SpaceServerTest server;

    UpgradeChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        this.server.check("the levels are switched on and off", this::switches);
        this.server.check("the levels are written and have no mistakes", () -> {
            Path folder =
                    JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(Files.readString(folder.resolve("upgrades.json")).contains("tractor_beam"), "not complete");
            isTrue(!Files.readString(Path.of("logs/latest.log")).contains("upgrades.json:"), "a bundled mistake");
        });
        this.server.check("tools keep their level", () -> this.server.onServer(this::tools));
        this.server.check("ships keep the level of their beam", () -> this.server.onServer(this::ships));
    }

    private void switches() throws Exception {
        for (String feature : List.of("suit", "suit_modules", "guns")) this.server.space("enable " + feature);
        isTrue(!this.server.answer("cyberente help suit").contains(HELP), "the help is there before");
        this.server.space("enable upgrades");
        eventually(() -> this.server.answer("cyberente help suit").contains(HELP), "no help");
        for (String feature : List.of("upgrades", "guns", "suit_modules", "suit")) {
            this.server.space("disable " + feature);
        }
        eventually(() -> items().create(LaserGun.ID).isEmpty(), "still on");
    }

    private static ExtraItems items() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
    }

    private static ItemStack saved(ItemStack item) {
        return ItemStack.deserializeBytes(item.serializeAsBytes());
    }

    private static boolean shows(ItemStack item, String text) {
        return Objects.requireNonNullElse(item.lore(), List.<Component>of()).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .anyMatch(line -> line.contains(text));
    }

    private boolean tools() {
        LaserGun gun = new LaserGun(this.server.texts());
        GravityLaser laser = new GravityLaser(this.server.texts());
        for (LeveledItem tool : List.of(gun, laser)) {
            ItemStack plain = tool == gun ? gun.create() : laser.create();
            plain.addUnsafeEnchantment(Enchantment.LOOTING, 1);
            ItemStack better = saved(tool.withLevel(plain, 2));
            isTrue(tool.takesLevel(better) && tool.level(better) == 2, "level " + tool.level(better));
            isTrue(tool.level(plain) == 0, "the old one has changed");
            isTrue(shows(better, "Stufe 2") && !shows(plain, "Stufe"), "lore " + better.lore());
            isTrue(better.containsEnchantment(Enchantment.LOOTING), "the enchantment is lost");
            ItemStack best = tool.withLevel(better, 3);
            isTrue(shows(best, "Stufe 3") && !shows(best, "Stufe 2"), "lore " + best.lore());
        }
        isTrue(!gun.takesLevel(gun.lend("somebody:1")), "a lent gun gets better");
        isTrue(!gun.takesLevel(laser.create()), "it takes other tools");
        return true;
    }

    private boolean ships() {
        ShipItems all = new ShipItems(this.server.texts(), feature -> true);
        ShipItems withoutBeams = new ShipItems(this.server.texts(), feature -> feature != Feature.TRACTOR_BEAM);
        for (ShipKind kind : List.of(ShipKind.UFO, ShipKind.RESCUE, ShipKind.FREIGHTER)) {
            ItemStack plain = all.create(kind, "pink");
            isTrue(all.takesLevel(plain), kind + " has no beam");
            isTrue(withoutBeams.takesLevel(plain) == (kind == ShipKind.UFO), kind + " while the beams are off");
            ItemStack better = saved(all.withLevel(plain, 1));
            isTrue(all.level(better) == 1 && all.level(plain) == 0, kind + " has level " + all.level(better));
            isTrue(shows(better, "Traktorstrahl: Stufe 1"), "lore " + better.lore());
            isTrue(shows(better, "Farbe"), "the colour is lost: " + better.lore());
            isTrue(better.getMaxStackSize() == 1, "can be stacked");
        }
        isTrue(!all.takesLevel(all.create(ShipKind.SCOUT)), "the scout has a beam");
        isTrue(all.create(ShipKind.UFO).isSimilar(saved(all.create(ShipKind.UFO))), "usual ones do not stack");
        return true;
    }
}
