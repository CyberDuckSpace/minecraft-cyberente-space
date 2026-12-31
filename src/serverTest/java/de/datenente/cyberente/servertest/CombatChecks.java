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
import static de.datenente.cyberente.servertest.SpaceServerTest.nearby;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.combat.gear.CombatItem;
import de.datenente.cyberente.space.combat.gear.EnergyBlade;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.upgrades.BladePower;
import de.datenente.cyberente.space.upgrades.DeviceValue;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.UpgradeConfig;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Crafter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Energy blade, energy shield, ration and med kit, as far as they need no player. */
final class CombatChecks {

    private static final NamespacedKey LASER = new NamespacedKey("cyberente", "laser");
    private static final double DAMAGE = 6;
    private static final int HEIGHT = 200;

    /** A shield only stops something a moment after it is raised (ticks). */
    private static final int RAISED_TICKS = 6;

    /** Long enough for a crafter that is switched on. */
    private static final long CRAFTER_MILLIS = 1000;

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
            this.server.space("enable " + Feature.COMBAT_GEAR.word());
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
        this.server.check("the energy blade gets better", () -> this.server.onServer(this::isImproved));
        this.server.check("only the energy shield stops lasers", this::stopsLasers);
        this.server.check("the things for fights are switched off", () -> {
            this.server.space("disable " + Feature.COMBAT_GEAR.word());
            eventually(() -> create(CombatItem.BLADE).isEmpty(), "still on");
        });
    }

    /** In a crafter: unlike a call of the server it asks our listeners, as the crafting of players does. */
    private List<ItemStack> craft(ItemStack sword, boolean works) throws Exception {
        ItemStack crystal = items().create("moon_crystal").orElseThrow();
        ItemStack[] grid = {null, crystal, null, null, sword, null, null, ItemStack.of(Material.REDSTONE), null};
        Location place = place();
        Block block = place.getBlock();
        this.server.at(place, () -> {
            // What it throws out stays near
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) block.getRelative(x, -1, z).setType(Material.STONE);
            }
            block.setType(Material.CRAFTER);
            ((Crafter) block.getState(false)).getInventory().setContents(grid);
            block.getRelative(BlockFace.UP).setType(Material.REDSTONE_BLOCK);
            return true;
        });
        if (works) {
            eventually(
                    () -> this.server.at(place, () -> !nearby(place, Item.class).isEmpty()),
                    "the crafter throws nothing out of " + List.of(sword, crystal));
        } else {
            Thread.sleep(CRAFTER_MILLIS);
        }
        return this.server.at(place, () -> {
            List<ItemStack> made = new ArrayList<>();
            for (Item item : nearby(place, Item.class)) {
                made.add(item.getItemStack());
                item.remove();
            }
            ((Crafter) block.getState(false)).getInventory().clear();
            block.getRelative(BlockFace.UP).setType(Material.AIR);
            block.setType(Material.AIR);
            return made;
        });
    }

    private void isCrafted() throws Exception {
        ItemStack sword = ItemStack.of(Material.IRON_SWORD);
        sword.addEnchantment(Enchantment.SHARPNESS, 2);
        sword.setData(DataComponentTypes.DAMAGE, 7);
        List<ItemStack> made = craft(sword, true);
        isTrue(made.size() == 1 && CombatItem.BLADE.is(made.getFirst()), "crafted " + made);
        ItemStack blade = made.getFirst();
        isTrue(blade.getEnchantmentLevel(Enchantment.SHARPNESS) == 2, "the enchantment is lost");
        isTrue(blade.getData(DataComponentTypes.DAMAGE) == 7, "repaired for free");
        List<ItemStack> again = craft(blade, false);
        isTrue(again.isEmpty(), "crafted again: " + again);
    }

    private boolean isImproved() {
        Path folder = JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
        Track<BladePower> track = new Track<>(
                BladePower.DEVICE,
                UpgradeConfig.load(folder, this.server.getLogger()).steps(BladePower.DEVICE),
                () -> true,
                BladePower::of);
        EnergyBlade blades =
                new EnergyBlade(this.server.texts(), CombatConfig.load(folder, this.server.getLogger()), track);
        ItemStack plain = create(CombatItem.BLADE).orElseThrow();
        plain.addEnchantment(Enchantment.SHARPNESS, 2);
        DeviceValue hit = BladePower.DEVICE.values().getFirst();
        ItemStack five = blades.withLevels(plain, Levels.NONE.with(hit, 5));
        ItemStack best = ItemStack.deserializeBytes(
                blades.withLevels(five, blades.levels(five).with(hit, 10)).serializeAsBytes());
        isTrue(blades.takesLevel(plain) && blades.levels(plain).isNone(), "the old one has changed");
        isTrue(blades.takesLevel(best) && blades.levels(best).of(hit) == 10, "levels " + blades.levels(best));
        // A bare hand does one more
        isTrue(damage(plain) == 6 && damage(five) == 11 && damage(best) == 16, "damage " + damage(best));
        isTrue(best.getEnchantmentLevel(Enchantment.SHARPNESS) == 2, "the enchantment is lost");
        isTrue(best.lore().size() == plain.lore().size() + 1, "lore " + best.lore());
        isTrue(!blades.takesLevel(ItemStack.of(Material.IRON_SWORD)), "it takes normal swords");
        return true;
    }

    private static double damage(ItemStack item) {
        return item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(entry -> entry.attribute() == Attribute.ATTACK_DAMAGE)
                .mapToDouble(entry -> entry.modifier().getAmount())
                .sum();
    }

    /** In a chunk that ticks: only there somebody raises a shield and crafters work. */
    private Location place() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location place = new Location(world, 104.5, HEIGHT, 88.5, 0, 0);
        await(world.getChunkAtAsync(place));
        this.server.onServer(() -> {
            world.setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, true);
            return true;
        });
        // Before that neither a crafter works nor does anybody raise a shield
        eventually(
                () -> this.server.at(place, () -> place.getChunk().getLoadLevel() == Chunk.LoadLevel.ENTITY_TICKING),
                "the chunk does not tick");
        return place;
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
        isTrue(arrives(rules, ItemStack.of(Material.STICK)), "a stick stops a laser");
        isTrue(arrives(rules, ItemStack.of(Material.SHIELD)), "a normal shield stops a laser");
        isTrue(!arrives(rules, create(CombatItem.SHIELD).orElseThrow()), "the energy shield does not stop it");
        pierces.set(false);
        isTrue(!arrives(rules, ItemStack.of(Material.SHIELD)), "while it is off a normal shield is enough");
    }

    /**
     * A husk holds the shield towards another one that shoots at it. The server works out for everybody what a shield stops,
     * but only spares players: the husk is hurt in any case. What the shield leaves is what its armor gets to do with.
     */
    @SuppressWarnings("deprecation") // the parts of the damage have no other way
    private boolean arrives(HitRules rules, ItemStack shield) throws Exception {
        Location place = place();
        Husk target = this.server.at(place, () -> husk(place));
        Husk shooter = this.server.at(place, () -> husk(place.clone().add(0, 0, 5)));
        try {
            this.server.at(place, () -> {
                target.getEquipment().setItemInMainHand(shield);
                target.startUsingItem(EquipmentSlot.HAND);
                return true;
            });
            if (shield.hasData(DataComponentTypes.BLOCKS_ATTACKS)) {
                eventually(
                        () -> this.server.at(
                                place, () -> target.hasActiveItem() && target.getActiveItemUsedTime() >= RAISED_TICKS),
                        "the shield is not raised");
            }
            return this.server.at(place, () -> {
                rules.hurtByLaser(shooter, target, DAMAGE);
                EntityDamageEvent hit = target.getLastDamageCause();
                isTrue(hit != null, "not hit");
                return hit.getDamage(DamageModifier.ARMOR) < 0;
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
