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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** {@code /vehicle give [category] [model] [amount] [player]}; what is missing is chosen in a menu. */
final class VehicleGive {

    static final String WORD = "give";

    /** The same as for giving any other item of CyberEnte. */
    static final String PERMISSION = "cyberente.give";

    static final int MAX_AMOUNT = 64;

    /** What happens with a request. */
    enum Answer {
        GIVE,
        /** Like everybody else: a car by the rules of {@code /vehicle}, a spaceship not at all. */
        FETCH,
        FORBIDDEN;

        static Answer to(boolean mayGive, int amount, boolean forOther) {
            if (mayGive) return GIVE;
            return amount > 1 || forOther ? FORBIDDEN : FETCH;
        }
    }

    private final VehicleCatalog catalog;
    private final VehicleGiveMenu menu;
    private final TaskScheduler scheduler;
    private final Messages messages;

    VehicleGive(VehicleCatalog catalog, VehicleGiveMenu menu, TaskScheduler scheduler, Messages messages) {
        this.catalog = catalog;
        this.menu = menu;
        this.scheduler = scheduler;
        this.messages = messages;
    }

    // region Command
    /** @param words what follows after {@code give} */
    void execute(CommandSender sender, List<String> words) {
        if (words.size() > 4) {
            usage(sender);
            return;
        }
        Player self = sender instanceof Player player ? player : null;
        if (words.isEmpty()) {
            if (self == null) usage(sender);
            else this.menu.categories(self);
            return;
        }
        String categoryWord = words.getFirst().toLowerCase(Locale.ROOT);
        Optional<VehicleCategory> category = this.catalog.find(categoryWord);
        if (category.isEmpty()) {
            usage(sender);
            return;
        }
        if (words.size() == 1) {
            if (self == null) usage(sender);
            else this.menu.models(self, category.get());
            return;
        }
        order(sender, self, category.get(), words.subList(1, words.size()));
    }

    /** @param words model, amount and player */
    private void order(CommandSender sender, @Nullable Player self, VehicleCategory category, List<String> words) {
        String model = words.getFirst().toLowerCase(Locale.ROOT);
        int amount = words.size() > 1 ? amount(words.get(1)) : 1;
        if (!category.models().contains(model) || amount == 0) {
            usage(sender);
            return;
        }
        Player receiver = words.size() > 2 ? Bukkit.getPlayerExact(words.get(2)) : self;
        if (receiver == null) {
            if (words.size() > 2) this.messages.send(sender, "common.player-offline", words.get(2));
            else usage(sender);
            return;
        }
        switch (Answer.to(sender.hasPermission(PERMISSION), amount, !receiver.equals(sender))) {
            case GIVE -> give(sender, receiver, category, model, amount);
            case FETCH -> category.fetch(receiver, model);
            case FORBIDDEN -> this.messages.send(sender, "vehicle.give.forbidden");
        }
    }

    /** @return 0 if it is no number the command takes */
    static int amount(String word) {
        try {
            int amount = Integer.parseInt(word);
            return amount < 1 || amount > MAX_AMOUNT ? 0 : amount;
        } catch (NumberFormatException noNumber) {
            return 0;
        }
    }

    private void usage(CommandSender sender) {
        List<String> ids =
                this.catalog.offered().stream().map(VehicleCategory::id).toList();
        this.messages.send(sender, "vehicle.give.usage", String.join("|", ids));
    }
    // endregion

    /** Folia: the receiver may be in another region than the sender. */
    private void give(CommandSender sender, Player receiver, VehicleCategory category, String model, int amount) {
        this.scheduler.runOn(
                receiver,
                () -> {
                    List<ItemStack> items = new ArrayList<>();
                    for (int i = 0; i < amount; i++) items.add(category.item(receiver, model));
                    Location place = receiver.getLocation();
                    receiver.getInventory()
                            .addItem(items.toArray(ItemStack[]::new))
                            .values()
                            .forEach(rest -> place.getWorld().dropItem(place, rest));
                    String name = category.name(model);
                    this.messages.send(receiver, "vehicle.give.received", amount, name);
                    if (!receiver.equals(sender)) {
                        this.messages.send(sender, "vehicle.give.given", receiver.getName(), amount, name);
                    }
                },
                null);
    }

    /** Only the models of the chosen category are suggested; amount and player only to those who may use them. */
    LiteralArgumentBuilder<CommandSourceStack> arguments(Nodes nodes) {
        Predicate<CommandSourceStack> mayGive = source -> source.getSender().hasPermission(PERMISSION);
        LiteralArgumentBuilder<CommandSourceStack> give = nodes.literal(WORD);
        for (VehicleCategory category : this.catalog.all()) {
            give.then(nodes.choices(
                    nodes.literal(category.id()),
                    category.words(),
                    nodes.integer("amount", 1, MAX_AMOUNT).requires(mayGive).then(nodes.player("player"))));
        }
        return give;
    }
}
