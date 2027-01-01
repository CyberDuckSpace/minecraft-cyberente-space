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
package de.datenente.cyberente.space.missions;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /mission}: the accepted missions; to track, share and cancel them, and the levels. The rest is up to the {@link MissionAdmin}. */
public final class MissionCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.missions";

    private static final String LEVEL = "level";
    private static final String TRACK = "track";
    private static final String CANCEL = "cancel";
    private static final String SHARE = "share";
    private static final String ID = "mission";

    private final MissionOverview overview;
    private final MissionAdmin admin;
    private final Messages messages;
    private final BooleanSupplier enabled;

    MissionCommand(MissionOverview overview, MissionAdmin admin, Messages messages, BooleanSupplier enabled) {
        this("mission", List.of("mis"), overview, admin, messages, enabled);
    }

    private MissionCommand(
            String name,
            List<String> aliases,
            MissionOverview overview,
            MissionAdmin admin,
            Messages messages,
            BooleanSupplier enabled) {
        super(name, messages.raw("command.mission.description"), messages.raw("command.mission.usage-all"), aliases);
        this.setPermission(PERMISSION);
        this.overview = overview;
        this.admin = admin;
        this.messages = messages;
        this.enabled = enabled;
    }

    /** {@code /miss}, the short form from before there was {@code /mis}. */
    MissionCommand fromBefore() {
        return new MissionCommand("miss", List.of(), this.overview, this.admin, this.messages, this.enabled);
    }

    /** Nobody sees the command while missions are switched off. */
    @Override
    public boolean testPermissionSilent(@NotNull CommandSender target) {
        return this.enabled.getAsBoolean() && super.testPermissionSilent(target);
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(sender, "mission.disabled");
            return true;
        }
        if (!this.testPermission(sender)) return true;
        if (args.length > 0 && args[0].equalsIgnoreCase(MissionAdmin.NAME)) {
            if (sender.hasPermission(MissionAdmin.PERMISSION)) {
                this.admin.execute(sender, List.of(args).subList(1, args.length));
            } else {
                this.messages.send(sender, "common.no-permission");
            }
            return true;
        }
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        String id = args.length < 2 ? "" : args[1];
        switch (action) {
            case LEVEL -> this.overview.showLevels(player);
            case TRACK -> {
                if (id.isEmpty()) this.overview.show(player);
                else this.overview.track(player, id);
            }
            case CANCEL -> {
                if (id.isEmpty()) this.overview.askCancel(player);
                else this.overview.askCancel(player, id);
            }
            case SHARE -> {
                if (id.isEmpty()) this.overview.askShare(player);
                else this.overview.askShare(player, id);
            }
            default -> this.overview.show(player);
        }
        return true;
    }

    private List<String> acceptedIds(CommandSender sender) {
        return sender instanceof Player player ? this.overview.acceptedIds(player) : List.of();
    }

    private List<String> ownIds(CommandSender sender) {
        return sender instanceof Player player ? this.overview.ownIds(player) : List.of();
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(LEVEL));
        root.then(this.admin.arguments(nodes));
        for (String action : List.of(TRACK, CANCEL)) {
            root.then(nodes.literal(action).then(nodes.text(ID, (sender, args) -> acceptedIds(sender))));
        }
        root.then(nodes.literal(SHARE).then(nodes.text(ID, (sender, args) -> ownIds(sender))));
    }
}
