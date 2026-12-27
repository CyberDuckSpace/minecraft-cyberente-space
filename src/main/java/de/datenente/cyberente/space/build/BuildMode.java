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
package de.datenente.cyberente.space.build;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jspecify.annotations.Nullable;

/**
 * Who may change protected places (lobby, stations, landing pads) at the moment. Admins switch it on for themselves with
 * {@code /build}, so nobody breaks something there by accident; it ends when they leave.
 */
public final class BuildMode implements Listener {

    public static final String PERMISSION = "cyberente.build";

    private final Set<UUID> builders = ConcurrentHashMap.newKeySet();

    /** @return whether it is on now */
    boolean toggle(Player player) {
        UUID id = player.getUniqueId();
        if (this.builders.remove(id)) return false;
        this.builders.add(id);
        return true;
    }

    public boolean isOn(@Nullable Entity entity) {
        return entity instanceof Player player
                && this.builders.contains(player.getUniqueId())
                && player.hasPermission(PERMISSION);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.builders.remove(event.getPlayer().getUniqueId());
    }
}
