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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.items.ExtraItems.Choice;
import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.suit.backpack.BackpackListener;
import de.datenente.cyberente.space.suit.backpack.Backpacks;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.bench.BenchModule;
import de.datenente.cyberente.space.suit.effects.EffectsListener;
import de.datenente.cyberente.space.suit.effects.SuitEffects;
import de.datenente.cyberente.space.suit.improvements.SuitUpgrades;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.worlds.WorldRules;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the space suit together: items and recipes, the modules with their effects, the backpack and the suit bench. */
public final class SuitSetup {

    /**
     * What the suit needs of the plugins.
     *
     * @param hidden whether somebody is invisible for others
     * @param inStation where a suit bench works
     * @param upgradables what gets better at the bench besides suits
     * @param battery of the jetpack
     * @param repairs of worn devices at the bench
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Map<PlanetOre, OreItem> ores,
            Predicate<Version> pack,
            Predicate<Player> hidden,
            Predicate<Block> inStation,
            List<Upgradable> upgradables,
            DevicePower battery,
            Repairs repairs) {}

    private final Services services;
    private final SuitItems items;
    private final ModuleItems modules;
    private final Backpacks backpacks;
    private final SuitRules rules;
    private final SuitEffects effects;
    private final BenchModule bench;
    private final Command command;

    public SuitSetup(Services services) {
        this.services = services;
        Logger logger = services.plugin().getLogger();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        CyberEnteCore core = services.core();
        BooleanSupplier enabled = services.features().when(Feature.SUIT_MODULES);
        BooleanSupplier combat = services.features().when(Feature.COMBAT_SUIT);
        SuitConfig config = SuitConfig.load(services.plugin().getDataFolder().toPath(), logger);
        SuitRules rules = config.rules(combat);
        this.rules = rules;
        this.items = new SuitItems(messages, rules);
        this.modules = new ModuleItems(messages);
        addItems(enabled, combat);
        // Also while it is off: finished suits stay, with what is in them
        SuitListener looks = new SuitListener(this.items, scheduler, core.getResourcePackPlayers()::hasPack);
        listen(looks);
        listen(new SuitGuard(this.items, messages));

        this.backpacks = new Backpacks(logger, scheduler, messages, enabled);
        listen(new BackpackListener(this.backpacks));
        SuitEffects.Surroundings surroundings = new SuitEffects.Surroundings(
                WorldRules::isSpaceWorld, core.getBedrockPlayers()::isBedrock, services.hidden(), services.battery());
        this.effects = new SuitEffects(services.plugin(), scheduler, messages, enabled, rules, surroundings);
        listen(new EffectsListener(this.effects));
        services.features().onChange(Feature.SUIT_MODULES, on -> {
            this.effects.refreshAll();
            if (!on) this.backpacks.closeAll();
        });

        MenuArea area = SpaceMenus.suit(core, messages);
        Menus menus = core.getMenus().in(area);
        this.bench = new BenchModule(
                new BenchModule.Services(
                        logger,
                        scheduler,
                        messages,
                        menus,
                        area,
                        core.getSlotPictures(),
                        SpaceMode.of(core),
                        services.ores(),
                        // The animals of Mars have them, those of the overworld may be far away
                        MissionItem.plain(
                                Material.ARMADILLO_SCUTE, services.features().when(Feature.MARS_ANIMALS)),
                        core.getBedrockPlayers()::isBedrock,
                        core.getResourcePackPlayers()::hasPack,
                        services.pack(),
                        services.inStation(),
                        CreativeFree.of(services.features())),
                new BenchModule.Goods(
                        config.modules(),
                        this.items,
                        this.modules,
                        Stream.concat(
                                        Stream.of(new SuitUpgrades(messages, this.items, rules)),
                                        services.upgradables().stream())
                                .toList(),
                        services.repairs()),
                enabled,
                combat);
        this.bench.listeners().forEach(this::listen);
        services.features().onChange(Feature.COMBAT_SUIT, on -> {
            looks.dressEverybody();
            this.effects.refreshAll();
            if (!on) this.bench.closeAll();
        });
        // What lies on the bench goes back
        for (Feature feature : List.of(Feature.UPGRADES, Feature.BATTERY)) {
            services.features().onChange(feature, on -> {
                if (!on) this.bench.closeAll();
            });
        }
        this.command = command(enabled, menus);
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    // region Items
    private void addItems(BooleanSupplier hasModules, BooleanSupplier combat) {
        BooleanSupplier enabled = this.services.features().when(Feature.SUIT);
        this.items.registerRecipes(
                this.services.plugin(),
                this.services.ores().get(PlanetOre.MOON_CRYSTAL).create(1));
        listen(new SwitchedRecipe(recipe -> isNetheriteSuit(recipe.getResult()), enabled));
        listen(new SwitchedRecipe(
                recipe -> SuitItems.isOtherArmor(recipe.getResult()) && !isCombatOnly(recipe.getResult()), hasModules));
        listen(new SwitchedRecipe(recipe -> isCombatOnly(recipe.getResult()), combat));
        for (SuitPiece piece : SuitPiece.values()) {
            for (SuitMaterial material : SuitMaterial.values()) {
                this.services
                        .core()
                        .getExtraItems()
                        .add(
                                material.id(piece),
                                material == SuitMaterial.NETHERITE
                                        ? enabled
                                        : material.isCombatOnly() ? combat : hasModules,
                                () -> this.items.create(piece, material));
            }
        }
        this.services
                .core()
                .getExtraItems()
                .addVariants(
                        "suit_module",
                        hasModules,
                        List.of(
                                Choice.listed(
                                        "module",
                                        Stream.of(SuitModule.values())
                                                .map(SuitModule::id)
                                                .toList()),
                                Choice.listed(
                                        "level",
                                        IntStream.rangeClosed(1, SuitModule.MAX_LEVEL)
                                                .mapToObj(String::valueOf)
                                                .toList())),
                        this::module);
        this.services
                .core()
                .getExtraItems()
                .add("suit_bench", hasModules, () -> BenchBlock.item(this.services.messages()));
        // Lists of all items show the suits as a player with the pack wears them; the others look like it anyway
        this.services.core().getExtraItems().addPackLook(item -> SuitItems.dress(item, true));
    }

    private ItemStack module(Map<String, String> choices) {
        SuitModule module = SuitModule.find(choices.getOrDefault("module", "")).orElse(SuitModule.BACKPACK);
        return this.modules.create(new Kind(module, Integer.parseInt(choices.getOrDefault("level", "1"))));
    }

    private static boolean isCombatOnly(ItemStack item) {
        return SuitItems.materialOf(item).filter(SuitMaterial::isCombatOnly).isPresent();
    }

    private static boolean isNetheriteSuit(ItemStack item) {
        return SuitItems.isSuit(item) && !SuitItems.isOtherArmor(item);
    }
    // endregion

    private Command command(BooleanSupplier enabled, Menus menus) {
        Messages messages = this.services.messages();
        SuitMenu menu = new SuitMenu(messages, menus, this.items, this.backpacks, this.effects, enabled);
        this.services
                .quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.suit"),
                        SuitCommand.PERMISSION,
                        enabled,
                        Material.NETHERITE_CHESTPLATE,
                        menu::open));
        return new SwitchedCommand(new SuitCommand(menu, messages), enabled);
    }

    /** {@code /suit}. */
    public Command command() {
        return this.command;
    }

    /** What armor against lasers leaves of their damage, from any thread. */
    public double laserShare(LivingEntity target) {
        return this.effects.laserShare(target);
    }

    /** For somebody who does the work of a bench: it is open as long as the player stays near. */
    public void openBench(Player player) {
        this.bench.openAt(player, player.getLocation(), false);
    }

    /** The same, only for repairs. */
    public void openRepairs(Player player) {
        this.bench.openAt(player, player.getLocation(), true);
    }

    /** The server stops: first the items of players. */
    public void closeBench() {
        this.bench.close();
    }

    /** The server stops. */
    public void close() {
        this.backpacks.shutdown();
        this.effects.shutdown();
    }

    /** What the materials are worth, for the shop. */
    public SuitRules rules() {
        return this.rules;
    }
}
