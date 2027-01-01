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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.shop.ShopCommand;
import de.datenente.cyberente.warps.WarpCommand;
import de.datenente.cyberente.warps.Warps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** One base: what it is, where it is, what there is, and how to get there. For the console the same as text. */
final class BaseMenu {

    private static final String WARP_COMMAND = "warp ";

    private final Messages messages;
    private final Menus menus;
    private final BaseGuide guide;
    private final BaseFacilities facilities;
    private final Travel travel;

    /** Null for bases that are like all others. */
    private final @Nullable BaseExtra extra;

    /**
     * How players get there without a way.
     *
     * @param isOn whether there is {@code /warp}
     */
    record Travel(Warps warps, BooleanSupplier isOn) {}

    BaseMenu(
            Messages messages,
            Menus menus,
            BaseGuide guide,
            BaseFacilities facilities,
            Travel travel,
            @Nullable BaseExtra extra) {
        this.messages = messages;
        this.menus = menus;
        this.guide = guide;
        this.facilities = facilities;
        this.travel = travel;
        this.extra = extra;
    }

    // region Showing
    /** On the thread of the player. */
    void open(Player player, OfficialBase base, @Nullable Consumer<Player> back) {
        Menu.Builder menu = Menu.list(base.name()).oneColumn();
        texts(base).forEach(menu::text);
        menu.button(MenuEntry.of(
                        this.messages.text("base.menu.compass"),
                        Material.COMPASS,
                        clicker -> this.guide.show(clicker, base.id()))
                .withChosen(this.guide.isGoal(player, base)));
        Component obstacle = warpObstacle(player, base).orElse(null);
        if (obstacle == null) {
            menu.button(MenuEntry.of(
                    this.messages.text("base.menu.warp"),
                    Material.ENDER_PEARL,
                    clicker -> clicker.performCommand(WARP_COMMAND + base.id())));
        } else {
            menu.text(obstacle);
        }
        boolean isTown = base.kind() == OfficialBase.Kind.TOWN;
        this.facilities
                .shop(base)
                .filter(goods -> player.hasPermission(ShopCommand.PERMISSION))
                .ifPresent(goods -> menu.button(MenuEntry.of(
                        this.messages.text(isTown ? "base.menu.market" : "base.menu.shop"), Material.EMERALD, goods)));
        extraOf(base).ifPresent(more -> menu.buttons(more.buttons(player, clicker -> open(clicker, base, back))));
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    void tell(CommandSender sender, OfficialBase base) {
        sender.sendMessage(new ChatList(this.messages).title(base.name()));
        texts(base).forEach(sender::sendMessage);
    }

    Optional<BaseExtra> extraOf(OfficialBase base) {
        return Optional.ofNullable(this.extra).filter(more -> more.base().equals(base.id()));
    }
    // endregion

    // region Texts
    private List<Component> texts(OfficialBase base) {
        List<Component> texts = new ArrayList<>();
        texts.add(this.messages.text(base.aboutKey()));
        texts.add(this.guide.describe("base.menu.place", base));
        List<Component> facilities = this.facilities.in(base);
        if (!facilities.isEmpty()) texts.add(this.messages.text("base.menu.there", joined(facilities)));
        List<Component> leaders = this.facilities.leaders(base);
        if (!leaders.isEmpty()) texts.add(this.messages.text("base.menu.leaders", joined(leaders)));
        List<Component> games = this.facilities.games(base);
        if (!games.isEmpty()) texts.add(this.messages.text("base.menu.games", joined(games)));
        return texts;
    }

    private static Component joined(List<Component> parts) {
        return Component.join(JoinConfiguration.commas(true), parts);
    }
    // endregion

    /** Why this player cannot warp there now; empty if he can. */
    private Optional<Component> warpObstacle(Player player, OfficialBase base) {
        if (!this.travel.isOn().getAsBoolean()) return Optional.of(this.messages.text("base.menu.no-warps"));
        if (!player.hasPermission(WarpCommand.PERMISSION))
            return Optional.of(this.messages.text("base.menu.no-permission"));
        boolean isOpen = this.travel.warps().find(base.id()).isPresent();
        return isOpen ? Optional.empty() : Optional.of(this.messages.text("base.menu.warp-closed"));
    }
}
