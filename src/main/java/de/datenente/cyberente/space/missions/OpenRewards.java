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

import de.datenente.cyberente.space.modes.PlayMode;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Finishes what was open when the player left or the server crashed: {@link RewardGrant}s that did not arrive and {@link
 * HandIn}s without an answer.
 */
final class OpenRewards implements Listener {

    private final MissionRewards rewards;
    private final HandIns handIns;

    OpenRewards(MissionRewards rewards, HandIns handIns) {
        this.rewards = rewards;
        this.handIns = handIns;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.handIns.arrive(event.getPlayer());
        this.rewards.handOutOpen(event.getPlayer());
    }

    /** What the party has earned meanwhile. */
    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        if (!PlayMode.of(event.getFrom()).hasTrade()) this.rewards.handOutOpen(event.getPlayer());
    }
}
