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
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.sign.Side;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The modules of the space suit as items, and the suit bench in the stations. Nobody is there to wear them. */
final class SuitChecks {

    private static final NamespacedKey MODULES = new NamespacedKey("cyberente", "suit_modules");
    private static final NamespacedKey BENCH = new NamespacedKey("cyberente", "station_bench");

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
            isTrue(!this.server.answer("cyberente help suit").contains("Anzugbank"), "the help is there");
        });
        this.server.check("the modules are switched on", () -> {
            this.server.space("enable suit_modules");
            eventually(() -> this.server.isUsable("suit"), "/suit is still off");
            isTrue(this.server.answer("cyberente help suit").contains("Anzugbank"), "no help");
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
        this.server.check("a suit gets better on the smithing table", () -> this.server.onServer(this::smithing));
        this.server.check("a backpack has another look", () -> this.server.onServer(this::look));
        this.server.check(
                "lists of all items have suits, modules and bench with their look",
                () -> this.server.onServer(this::listed));
        this.server.check("the modules are switched off with the suit", () -> {
            this.server.space("disable suit");
            eventually(() -> !this.server.isUsable("suit"), "still on");
            this.server.space("disable suit_modules");
        });
    }

    private static ExtraItems items() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
    }

    private SuitItems suits() {
        return new SuitItems(texts());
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
                String id = material.id(piece);
                ItemStack suit = items().create(id).orElseThrow();
                Material armor = suit.getType();
                isTrue(armor.name().equals(material.name() + "_" + piece.name()), id + " is " + armor);
                isTrue(SuitItems.slotsOf(suit) == material.slots(), id + ": slots " + SuitItems.slotsOf(suit));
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

    private boolean smithing() {
        ItemStack diamond = suits().withModules(
                        items().create("suit_diamond_boots").orElseThrow(), ModuleSet.NONE.with(SuitModule.MAGNET, 2));
        SuitItems.dress(diamond, true);
        ItemStack netherite = suits().afterSmithing(diamond.withType(Material.NETHERITE_BOOTS));
        ItemStack expected = items().create("suit_boots").orElseThrow();
        isTrue(modifiers(netherite).equals(modifiers(expected)), "protects " + modifiers(netherite));
        isTrue(SuitItems.modulesOf(netherite).level(SuitModule.MAGNET) == 2, "the module is lost");
        isTrue(SuitItems.slotsOf(netherite) == 3, "slots " + SuitItems.slotsOf(netherite));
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
            this.server.space("enable suit_modules");
            bench(moon, "moon_station", 31, 7);
            bench(mars, "landing_pad", -3, 27);
        });
        this.server.check("a suit bench is built only once", () -> {
            World world = world(mars);
            Block bench = place(world, "landing_pad", -3, 27);
            this.server.at(bench.getLocation(), () -> {
                bench.setType(Material.AIR);
                return true;
            });
            this.server.space("disable suit_modules");
            this.server.space("enable suit_modules");
            Thread.sleep(2000);
            isTrue(this.server.at(bench.getLocation(), () -> bench.getType()) == Material.AIR, "built again");
            this.server.space("disable suit_modules");
            this.server.space("disable suit");
        });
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
            isTrue(((MultipleFacing) bench.getBlockData()).getFaces().isEmpty(), "looks like a mushroom");
            Sign sign = (Sign) bench.getRelative(0, 1, 0).getState();
            String text = PlainTextComponentSerializer.plainText()
                    .serialize(sign.getSide(Side.FRONT).line(1));
            isTrue(text.equals("Anzugbank") && sign.isWaxed(), "the sign says " + text);
            return true;
        });
    }
    // endregion
}
