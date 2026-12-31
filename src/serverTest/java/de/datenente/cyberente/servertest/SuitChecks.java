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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.suit.SuitConfig;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.improvements.ImprovementSet;
import de.datenente.cyberente.space.suit.improvements.SuitUpgrades;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.sign.Side;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The modules of the space suit as items, and the suit bench in the stations. Nobody is there to wear them. */
final class SuitChecks {

    private static final NamespacedKey MODULES = new NamespacedKey("cyberente", "suit_modules");
    private static final NamespacedKey BENCH = new NamespacedKey("cyberente", "station_bench");
    private static final NamespacedKey BENCH_LOOK = new NamespacedKey("cyberente", "station_bench_look");
    private static final NamespacedKey BENCH_SIGN = new NamespacedKey("cyberente", "station_bench_sign");

    private final SpaceServerTest server;

    SuitChecks(SpaceServerTest server) {
        this.server = server;
    }

    void switched() {
        this.server.check("the modules are off", () -> {
            this.server.space("enable suit");
            eventually(() -> items().create("suit_helmet").isPresent(), "no suit");
            isTrue(items().create("suit_iron_helmet").isEmpty(), "suits of iron can be given");
            isTrue(items().create("suit_module").isEmpty(), "modules can be given");
            isTrue(!this.server.isUsable("suit"), "/suit is usable");
            isTrue(!this.server.answer("cyberente help suit").contains("Upgrade-Bank"), "the help is there");
        });
        this.server.check("the modules are switched on", () -> {
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            eventually(() -> this.server.isUsable("suit"), "/suit is still off");
            isTrue(this.server.answer("cyberente help suit").contains("Upgrade-Bank"), "no help");
        });
        this.server.check("the prices are written and have no mistakes", () -> {
            Path folder =
                    JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(Files.readString(folder.resolve("suit.json")).contains("jetpack"), "suit.json is not complete");
            isTrue(!Files.readString(Path.of("logs/latest.log")).contains("in suit.json"), "a bundled mistake");
        });
        this.server.check("suits of all armor protect like it", () -> this.server.onServer(this::materials));
        this.server.check("a module item is what was asked for", () -> this.server.onServer(this::moduleItems));
        this.server.check("modules are saved in the suit", () -> this.server.onServer(this::roundTrip));
        this.server.check(
                "a better module leaves the content of the backpack", () -> this.server.onServer(this::betterModule));
        this.server.check("a suit gets better on the smithing table", () -> this.server.onServer(this::smithing));
        this.server.check("a backpack has another look", () -> this.server.onServer(this::look));
        this.server.check(
                "lists of all items have suits, modules and bench with their look",
                () -> this.server.onServer(this::listed));
        combat();
        this.server.check("the modules are switched off with the suit", () -> {
            this.server.space("disable suit");
            eventually(() -> !this.server.isUsable("suit"), "still on");
            this.server.space("disable " + Feature.SUIT_MODULES.word());
        });
    }

    /** The combat suits, on top of the modules. */
    private void combat() {
        this.server.check("the combat suits are switched on", () -> {
            isTrue(!this.server.answer("cyberente help suit").contains("Kampfanzug"), "the help is there before");
            this.server.space("enable " + Feature.COMBAT_SUIT.word());
            eventually(() -> items().create("suit_chain_helmet").isPresent(), "no suits of chain mail");
            isTrue(this.server.answer("cyberente help suit").contains("Kampfanzug"), "no help");
        });
        this.server.check("combat suits have six materials", () -> this.server.onServer(this::combatSuits));
        this.server.check("a suit from before keeps all it has", () -> this.server.onServer(this::fromBefore));
        this.server.check("improvements are saved in the suit", () -> this.server.onServer(this::improvements));
        this.server.check("the color is on the suit, and comes off again", () -> this.server.onServer(this::colors));
        this.server.check("a paid level is an item", () -> this.server.onServer(this::kits));
        this.server.check("the combat suits are switched off", () -> {
            this.server.space("disable " + Feature.COMBAT_SUIT.word());
            eventually(() -> items().create("suit_chain_helmet").isEmpty(), "still on");
        });
    }

