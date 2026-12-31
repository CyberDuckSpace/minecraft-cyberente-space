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
package de.datenente.cyberente.space.flags;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the flags together: designs, item, placed flags, {@code /flag} and the button in the quick menu. */
public final class FlagModule {

    /**
     * What the flags need of the plugins.
     *
     * @param mayChange whether a player may hang up and take down flags at a block; tells them if not
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            BiPredicate<Player, Block> mayChange) {}

    private final CyberEnteCore core;
    private final PluginDatabase connection;
    private final FlagDesigns designs;
    private final FlagItem item;
    private final FlagPrices prices;
    private final FlagRegistry registry;
    private final Command command;

    /** Not while {@link #isInCyberEnte}: then everything would be there twice. */
    public FlagModule(Services services) {
        JavaPlugin plugin = services.plugin();
        Logger logger = plugin.getLogger();
        Path dataDirectory = plugin.getDataFolder().toPath();
        Messages messages = services.messages();
        Features features = services.features();
        BooleanSupplier enabled = features.when(Feature.FLAGS);
        this.core = services.core();

        new FlagTakeover(logger, dataDirectory).run(features);
        FlagSettings settings = new FlagSettings(logger, dataDirectory);
        this.designs = new FlagDesigns(logger, dataDirectory, settings.maxDisplays(), settings.maxDesignSize());
        this.designs.load();
        this.item = new FlagItem(messages);
        this.prices = settings.prices();
        this.connection = this.core.getDatabases().openFor(plugin, SQLFlag.class);
        this.registry = new FlagRegistry(
                logger,
                services.scheduler(),
                new FlagDatabase(
                        this.connection.getHibernateConnection(),
                        this.connection.getExecutor(),
                        this.core.getCoreConfig().getDataScopes().key(DataKind.SPACE)),
                this.designs,
                this.item,
                new BedrockFlagModel(plugin, this.core.getBedrockPlayers()),
                new FlagWind(features.when(Feature.FLAG_WIND)),
                settings.maxPerChunk(),
                settings.updatePeriod(),
                messages);
        this.registry.setShown(enabled.getAsBoolean());
        features.onChange(Feature.FLAGS, this.registry::setShown);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        new FlagListener(
                                this.registry, this.designs, this.item, messages, enabled, services.mayChange()),
                        plugin);

        this.command = new SwitchedCommand(
                new FlagCommand(
                        this.registry,
                        this.designs,
                        this.item,
                        services.scheduler(),
                        messages,
                        settings.itemLimits(),
                        services.mayChange()),
                enabled);
        addMenu(services, enabled);
        addItem(enabled);
        this.registry.load();
    }

    /** Up to 3.11.6 CyberEnte has the flags itself: they stay there until it is updated. */
    public static boolean isInCyberEnte() {
        return Arrays.stream(de.datenente.cyberente.features.Feature.values())
                .anyMatch(feature -> feature.id().equals(Feature.FLAGS.id()));
    }

    private void addMenu(Services services, BooleanSupplier enabled) {
        FlagMenu menu =
                new FlagMenu(this.core.getMenus(), services.messages(), this.designs, services.quickMenu()::open);
        services.quickMenu()
                .addButton(new MenuButton(
                        services.messages().text("menu.flag"),
                        FlagListener.PERMISSION,
                        enabled,
                        Material.WHITE_BANNER,
                        menu::open));
    }

    private void addItem(BooleanSupplier enabled) {
        this.core
                .getExtraItems()
                .addVariants(
                        "flag",
                        enabled,
                        List.of(
                                ExtraItems.Choice.listed("design", this.designs.ids()),
                                ExtraItems.Choice.of("size", FlagItem.Size.NAMES)),
                        this::createItem);
    }

    /** For {@code /give cyberente:flag [design] [size]}: own lengths are in {@code /flag item}. */
    private ItemStack createItem(Map<String, String> words) {
        FlagDesign design = Optional.ofNullable(words.get("design"))
                .flatMap(this.designs::get)
                .orElseGet(() -> this.designs.all().getFirst());
        double scale = Optional.ofNullable(words.get("size"))
                .flatMap(FlagItem.Size::parse)
                .orElse(FlagItem.Size.DEFAULT)
                .scale();
        return this.item.create(design, scale, scale, 1);
    }

    /** For the flag shop, as the next two. */
    public FlagDesigns designs() {
        return this.designs;
    }

    public FlagItem item() {
        return this.item;
    }

    public FlagPrices prices() {
        return this.prices;
    }

    /** {@code /flag}. */
    public Command command() {
        return this.command;
    }

    /** A world was deleted: its flags are gone. */
    public void removeWorld(String world) {
        this.registry.removeWorld(world);
    }

    /** The server stops; after the scheduler. */
    public void close() {
        // Folia: flags belong to different regions; they are not saved and vanish with their chunks
        if (this.core.getPlatform().supportsWorldEntityIteration()) this.registry.despawnAll();
        this.connection.close();
    }
}
