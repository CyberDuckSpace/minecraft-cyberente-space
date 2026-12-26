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
package de.datenente.cyberente.space.features;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.utils.Message;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /space}: lists the features and switches them on and off while the server runs. */
public final class SpaceCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.space.features";

    static final String ENABLE = "enable";
    static final String DISABLE = "disable";

    /** Tokens in messages.json for the click argument (placeholders do not work there). */
    static final String FEATURE_TOKEN = "%feature%";

    private final Features features;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Logger logger;

    public SpaceCommand(Features features, TaskScheduler scheduler, Messages messages, Logger logger) {
        super("space", messages.raw("command.space.description"), messages.raw("command.space.usage"), List.of());
        this.setPermission(PERMISSION);
        this.features = features;
        this.scheduler = scheduler;
        this.messages = messages;
        this.logger = logger;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (args.length == 0) {
            list(sender);
            return true;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (args.length != 2 || !action.equals(ENABLE) && !action.equals(DISABLE)) {
            this.messages.send(sender, "space.usage");
            return true;
        }
        Optional<Feature> feature = Feature.find(args[1]);
        if (feature.isEmpty()) {
            this.messages.send(sender, "space.unknown", args[1], String.join(", ", Feature.ids()));
            return true;
        }
        this.scheduler.runGlobal(() -> set(sender, feature.get(), action.equals(ENABLE)));
        return true;
    }

    private void list(CommandSender sender) {
        this.messages.send(sender, "space.header");
        for (Feature feature : Feature.values()) {
            String key = "space.entry.off";
            if (this.features.isOn(feature)) key = "space.entry.on";
            else if (this.features.isSwitchedOn(feature)) key = "space.entry.waiting";
            String template = this.messages.raw(key).replace(FEATURE_TOKEN, feature.id());
            String parent = feature.parent().map(Feature::id).orElse("");
            sender.sendMessage(Message.text(template, feature.id(), this.messages.text(feature.messageKey()), parent));
        }
    }

    /** On the global region. */
    private void set(CommandSender sender, Feature feature, boolean on) {
        if (!this.features.set(feature, on)) {
            this.messages.send(sender, on ? "space.already-on" : "space.already-off", feature.id());
            return;
        }
        this.logger.info(sender.getName() + " switched " + feature.id() + (on ? " on" : " off"));
        this.messages.send(sender, on ? "space.on" : "space.off", feature.id());
        if (on && !this.features.isOn(feature)) {
            String parent = feature.parent().map(Feature::id).orElse("");
            this.messages.send(sender, "space.needs", feature.id(), parent);
        }
        // Commands of a feature appear and disappear with it
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, player::updateCommands, null);
        }
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (String action : List.of(ENABLE, DISABLE)) {
            root.then(nodes.choices(nodes.literal(action), Feature.ids(), null));
        }
    }
}
