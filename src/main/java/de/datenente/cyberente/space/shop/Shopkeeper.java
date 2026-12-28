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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.StationNpc;
import de.datenente.cyberente.space.npc.StationNpcs;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/** Nova: one in every lobby and every finished station, and those admins have placed. */
final class Shopkeeper implements Listener {

    private final StationNpc nova;

    /**
     * @param enabled whether the shop is open at the moment
     * @param onClick opens the shop, or says that it is closed
     */
    Shopkeeper(StationNpcs npcs, Messages messages, BooleanSupplier enabled, Consumer<Player> onClick) {
        this.nova = npcs.add(
                new NpcPerson(
                        NpcSkin.NOVA,
                        messages.text("shop.npc.name"),
                        messages.text("shop.npc.description"),
                        player -> messages.text("shop.npc.greeting", player.getName())),
                enabled,
                onClick);
    }

    /** Takes her place in every station, as soon as it is finished. */
    void moveIn(MoonStation station, LandingPads pads) {
        station.onReady(world -> station.shopPlace(world).ifPresent(this.nova::standAt));
        pads.onReady(world -> pads.shopPlace(world).ifPresent(this.nova::standAt));
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        moveInto(event.getWorld());
    }

    /** A lobby comes as a whole, so her place is there at once. */
    private void moveInto(World world) {
        if (LobbyGenerator.isLobby(world)) this.nova.standAt(LobbyGenerator.shopPlace(world));
    }

    // region Placed by admins
    /** On the player's thread. */
    void place(Player player) {
        this.nova.create(player);
    }

    /** Removes the nearest one an admin has placed; false if there is none. On the player's thread. */
    boolean remove(Player player) {
        return this.nova.remove(player);
    }
    // endregion
}
