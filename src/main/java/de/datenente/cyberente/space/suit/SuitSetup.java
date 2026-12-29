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
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.suit.backpack.BackpackListener;
import de.datenente.cyberente.space.suit.backpack.Backpacks;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.bench.BenchModule;
import de.datenente.cyberente.space.suit.bench.SuitPrices;
import de.datenente.cyberente.space.suit.effects.EffectsListener;
import de.datenente.cyberente.space.suit.effects.SuitEffects;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.worlds.WorldRules;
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
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Map<PlanetOre, OreItem> ores,
            Predicate<Player> hidden,
            Predicate<Block> inStation) {}

    private final Services services;
    private final SuitItems items;
    private final ModuleItems modules;
    private final Backpacks backpacks;
    private final SuitEffects effects;
    private final Command command;

    public SuitSetup(Services services) {
        this.services = services;
        Logger logger = services.plugin().getLogger();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        CyberEnteCore core = services.core();
        BooleanSupplier enabled = services.features().when(Feature.SUIT_MODULES);
        this.items = new SuitItems(messages);
        this.modules = new ModuleItems(messages);
        addItems(enabled);
        // Also while it is off: finished suits stay, with what is in them
        listen(new SuitListener(this.items, scheduler, core.getResourcePackPlayers()::hasPack));
        listen(new SuitGuard(this.items, messages));

        this.backpacks = new Backpacks(logger, scheduler, messages, enabled);
        listen(new BackpackListener(this.backpacks));
        SuitEffects.Surroundings surroundings = new SuitEffects.Surroundings(
                WorldRules::isSpaceWorld, core.getBedrockPlayers()::isBedrock, services.hidden());
        this.effects = new SuitEffects(services.plugin(), scheduler, messages, enabled, surroundings);
        listen(new EffectsListener(this.effects));
        services.features().onChange(Feature.SUIT_MODULES, on -> {
            this.effects.refreshAll();
            if (!on) this.backpacks.closeAll();
        });

        SuitPrices prices = SuitPrices.load(services.plugin().getDataFolder().toPath(), logger);
        new BenchModule(
                        new BenchModule.Services(logger, scheduler, messages, core::getMoney, services.ores()),
                        prices,
                        this.items,
                        this.modules,
                        services.inStation(),
                        enabled)
                .listeners()
                .forEach(this::listen);
        this.command = command(enabled);
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    // region Items
    private void addItems(BooleanSupplier hasModules) {
        BooleanSupplier enabled = this.services.features().when(Feature.SUIT);
        this.items.registerRecipes(
                this.services.plugin(),
                this.services.ores().get(PlanetOre.MOON_CRYSTAL).create(1));
        listen(new SwitchedRecipe(recipe -> isNetheriteSuit(recipe.getResult()), enabled));
        listen(new SwitchedRecipe(recipe -> SuitItems.isOtherArmor(recipe.getResult()), hasModules));
        for (SuitPiece piece : SuitPiece.values()) {
            for (SuitMaterial material : SuitMaterial.values()) {
                this.services
                        .core()
                        .getExtraItems()
                        .add(
                                material.id(piece),
                                material == SuitMaterial.NETHERITE ? enabled : hasModules,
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

    private static boolean isNetheriteSuit(ItemStack item) {
        return SuitItems.isSuit(item) && !SuitItems.isOtherArmor(item);
    }
    // endregion

    private Command command(BooleanSupplier enabled) {
        Messages messages = this.services.messages();
        SuitMenu menu = new SuitMenu(
                messages,
                new MenuDialogs(this.services.scheduler(), messages),
                this.items,
                this.backpacks,
                this.effects,
                enabled);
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

    /** The server stops. */
    public void close() {
        this.backpacks.shutdown();
        this.effects.shutdown();
    }
}
