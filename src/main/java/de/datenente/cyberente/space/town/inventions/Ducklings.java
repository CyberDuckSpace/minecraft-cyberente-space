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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The wind-up ducklings that are walking right now, one for each player. A click winds one up, the next one puts it away. It is
 * gone when its owner leaves, changes the world or becomes invisible.
 */
final class Ducklings implements Listener {

    /** Nobody clicks it on and off all the time. */
    static final int PAUSE_TICKS = 20;

    private final Ducks ducks;
    private final Messages messages;
    private final InventionRules rules;
    private final BooleanSupplier hasModel;
    private final Function<Player, Optional<Location>> rides;
    private final Map<UUID, Duckling> walking = new ConcurrentHashMap<>();

    /**
     * @param hasModel whether the resource pack of the server knows how one looks
     * @param rides see {@link InventionModule}
     */
    Ducklings(
            Ducks ducks,
            Messages messages,
            InventionRules rules,
            BooleanSupplier hasModel,
            Function<Player, Optional<Location>> rides) {
        this.rides = rides;
        this.ducks = ducks;
        this.messages = messages;
        this.rules = rules;
        this.hasModel = hasModel;
    }

    /** On the player's thread. */
    void use(Player player, ItemStack item) {
        if (player.hasCooldown(item)) return;
        player.setCooldown(item, PAUSE_TICKS);
        if (putAway(player)) {
            player.sendActionBar(this.messages.text("town.invention.duckling.away"));
            return;
        }
        if (!this.rules.work(player)) {
            player.sendActionBar(this.messages.text("town.invention.not-here"));
            return;
        }
        if (this.rules.isHidden(player)) {
            player.sendActionBar(this.messages.text("town.invention.duckling.hidden"));
            return;
        }
        Duckling duckling = new Duckling(this.ducks, player, this.hasModel, this.rides);
        this.walking.put(player.getUniqueId(), duckling);
        duckling.live(this::mayStay, () -> this.walking.remove(player.getUniqueId(), duckling));
        player.playSound(player.getLocation(), Sound.BLOCK_COPPER_BULB_TURN_ON, SoundCategory.PLAYERS, 0.6f, 1.6f);
        player.sendActionBar(this.messages.text("town.invention.duckling.here"));
    }

    private boolean mayStay(Player owner) {
        return this.rules.work(owner) && !this.rules.isHidden(owner);
    }

    private boolean putAway(Player owner) {
        Duckling duckling = this.walking.remove(owner.getUniqueId());
        if (duckling == null) return false;
        duckling.remove();
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        putAway(event.getPlayer());
    }

    @EventHandler
    public void onWorld(WorldChangedEvent event) {
        putAway(event.getPlayer());
    }
}