    private boolean combatSuits() {
        SuitItems suits = new SuitItems(texts(), rules(true));
        List<ItemStack> all =
                items().allWithPack().stream().filter(SuitItems::isSuit).toList();
        isTrue(all.size() == 24, all.size() + " suits");
        for (ItemStack suit : all) {
            String model = suit.getData(DataComponentTypes.ITEM_MODEL).asString();
            isTrue(model.startsWith("cyberente:combat_"), "looks like " + model);
            SuitMaterial material = SuitItems.materialOf(suit).orElseThrow();
            isTrue(suits.slotsOf(suit) == rules(true).slots(material), material + ": slots " + suits.slotsOf(suit));
        }
        for (SuitPiece piece : SuitPiece.values()) {
            NamespacedKey key = new NamespacedKey("cyberente-space", SuitMaterial.COPPER.id(piece));
            isTrue(this.server.getServer().getRecipe(key) != null, key + " has no recipe");
        }
        return true;
    }

    /** More modules than there are slots by now. */
    private boolean fromBefore() {
        ModuleSet modules = ModuleSet.NONE.with(SuitModule.BACKPACK, 3).with(SuitModule.SHIELD, 1);
        ItemStack old = suits().withModules(suits().create(SuitPiece.CHESTPLATE, SuitMaterial.LEATHER), modules);
        old.addEnchantment(Enchantment.PROTECTION, 2);
        ItemStack now = new SuitItems(texts(), rules(true)).withModules(old, SuitItems.modulesOf(old));
        isTrue(SuitItems.modulesOf(now).equals(modules), "it has " + SuitItems.modulesOf(now));
        isTrue(now.getEnchantmentLevel(Enchantment.PROTECTION) == 2, "the enchantment is lost");
        ItemStack back = suits().withModules(now, SuitItems.modulesOf(now));
        isTrue(back.equals(old), "not the same when it is off again: " + back);
        return true;
    }

    private boolean improvements() {
        SuitItems suits = new SuitItems(texts(), rules(true));
        ImprovementSet levels =
                ImprovementSet.NONE.with(Improvement.PROTECTION, 2).with(Improvement.LASER_PROTECTION, 3);
        ItemStack plain = suits.create(SuitPiece.HELMET, SuitMaterial.IRON);
        ItemStack suit =
                ItemStack.deserializeBytes(suits.withImprovements(plain, levels).serializeAsBytes());
        isTrue(SuitItems.improvementsOf(suit).equals(levels), "saved as " + SuitItems.improvementsOf(suit));
        isTrue(SuitItems.isUpgraded(suit) && !SuitItems.isUpgraded(plain), "it could be lost");
        List<String> lore = suit.lore().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .toList();
        isTrue(lore.stream().anyMatch(line -> line.contains("Laserschutz 3")), "lore " + lore);
        isTrue(suits.withImprovements(suit, ImprovementSet.NONE).equals(plain), "something is left");
        return furtherInNetherite(suits);
    }

    /** Diamond ends at level 5; what is smithed keeps that and goes on to 7. */
    private boolean furtherInNetherite(SuitItems suits) {
        SuitUpgrades upgrades = new SuitUpgrades(texts(), suits, rules(true));
        ItemStack diamond = suits.withImprovements(
                suits.create(SuitPiece.BOOTS, SuitMaterial.DIAMOND), ImprovementSet.NONE.with(Improvement.JUMP, 5));
        isTrue(most(upgrades, diamond) == 5, "diamond goes to " + most(upgrades, diamond));
        ItemStack netherite = suits.afterSmithing(diamond.withType(Material.NETHERITE_BOOTS));
        isTrue(SuitItems.improvementsOf(netherite).level(Improvement.JUMP) == 5, "the levels are lost");
        isTrue(most(upgrades, netherite) == 7, "netherite goes to " + most(upgrades, netherite));
        return true;
    }

    private static int most(SuitUpgrades upgrades, ItemStack boots) {
        return upgrades.upgrades(boots).stream()
                .filter(upgrade -> upgrade.id().equals("suit_jump"))
                .mapToInt(Upgrade::maxLevel)
                .sum();
    }

