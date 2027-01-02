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
package de.datenente.cyberente.space;

import de.datenente.cyberente.commands.brigadier.BrigadierCommands;
import de.datenente.cyberente.commands.help.HelpPlugin;
import de.datenente.cyberente.commands.help.HelpTopics;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.PluginTab;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.root.FeaturesSubcommand;
import de.datenente.cyberente.root.RootCommand;
import de.datenente.cyberente.root.VersionSubcommand;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.command.Command;

/** {@code /space}, the other commands and the help. */
final class CommandSetup {

    static final String FEATURES_PERMISSION = "cyberente.space.features";

    /** Features with a help topic of their name, see {@link #helpTopic}. */
    static final List<Feature> HELP_TOPICS = List.of(
            Feature.VEHICLE,
            Feature.RACES,
            Feature.UFO,
            Feature.SHIPS,
            Feature.PLANES,
            Feature.MOON,
            Feature.MISSIONS,
            Feature.MARS,
            Feature.EARTH,
            Feature.DUCK_TOWN,
            Feature.VERDANIA,
            Feature.SPACE_STATION,
            Feature.LUCKY_ISLANDS,
            Feature.SUIT,
            Feature.CHICKEN,
            Feature.RECIPES,
            Feature.SNACKS,
            Feature.FLAGS,
            Feature.FLOATING_TEXT,
            Feature.WORLDS,
            Feature.SCOREBOARD,
            Feature.SHOP,
            Feature.STORAGE,
            Feature.AUCTION,
            Feature.PICKUP_ORDERS,
            Feature.CARGO_BOXES);

    /** The topic of {@code /build}, which cannot be switched off. */
    static final String BUILD_TOPIC = "build";

    /** Features with only a line in another topic. */
    static final List<Feature> HELP_LINES = List.of(
            Feature.ROCKETS,
            Feature.ARMORED_CAR,
            Feature.TRACTOR_BEAM,
            Feature.COMBAT_GEAR,
            Feature.ZONE_BORDER,
            Feature.AIR_GENERATOR,
            Feature.OUTER_RING,
            Feature.VACUUM,
            Feature.DEFENSE,
            Feature.BASES,
            Feature.DUCK_TOWN,
            Feature.TUTORIAL,
            Feature.NETHER,
            Feature.END,
            Feature.SAFE_ZONES,
            Feature.GUARDS,
            Feature.METEOR_SHOWERS,
            Feature.MOON_MONSTERS,
            Feature.MARS_MONSTERS,
            Feature.MARS_ANIMALS,
            Feature.VERDANIA_ANIMALS,
            Feature.GRAVITY_LASER,
            Feature.GUNS,
            Feature.MINING_TOOLS,
            Feature.SUIT_MODULES,
            Feature.COMBAT_SUIT,
            Feature.UPGRADES,
            Feature.BATTERY,
            Feature.STORAGE,
            Feature.STATION_CHEST,
            Feature.TRASH_CANS,
            Feature.PICKUP_ORDERS,
            Feature.ROUNDS,
            Feature.WORLD_WARPS,
            Feature.FLAG_SHOP,
            Feature.FLAG_WIND,
            Feature.CARGO_BOXES,
            Feature.SELLING,
            Feature.STATION_SHOPS,
            Feature.OWN_GEAR);

    /** Help lines shown while Core has parties. */
    static final String PARTY_MISSIONS = "partyMissions";

    private final SpaceContext context;

    CommandSetup(SpaceContext context) {
        this.context = context;
    }

    void register(List<Command> commands) {
        this.context.cyberEnte().getHelp().addCommands(commands);
        registerQuietly(commands);
    }

    /** For commands of before that still work: the help does not list them. */
    void registerQuietly(List<Command> commands) {
        this.context
                .plugin()
                .getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS, event -> BrigadierCommands.register(event.registrar(), commands));
    }

    void root() {
        RootCommand root = createRoot();
        this.context.cyberEnte().getHelp().addRoot(HelpPlugin.SPACE, root);
        this.context
                .plugin()
                .getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> BrigadierCommands.register(event.registrar(), List.of(root)));
    }

    /** {@code /space}. */
    private RootCommand createRoot() {
        CyberEnteCore core = this.context.core();
        Features features = this.context.features();
        Messages messages = this.context.messages();
        PluginTab tab = new PluginTab("space", messages.text("plugin.space"), MenuIcon.of(Material.ENDER_EYE));
        return new RootCommand(
                        "space",
                        List.of(),
                        FEATURES_PERMISSION,
                        messages.raw("command.space.about"),
                        tab.name(),
                        messages)
                .add(new FeaturesSubcommand(
                        core.getSwitchBoard().add(tab, FEATURES_PERMISSION, "/space features", features, messages),
                        messages))
                .add(new VersionSubcommand("space", FEATURES_PERMISSION, messages));
    }

    void help() {
        HelpTopics topics = this.context.cyberEnte().getHelpTopics();
        Features features = this.context.features();
        CyberEnteCore core = this.context.core();
        topics.add(CyberEnteSpace.class, this.context.logger());
        for (Feature feature : HELP_TOPICS) {
            topics.showWhile(helpTopic(feature), features.when(feature));
        }
        for (Feature feature : HELP_LINES) topics.feature(feature.id(), features.when(feature));
        topics.feature(PARTY_MISSIONS, () -> core.getParties().isPresent());
    }

    /** CyberEnte finds help topics only by lower-case names, so they keep those they had before the camelCase ids. */
    static String helpTopic(Feature feature) {
        return feature.name().toLowerCase(Locale.ROOT);
    }
}
