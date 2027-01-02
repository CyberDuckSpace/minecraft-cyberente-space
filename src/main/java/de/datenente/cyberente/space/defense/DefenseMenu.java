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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.UnaryOperator;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Where the owner of a laser chooses what it shoots at. On the thread of the player. */
final class DefenseMenu {

    /** Whoever walks away while it is open changes nothing (blocks). */
    private static final double REACH = 8;

    private final Menus menus;
    private final Messages messages;
    private final List<TargetKind> kinds;
    private final LaserBattery battery;
    private final Charging charging;

    /** Charges a laser with an energy cell of the player. */
    interface Charging {

        /** @return whether they had one and it was needed */
        boolean charge(Player player, Block laser);
    }

    DefenseMenu(Menus menus, Messages messages, List<TargetKind> kinds, LaserBattery battery, Charging charging) {
        this.menus = menus;
        this.messages = messages;
        this.kinds = kinds;
        this.battery = battery;
        this.charging = charging;
    }

    /**
     * @param status what the laser lacks, or that it is ready
     * @param showRange switches its border on and off
     */
    void open(Player player, Block block, Component status, Runnable showRange) {
        LaserData laser = LaserData.of(block).orElse(null);
        if (laser == null) return;
        Menu.Builder menu = Menu.list(this.messages.text("defense.title")).text(status);
        for (TargetKind kind : this.kinds) {
            boolean isOn = laser.targets().contains(kind.id());
            menu.button(MenuEntry.of(
                            this.messages.text(
                                    isOn ? "defense.target.on" : "defense.target.off",
                                    this.messages.text(kind.nameKey())),
                            kind.icon(),
                            clicker -> {
                                change(clicker, block, data -> data.switched(kind.id()));
                                open(clicker, block, status, showRange);
                            })
                    .withHint(this.messages.text(kind.hintKey()))
                    .withChosen(isOn));
        }
        if (this.battery.isOn()) {
            menu.button(MenuEntry.of(
                            this.messages.text("defense.battery", this.battery.percent(laser)),
                            Material.ECHO_SHARD,
                            clicker -> {
                                if (isHere(clicker, block)) this.charging.charge(clicker, block);
                                open(clicker, block, status, showRange);
                            })
                    .withHint(this.messages.text("defense.battery.hint")));
        }
        menu.button(MenuEntry.of(this.messages.text("defense.range"), Material.SPYGLASS, clicker -> showRange.run()));
        this.menus.show(player, menu.oneColumn().build());
    }

    private void change(Player player, Block block, UnaryOperator<LaserData> change) {
        if (!isHere(player, block)) return;
        LaserData.of(block).ifPresent(data -> change.apply(data).save(block));
    }

    private static boolean isHere(Player player, Block block) {
        Location middle = block.getLocation().toCenterLocation();
        return player.getWorld().equals(block.getWorld())
                && player.getLocation().distanceSquared(middle) <= REACH * REACH
                && Bukkit.isOwnedByCurrentRegion(block);
    }
}