    private boolean colors() {
        SuitItems suits = new SuitItems(texts(), rules(true));
        for (SuitMaterial material : List.of(SuitMaterial.LEATHER, SuitMaterial.DIAMOND)) {
            ItemStack plain = suits.create(SuitPiece.CHESTPLATE, material);
            ItemStack red = suits.withColor(plain, DyeColor.RED);
            isTrue(SuitItems.dress(red, true), "nothing changed");
            isTrue(!SuitItems.dress(red, true), "changes again and again");
            isTrue(red.hasData(DataComponentTypes.DYED_COLOR), "no color with the pack");
            isTrue(
                    red.getData(DataComponentTypes.CUSTOM_MODEL_DATA).strings().contains("red"),
                    "Bedrock does not see the color");
            SuitItems.dress(red, false);
            isTrue(!red.hasData(DataComponentTypes.CUSTOM_MODEL_DATA), "still for the pack");
            boolean isTrimmed = red.hasData(DataComponentTypes.TRIM);
            isTrue(isTrimmed == (material == SuitMaterial.DIAMOND), material + " has a trim: " + isTrimmed);
            ItemStack usual = suits.withColor(red, null);
            SuitItems.dress(usual, false);
            isTrue(usual.equals(plain), material + ": something is left of the color: " + usual);
        }
        return true;
    }

    private boolean kits() {
        Upgrade upgrade = new Upgrade("suit_speed", "suit.improvement.speed.name", Material.SUGAR, List.of());
        ItemStack kit = ItemStack.deserializeBytes(
                new UpgradeKits(texts()).create(upgrade, 2).serializeAsBytes());
        isTrue(UpgradeKits.of(kit).orElseThrow().isFor(upgrade, 2), "it is " + UpgradeKits.of(kit));
        isTrue(kit.getMaxStackSize() == 1, "can be stacked");
        isTrue(ModuleItems.kindOf(kit).isEmpty(), "it is a module");
        isTrue(UpgradeKits.of(ItemStack.of(Material.ECHO_SHARD)).isEmpty(), "every echo shard is a level");
        return true;
    }

