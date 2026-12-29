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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.gear.CombatItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Husk;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Energy blade, energy shield, ration and med kit, as far as they need no player. */
final class CombatChecks {

    private static final NamespacedKey LASER = new NamespacedKey("cyberente", "laser");
    private static final double DAMAGE = 6;
    private static final int HEIGHT = 200;

    /** A shield only stops something a moment after it is raised. */
    private static final long RAISED_MILLIS = 600;

    private final SpaceServerTest server;

    CombatChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static ExtraItems items() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
    }

    private static Optional<ItemStack> create(CombatItem kind) {
        return items().create(kind.id());
    }

    void run() {
        this.server.check("the things for fights are switched on", () -> {
            for (CombatItem kind : CombatItem.values())
                isTrue(create(kind).isEmpty(), kind + " is there while it is off");
            this.server.space("enable moon");
            this.server.space("enable combat_gear");
            eventually(() -> create(CombatItem.BLADE).isPresent(), "still off");
        });
        this.server.check(
                "each one is what it was made from, only better",
                () -> this.server.onServer(() -> {
                    for (CombatItem kind : CombatItem.values()) {
                        isTrue(kind.is(create(kind).orElseThrow()), kind + " has no mark");
                    }
                    ItemStack medKit = create(CombatItem.MED_KIT).orElseThrow();
                    isTrue(!medKit.hasData(DataComponentTypes.CONSUMABLE), "the med kit is eaten");
                    isTrue(
                            create(CombatItem.SHIELD).orElseThrow().getData(DataComponentTypes.MAX_DAMAGE) > 336,
                            "weak shield");
                    return true;
                }));
        this.server.check("an enchanted sword becomes an enchanted blade, a blade nothing", this::isCrafted);
        this.server.check("only the energy shield stops lasers", this::stopsLasers);
        this.server.check("the things for fights are switched off", () -> {
            this.server.space("disable combat_gear");
            eventually(() -> create(CombatItem.BLADE).isEmpty(), "still on");
        });
    }

    private ItemStack craft(ItemStack sword) throws Exception {
        ItemStack crystal = items().create("moon_crystal").orElseThrow();
        ItemStack[] grid = {null, crystal, null, null, sword, null, null, ItemStack.of(Material.REDSTONE), null};
        return this.server.onServer(() -> this.server
                .getServer()
                .craftItem(grid, this.server.getServer().getWorlds().getFirst()));
    }

    private void isCrafted() throws Exception {
        ItemStack sword = ItemStack.of(Material.IRON_SWORD);
        sword.addEnchantment(Enchantment.SHARPNESS, 2);
        ItemStack blade = craft(sword);
        isTrue(CombatItem.BLADE.is(blade), "crafted " + blade);
        isTrue(blade.getEnchantmentLevel(Enchantment.SHARPNESS) == 2, "the enchantment is lost");
        ItemStack again = craft(blade);
        isTrue(again == null || again.isEmpty(), "crafted again: " + again);
    }

    private void stopsLasers() throws Exception {
        isTrue(
                RegistryAccess.registryAccess()
                                .getRegistry(RegistryKey.DAMAGE_TYPE)
                                .get(LASER)
                        != null,
                "the datapack has no laser");
        AtomicBoolean pierces = new AtomicBoolean(true);
        HitRules rules = new HitRules(place -> false, player -> Optional.empty(), pierces::get, target -> 1);
        isTrue(isHurt(rules, ItemStack.of(Material.SHIELD)), "a normal shield stops a laser");
        isTrue(!isHurt(rules, create(CombatItem.SHIELD).orElseThrow()), "the energy shield does not stop it");
        pierces.set(false);
        isTrue(!isHurt(rules, ItemStack.of(Material.SHIELD)), "while it is off a normal shield is enough");
    }

    /** A husk holds the shield towards another one that shoots at it. */
    private boolean isHurt(HitRules rules, ItemStack shield) throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location place = new Location(world, 104.5, HEIGHT, 88.5, 0, 0);
        await(world.getChunkAtAsync(place));
        Husk target = this.server.at(place, () -> husk(place));
        Husk shooter = this.server.at(place, () -> husk(place.clone().add(0, 0, 5)));
        try {
            this.server.at(place, () -> {
                target.getEquipment().setItemInMainHand(shield);
                target.startUsingItem(EquipmentSlot.HAND);
                return true;
            });
            Thread.sleep(RAISED_MILLIS);
            return this.server.at(place, () -> {
                double before = target.getHealth();
                rules.hurtByLaser(shooter, target, DAMAGE);
                return target.getHealth() < before;
            });
        } finally {
            this.server.at(place, () -> {
                target.remove();
                shooter.remove();
                return true;
            });
        }
    }

    private static Husk husk(Location place) {
        return place.getWorld().spawn(place, Husk.class, false, husk -> {
            husk.setAdult();
            husk.setAI(false);
            husk.setGravity(false);
            husk.setSilent(true);
            husk.setRemoveWhenFarAway(false);
        });
    }
}
