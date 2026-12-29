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
package de.datenente.cyberente.space.vehicles;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class VehicleCommand extends Command implements TreeCommand {

    /** Permission for {@code /vehicle}, the car menu and the help topic. */
    public static final String PERMISSION = "cyberente.vehicle";

    /** {@code /vehicle horn}: English only, no German twin in the suggestions (User, 2026-12-19). */
    static final List<String> HORN_WORDS = List.of("horn");

    /** {@code /vehicle color}: English only, like {@link #HORN_WORDS}. */
    static final List<String> COLOR_WORDS = List.of("color");

    /** Messages key prefix of the model names: {@code vehicle.model.name.<id>}. */
    public static final String MODEL_NAME_PREFIX = "vehicle.model.name.";

    private final CarGarage garage;

    private final ShipHangar hangar;

    /** For drivers that of their vehicle. */
    private final Consumer<Player> menu;

    private final FootMenu footMenu;

    private final HornMenu horns;

    private final Vehicles vehicles;
    private final ActionCommands actions;

    private final Messages messages;

    VehicleCommand(
            CarGarage garage,
            ShipHangar hangar,
            Consumer<Player> menu,
            FootMenu footMenu,
            HornMenu horns,
            Vehicles vehicles,
            ActionCommands actions,
            Messages messages) {
        super(
                "vehicle",
                messages.raw("command.vehicle.menu"),
                messages.raw("command.vehicle.usage-menu"),
                List.of("vh"));
        this.setPermission(PERMISSION);
        this.garage = garage;
        this.hangar = hangar;
        this.menu = menu;
        this.footMenu = footMenu;
        this.horns = horns;
        this.vehicles = vehicles;
        this.actions = actions;
        this.messages = messages;
    }

    /** Nobody sees the command while cars and spaceships are switched off. */
    @Override
    public boolean testPermissionSilent(@NotNull CommandSender target) {
        return (this.garage.isEnabled() || this.hangar.isEnabled()) && super.testPermissionSilent(target);
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.garage.isEnabled() && !this.hangar.isEnabled()) {
            this.messages.send(sender, "vehicle.off");
            return true;
        }
        if (!this.testPermission(sender)) return true;

        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }

        if (args.length == 0) {
            this.menu.accept(player);
            return true;
        }
        String firstWord = args[0];
        String first = firstWord.toLowerCase(Locale.ROOT);
        if (this.actions.execute(
                player,
                Stream.of(args).map(word -> word.toLowerCase(Locale.ROOT)).toList())) return true;
        if (HORN_WORDS.contains(first)) {
            horn(player, args);
            return true;
        }
        if (COLOR_WORDS.contains(first)) {
            color(player, args);
            return true;
        }

        this.messages.send(sender, "vehicle.usage-colors", String.join(", ", CarColors.NAMES));
        return true;
    }

    /** {@code /vehicle color <color>}: paints the vehicle the player drives, or the one in their hand. */
    void color(Player player, String[] args) {
        String color = args.length == 2 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (!CarColors.BLOCKS.containsKey(color)) {
            this.messages.send(player, "vehicle.usage-colors", String.join(", ", CarColors.NAMES));
            return;
        }
        Optional<Vehicle> driven = this.vehicles.drivenBy(player);
        driven.ifPresent(vehicle -> vehicle.setColor(color));
        if (driven.isPresent() || this.hangar.paintHeld(player, color) || this.garage.paintHeld(player, color)) {
            this.messages.send(player, "vehicle.color.painted", this.messages.raw(CarColors.NAME_PREFIX + color));
        } else {
            this.messages.send(player, "vehicle.color.none");
        }
    }

    /** {@code /vehicle horn [kind]}: takes this horn for the vehicles it belongs to and plays it; without a kind the menu opens. */
    void horn(Player player, String[] args) {
        if (args.length == 1) {
            this.footMenu.openHorns(player);
            return;
        }
        HornKind horn = args.length == 2 ? HornKind.parse(args[1]).orElse(null) : null;
        HornGroup group = horn == null ? null : HornGroup.of(horn);
        if (!HornGroup.IN_USE.contains(group)) {
            this.messages.send(player, "vehicle.horn.usage-kinds", String.join("|", HornKind.inputs()));
            return;
        }
        this.horns.take(player, group, horn);
        this.messages.send(player, "horns.taken", this.messages.text(group.nameKey()), this.horns.name(horn));
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (String word : HORN_WORDS) {
            root.then(nodes.choices(nodes.literal(word), HornKind.inputs(), null));
        }
        for (String word : COLOR_WORDS) {
            root.then(nodes.choices(nodes.literal(word), CarColors.NAMES, null));
        }
        this.actions.arguments(root, nodes);
    }
}