    private static ExtraItems items() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
    }

    private SuitItems suits() {
        return new SuitItems(texts(), rules(false));
    }

    private SuitRules rules(boolean isCombat) {
        Path folder = JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
        return SuitConfig.load(folder, this.server.getLogger()).rules(() -> isCombat);
    }

    private Messages texts() {
        Messages messages = new Messages(CyberEnteSpace.class, this.server.getLogger(), null);
        messages.load();
        return messages;
    }

    // region Items
    private boolean materials() {
        for (SuitPiece piece : SuitPiece.values()) {
            for (SuitMaterial material : SuitMaterial.values()) {
                if (material.isCombatOnly()) {
                    isTrue(items().create(material.id(piece)).isEmpty(), material + " can be given");
                    continue;
                }
                String id = material.id(piece);
                ItemStack suit = items().create(id).orElseThrow();
                Material armor = suit.getType();
                isTrue(armor.name().equals(material.name() + "_" + piece.name()), id + " is " + armor);
                int slots = suits().slotsOf(suit);
                isTrue(slots == rules(false).slots(material), id + ": slots " + slots);
                var modifiers = suit.getItemMeta().getAttributeModifiers(piece.equipmentSlot());
                modifiers.removeAll(Attribute.BLOCK_BREAK_SPEED);
                var normal = armor.getDefaultAttributeModifiers(piece.equipmentSlot());
                isTrue(List.copyOf(modifiers.entries()).containsAll(normal.entries()), id + " protects " + modifiers);
                isTrue(
                        this.server.getServer().getRecipe(new NamespacedKey("cyberente-space", id)) != null,
                        id + " has no recipe");
            }
        }
        return true;
    }

    private boolean moduleItems() {
        for (SuitModule module : SuitModule.values()) {
            for (int level = 1; level <= SuitModule.MAX_LEVEL; level++) {
                ItemStack item = items().create(
                                "suit_module", Map.of("module", module.id(), "level", String.valueOf(level)))
                        .orElseThrow();
                Kind kind = ModuleItems.kindOf(item).orElseThrow();
                isTrue(kind.equals(new Kind(module, level)), kind + " instead of " + module + " " + level);
                isTrue(item.getMaxStackSize() == 1, "can be stacked");
                ItemStack loaded = ItemStack.deserializeBytes(item.serializeAsBytes());
                isTrue(loaded.equals(item), "not the same after loading: " + loaded);
            }
        }
        isTrue(ModuleItems.kindOf(ItemStack.of(Material.ECHO_SHARD)).isEmpty(), "every echo shard is a module");
        return true;
    }

    private boolean roundTrip() {
        ItemStack plain = items().create("suit_chestplate").orElseThrow();
        plain.addEnchantment(Enchantment.PROTECTION, 3);
        // Of a later version
        plain.editPersistentDataContainer(data -> {
            var saved = data.getAdapterContext().newPersistentDataContainer();
            saved.set(new NamespacedKey("cyberente", "engine"), PersistentDataType.INTEGER, 2);
            data.set(MODULES, PersistentDataType.TAG_CONTAINER, saved);
        });
        ModuleSet modules = ModuleSet.NONE
                .with(SuitModule.BACKPACK, 3)
                .with(SuitModule.SHIELD, 1)
                .switched(SuitModule.SHIELD, false);
        ItemStack suit =
                ItemStack.deserializeBytes(suits().withModules(plain, modules).serializeAsBytes());
        isTrue(SuitItems.modulesOf(suit).equals(modules), "saved as " + SuitItems.modulesOf(suit));
        isTrue(suit.getEnchantmentLevel(Enchantment.PROTECTION) == 3, "the enchantment is lost");
        List<String> lore = suit.lore().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .toList();
        isTrue(lore.stream().anyMatch(line -> line.contains("Rucksack III")), "lore " + lore);
        isTrue(lore.stream().anyMatch(line -> line.contains("(aus)")), "lore " + lore);
        ItemStack empty = suits().withModules(suit, ModuleSet.NONE);
        isTrue(empty.getPersistentDataContainer().has(MODULES), "the module of a later version is lost");
        isTrue(empty.lore().equals(plain.lore()), "lore of the empty suit " + empty.lore());
        return true;
    }

    private boolean betterModule() {
        NamespacedKey content = new NamespacedKey("cyberente", "suit_backpack");
        ModuleSet modules = ModuleSet.NONE.with(SuitModule.BACKPACK, 1).switched(SuitModule.BACKPACK, false);
        ItemStack suit = suits().withModules(items().create("suit_chestplate").orElseThrow(), modules);
        byte[] saved = {1, 2, 3};
        suit.editPersistentDataContainer(data -> data.set(content, PersistentDataType.BYTE_ARRAY, saved));
        ItemStack better = suits().withModules(suit, SuitItems.modulesOf(suit).raised(SuitModule.BACKPACK, 2));
        better = ItemStack.deserializeBytes(better.serializeAsBytes());
        isTrue(SuitItems.modulesOf(better).level(SuitModule.BACKPACK) == 2, "not better");
        isTrue(
                !SuitItems.modulesOf(better)
                        .find(SuitModule.BACKPACK)
                        .orElseThrow()
                        .isOn(),
                "it is on now");
        byte[] now = better.getPersistentDataContainer().get(content, PersistentDataType.BYTE_ARRAY);
        isTrue(Arrays.equals(saved, now), "the content is lost");
        return true;
    }

    private boolean smithing() {
        ItemStack diamond = suits().withModules(
                        items().create("suit_diamond_boots").orElseThrow(), ModuleSet.NONE.with(SuitModule.MAGNET, 2));
        SuitItems.dress(diamond, true);
        ItemStack netherite = suits().afterSmithing(diamond.withType(Material.NETHERITE_BOOTS));
        ItemStack expected = items().create("suit_boots").orElseThrow();
        isTrue(modifiers(netherite).equals(modifiers(expected)), "protects " + modifiers(netherite));
        isTrue(SuitItems.modulesOf(netherite).level(SuitModule.MAGNET) == 2, "the module is lost");
        isTrue(suits().slotsOf(netherite) == 3, "slots " + suits().slotsOf(netherite));
        isTrue(
                netherite
                        .getData(DataComponentTypes.EQUIPPABLE)
                        .equals(expected.getData(DataComponentTypes.EQUIPPABLE)),
                "still looks like diamond");
        return true;
    }

    private static List<Double> modifiers(ItemStack item) {
        List<Double> amounts = new ArrayList<>();
        item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .map(entry -> entry.modifier())
                .map(AttributeModifier::getAmount)
                .sorted()
                .forEach(amounts::add);
        return amounts;
    }

    private boolean look() {
        ItemStack suit = items().create("suit_iron_chestplate").orElseThrow();
        SuitItems.dress(suit, true);
        isTrue(asset(suit).equals("cyberente:suit_iron"), "worn as " + asset(suit));
        ItemStack packed = suits().withModules(suit, ModuleSet.NONE.with(SuitModule.BACKPACK, 1));
        isTrue(SuitItems.dress(packed, true), "not dressed again");
        isTrue(asset(packed).equals("cyberente:suit_iron_backpack"), "worn as " + asset(packed));
        String model = packed.getData(DataComponentTypes.ITEM_MODEL).asString();
        isTrue(model.equals("cyberente:suit_iron_chestplate_backpack"), "model " + model);
        return true;
    }

    private boolean listed() {
        List<ItemStack> all = items().allWithPack();
        List<ItemStack> suits = all.stream().filter(SuitItems::isSuit).toList();
        isTrue(suits.size() == 16, suits.size() + " suits");
        for (ItemStack suit : suits) {
            String model = suit.getData(DataComponentTypes.ITEM_MODEL).asString();
            isTrue(model.startsWith("cyberente:suit_"), "looks like " + model);
        }
        long modules = all.stream()
                .flatMap(item -> ModuleItems.kindOf(item).stream())
                .distinct()
                .count();
        isTrue(modules == 33, modules + " modules");
        ItemStack bench = items().create("suit_bench").orElseThrow();
        isTrue(all.contains(bench), "no bench");
        BlockDataMeta meta = (BlockDataMeta) bench.getItemMeta();
        isTrue(
                ((MultipleFacing) meta.getBlockData(bench.getType())).getFaces().isEmpty(),
                "placed as a mushroom: " + meta.getBlockData(bench.getType()));
        return true;
    }

    private static String asset(ItemStack suit) {
        return suit.getData(DataComponentTypes.EQUIPPABLE).assetId().asString();
    }
    // endregion

    // region Stations
    /** Both were finished before the bench was switched on. */
    void stations(String moon, String mars) {
        this.server.check("a suit bench comes into finished stations", () -> {
            this.server.space("enable suit");
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            bench(moon, "moon_station", 31, 7);
            bench(mars, "landing_pad", -3, 27);
            isTrue(skin(world(moon), "moon_station", 31, 7).isEmpty(), "another look on the moon");
        });
        this.server.check("a suit bench gets the look of its station once the pack has it", () -> {
            World world = world(mars);
            Block bench = place(world, "landing_pad", -3, 27);
            Set<BlockFace> look = skin(world, "landing_pad", -3, 27);
            isTrue(look.equals(Set.of(BlockFace.EAST)), "skin on " + look);
            // From before
            this.server.at(bench.getLocation(), () -> {
                MultipleFacing faces = (MultipleFacing) bench.getBlockData();
                faces.setFace(BlockFace.EAST, false);
                bench.setBlockData(faces, false);
                return true;
            });
            this.server.onServer(() -> {
                world.getPersistentDataContainer().remove(BENCH_LOOK);
                return true;
            });
            this.server.space("disable " + Feature.SUIT_MODULES.word());
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            eventually(() -> skin(world, "landing_pad", -3, 27).equals(look), "still the normal one");
            bench(mars, "landing_pad", -3, 27);
        });
        this.server.check("the sign of an old suit bench gets the new name", () -> {
            World world = world(moon);
            Block above = place(world, "moon_station", 31, 7).getRelative(0, 1, 0);
            this.server.at(above.getLocation(), () -> {
                Sign sign = (Sign) above.getState();
                sign.getSide(Side.FRONT).line(1, Component.text("Anzugbank"));
                return sign.update(true, false);
            });
            this.server.onServer(() -> {
                world.getPersistentDataContainer().remove(BENCH_SIGN);
                return true;
            });
            this.server.space("disable " + Feature.SUIT_MODULES.word());
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            eventually(
                    () -> this.server.onServer(
                            () -> world.getPersistentDataContainer().has(BENCH_SIGN)),
                    "the sign was not looked at");
            bench(moon, "moon_station", 31, 7);
        });
        this.server.check("a suit bench is built only once", () -> {
            World world = world(mars);
            Block bench = place(world, "landing_pad", -3, 27);
            this.server.at(bench.getLocation(), () -> {
                bench.setType(Material.AIR);
                return true;
            });
            this.server.space("disable " + Feature.SUIT_MODULES.word());
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            Thread.sleep(2000);
            isTrue(this.server.at(bench.getLocation(), () -> bench.getType()) == Material.AIR, "built again");
            this.server.space("disable " + Feature.SUIT_MODULES.word());
            this.server.space("disable suit");
        });
    }

    /** All four were built before the bench was switched on. */
    void planets() {
        this.server.check("a suit bench comes into the stations of all planets and opens", () -> {
            this.server.space("enable suit");
            this.server.space("enable " + Feature.SUIT_MODULES.word());
            // See the benches of each PlanetBase
            try (TestPlayer guest = TestPlayer.joined(this.server, "BenchGuest")) {
                planet(guest, "earth", 13, 0, BlockFace.NORTH);
                planet(guest, "nether", -12, 0, BlockFace.SOUTH);
                planet(guest, "end", -10, 0, BlockFace.WEST);
                planet(guest, "verdania", 4, -7, BlockFace.DOWN);
            }
            this.server.space("disable " + Feature.SUIT_MODULES.word());
            this.server.space("disable suit");
        });
    }

    private void planet(TestPlayer guest, String name, int x, int z, BlockFace look) throws Exception {
        String station = name + "_station";
        bench(name, station, x, z);
        Set<BlockFace> skin = skin(world(name), station, x, z);
        isTrue(skin.equals(Set.of(look)), name + ": skin on " + skin);
        Block bench = place(world(name), station, x, z);
        Location front = bench.getLocation().toCenterLocation();
        guest.teleport(front.add(0, 1, 0));
        boolean isTaken = this.server.at(bench.getLocation(), () -> {
            PlayerInteractEvent click = new PlayerInteractEvent(
                    guest.player(), Action.RIGHT_CLICK_BLOCK, null, bench, BlockFace.UP, EquipmentSlot.HAND);
            return !click.callEvent();
        });
        isTrue(isTaken, name + ": a click does nothing");
    }

    private Set<BlockFace> skin(World world, String building, int x, int z) throws Exception {
        Block bench = place(world, building, x, z);
        return this.server.at(bench.getLocation(), () -> ((MultipleFacing) bench.getBlockData()).getFaces());
    }

    private World world(String name) throws Exception {
        return this.server.onServer(() -> this.server.getServer().getWorld(name));
    }

    private Block place(World world, String building, int x, int z) throws Exception {
        int[] station = this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", building), PersistentDataType.INTEGER_ARRAY));
        return new Location(world, station[0] + x, station[1] + 1, station[2] + z).getBlock();
    }

    private void bench(String name, String building, int x, int z) throws Exception {
        World world = world(name);
        eventually(
                () -> this.server.onServer(
                        () -> world.getPersistentDataContainer().has(BENCH)),
                "no bench in " + name);
        Block bench = place(world, building, x, z);
        this.server.at(bench.getLocation(), () -> {
            isTrue(bench.getType() == Material.BROWN_MUSHROOM_BLOCK, name + ": the bench is " + bench.getType());
            isTrue(BenchBlock.isBench(bench), "looks like a mushroom");
            Sign sign = (Sign) bench.getRelative(0, 1, 0).getState();
            String text = PlainTextComponentSerializer.plainText()
                    .serialize(sign.getSide(Side.FRONT).line(1));
            isTrue(text.equals("Upgrade-Bank") && sign.isWaxed(), "the sign says " + text);
            return true;
        });
    }
    // endregion
}
