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

import de.datenente.cyberente.modes.PlayModeChangeEvent;
import de.datenente.cyberente.space.waiting.ThingsBackEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Finishes what was open when the player left or the server crashed: {@link RewardGrant}s that did not arrive, rewards for a
 * storage and {@link HandIn}s without an answer. The party can have finished a mission without the player as well.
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
        handOut(event.getPlayer());
    }

    /** What the party has earned meanwhile. */
    @EventHandler
    public void onChangedMode(PlayModeChangeEvent event) {
        if (event.getTo().isMain()) handOut(event.getPlayer());
    }

    @EventHandler
    public void onThingsBack(ThingsBackEvent event) {
        handOut(event.getPlayer());
    }

    /** One after the other: the marks of the player only keep what was open before. */
    private void handOut(Player player) {
        this.rewards.handOutOpen(player, () -> this.rewards.payOpen(player));
    }
}
