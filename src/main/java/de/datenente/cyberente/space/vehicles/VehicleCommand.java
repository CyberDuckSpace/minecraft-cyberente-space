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
import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.utils.Message;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class VehicleCommand extends Command implements TreeCommand {

    /** Permission for {@code /vehicle}, the car menu and the help topic. */
    public static final String PERMISSION = "cyberente.vehicle";

    /** Permission to get a car in the menu; without it players have to craft or trade one. */
    static final String GET_PERMISSION = "cyberente.vehicle.get";

    /** {@code /vehicle horn}: English only, no German twin in the suggestions (User, 2026-12-19). */
    static final List<String> HORN_WORDS = List.of("horn");

    /** {@code /vehicle color}: English only, like {@link #HORN_WORDS}. */
    static final List<String> COLOR_WORDS = List.of("color");

    /** {@code /vehicle model}: English only, like {@link #HORN_WORDS}. */
    static final List<String> MODEL_WORDS = List.of("model");

    /** Messages key prefix of the model names: {@code vehicle.model.name.<id>}. */
    public static final String MODEL_NAME_PREFIX = "vehicle.model.name.";

    /** Token in messages.json for the model inside the click argument. */
    static final String MODEL_TOKEN = "%model%";

    /** Token in messages.json for the colour inside the click argument. */
    static final String COLOR_TOKEN = "%color%";

    /** Token in messages.json for the horn name inside the click argument (placeholders do not work there). */
    static final String HORN_TOKEN = "%horn%";

    private final CarGarage garage;

    private final CarMenu carMenu;

    private final BedrockPlayers bedrockPlayers;

    private final Messages messages;

    public VehicleCommand(CarGarage garage, CarMenu carMenu, BedrockPlayers bedrockPlayers, Messages messages) {
        super("vehicle", messages.raw("command.vehicle.choose"), messages.raw("command.vehicle.usage"), List.of("vh"));
        this.setPermission(PERMISSION);
        this.garage = garage;
        this.carMenu = carMenu;
        this.bedrockPlayers = bedrockPlayers;
        this.messages = messages;
    }

    /** Nobody sees the command while cars are switched off. */
    @Override
    public boolean testPermissionSilent(@NotNull CommandSender target) {
        return this.garage.isEnabled() && super.testPermissionSilent(target);
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.garage.isEnabled()) {
            this.messages.send(sender, "vehicle.off");
            return true;
        }
        if (!this.testPermission(sender)) return true;

        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }

        if (args.length == 0) {
            this.carMenu.carMenu(player);
            return true;
        }
        String firstWord = args[0];
        String first = firstWord.toLowerCase(Locale.ROOT);
        if (HORN_WORDS.contains(first)) {
            horn(player, args);
            return true;
        }
        if (COLOR_WORDS.contains(first)) {
            color(player, args);
            return true;
        }
        if (MODEL_WORDS.contains(first)) {
            model(player, args);
            return true;
        }

        this.messages.send(sender, "vehicle.help", String.join(", ", CarColors.NAMES));
        return true;
    }

    /**
     * {@code /vehicle color [color]}: chooses the colour of the player's cars (the car they drive is repainted at once);
     * without one shows the colours to choose from.
     */
    void color(Player player, String[] args) {
        if (args.length == 1) {
            if (this.bedrockPlayers.isBedrock(player)) {
                this.carMenu.colorMenu(player);
            } else {
                listColors(player);
            }
            return;
        }
        String colorWord = args[1];
        String colorName = colorWord.toLowerCase(Locale.ROOT);
        if (args.length > 2 || !CarColors.BLOCKS.containsKey(colorName)) {
            this.messages.send(player, "vehicle.help", String.join(", ", CarColors.NAMES));
            return;
        }
        this.garage.setColor(player, colorName);
        this.messages.send(player, "vehicle.color.chosen", this.messages.raw(CarColors.NAME_PREFIX + colorName));
    }

    /** The colours in one line, the current one marked; a click chooses one. */
    void listColors(Player player) {
        String current = this.garage.chosenBy(player).color();
        Component line = this.messages.text("vehicle.color.list.title");
        String template = this.messages.raw("vehicle.color.list.entry");
        for (String color : CarColors.NAMES) {
            String name = this.messages.raw(CarColors.NAME_PREFIX + color);
            // Colour names are fixed lower-case words, so they may go into the raw click argument
            Component entry = color.equals(current)
                    ? this.messages.text("vehicle.color.list.current", name)
                    : Message.text(template.replace(COLOR_TOKEN, color), name);
            line = line.append(Component.space()).append(entry);
        }
        player.sendMessage(line);
    }

    /**
     * {@code /vehicle model [model]}: chooses the model of the player's cars; without one shows the models to
     * choose from (Bedrock: form).
     */
    void model(Player player, String[] args) {
        if (args.length == 1) {
            if (this.bedrockPlayers.isBedrock(player)) {
                this.carMenu.modelMenu(player);
            } else {
                listModels(player);
            }
            return;
        }
        String modelName = args[1];
        Optional<CarModel> parsed = this.garage.models().stream()
                .filter(model -> model.id().equalsIgnoreCase(modelName))
                .findFirst();
        if (args.length > 2 || parsed.isEmpty()) {
            this.messages.send(
                    player,
                    "vehicle.model.usage",
                    this.garage.models().stream().map(CarModel::id).collect(Collectors.joining("|")));
            return;
        }
        CarModel model = parsed.get();
        this.garage.setModel(player, model);
        this.messages.send(player, "vehicle.model.selected", this.messages.raw(MODEL_NAME_PREFIX + model.id()));
    }

    /** All models, one line each; a click chooses one (the current one is marked). */
    void listModels(Player player) {
        String current = this.garage.chosenBy(player).model().id();
        ChatList look = new ChatList(this.messages);
        player.sendMessage(look.title(this.messages.text("vehicle.model.list.title")));
        for (CarModel model : this.garage.models()) {
            String id = model.id();
            String name = this.messages.raw(MODEL_NAME_PREFIX + id);
            long kmh = this.garage.maxSpeedKmh(player, model);
            if (id.equals(current)) {
                this.messages.send(player, "vehicle.model.list.current", name, kmh, model.places());
                continue;
            }
            // Model ids are fixed lower-case words (CarModels.ID_PATTERN), so they may go into the click argument
            String template = this.messages.raw("vehicle.model.list.choice").replace(MODEL_TOKEN, id);
            player.sendMessage(look.row(Message.text(template, name, kmh, model.places())));
        }
    }

    /**
     * {@code /vehicle horn [kind]}: chooses the given horn and plays it once. Without a kind: Bedrock gets the form, Java
     * a clickable list.
     */
    void horn(Player player, String[] args) {
        if (args.length == 1) {
            if (this.bedrockPlayers.isBedrock(player)) {
                this.carMenu.hornMenu(player);
            } else {
                listHorns(player);
            }
            return;
        }
        if (args.length > 2) {
            this.messages.send(player, "vehicle.horn.usage");
            return;
        }
        String kindName = args[1];
        Optional<HornKind> parsed = HornKind.parse(kindName);
        if (parsed.isEmpty()) {
            this.messages.send(player, "vehicle.horn.usage");
            return;
        }
        HornKind kind = parsed.get();
        this.garage.setHorn(player, kind);
        this.messages.send(player, "vehicle.horn.chosen", this.messages.raw(kind.messageKey()));
        this.garage.previewHorn(player, kind);
    }

    /** All horns, one line each; a click chooses one (the current one is marked). */
    void listHorns(Player player) {
        HornKind current = this.garage.chosenBy(player).horn();
        ChatList look = new ChatList(this.messages);
        player.sendMessage(look.title(this.messages.text("vehicle.horn.list.header")));
        for (HornKind kind : HornKind.values()) {
            String name = this.messages.raw(kind.messageKey());
            if (kind == current) {
                this.messages.send(player, "vehicle.horn.list.current", name);
                continue;
            }
            // The German name is a fixed lower-case word, so it may go into the raw click argument
            String template = this.messages.raw("vehicle.horn.list.choice").replace(HORN_TOKEN, kind.id());
            player.sendMessage(look.row(Message.text(template, name)));
        }
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (String word : HORN_WORDS) {
            root.then(nodes.choices(nodes.literal(word), HornKind.inputs(), null));
        }
        for (String word : COLOR_WORDS) {
            root.then(nodes.choices(nodes.literal(word), CarColors.NAMES, null));
        }
        for (String word : MODEL_WORDS) {
            root.then(nodes.choices(nodes.literal(word), this.garage.allModelIds(), null));
        }
    }
}
