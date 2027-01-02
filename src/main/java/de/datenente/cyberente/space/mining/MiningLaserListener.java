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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.space.vehicles.controls.HeldButton;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The buttons of the {@link MiningLaser}: it mines while the right button is held. On Bedrock a right click into the air does
 * not arrive, and neither does it when a button is held there: a tap or click switches the beam on, the next one off.
 */
final class MiningLaserListener implements Listener {

    private static final long TICK_NANOS = 50_000_000L;

    private final MiningBeam.Services services;
    private final BedrockPlayers bedrockPlayers;

    private final Map<UUID, MiningBeam> beams = new ConcurrentHashMap<>();

    /** One click can arrive several times. */
    private final Map<UUID, HeldButton> buttons = new ConcurrentHashMap<>();

    MiningLaserListener(MiningBeam.Services services, BedrockPlayers bedrockPlayers) {
        this.services = services;
        this.bedrockPlayers = bedrockPlayers;
    }

    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        MiningLaser laser = this.services.tools().laser();
        if (event.getHand() != EquipmentSlot.HAND || !laser.is(event.getItem())) return;
        Player player = event.getPlayer();
        boolean isBedrock = this.bedrockPlayers.isBedrock(player);
        if (event.getAction().isLeftClick()) {
            // On Java the left button mines like a pickaxe
            if (!isBedrock) return;
            event.setCancelled(true);
        } else {
            if (!event.getAction().isRightClick() || opens(event)) return;
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.DENY);
        }
        press(player, isBedrock);
    }

    /** Doors and chests open as with any other item, unless the beam is on. */
    private boolean opens(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        return block != null
                && block.getType().isInteractable()
                && !Tag.REDSTONE_ORES.isTagged(block.getType())
                && !player.isSneaking()
                && !this.beams.containsKey(player.getUniqueId());
    }

    private void press(Player player, boolean isBedrock) {
        UUID id = player.getUniqueId();
        boolean isNew =
                this.buttons.computeIfAbsent(id, key -> new HeldButton()).press((int) (System.nanoTime() / TICK_NANOS));
        MiningBeam beam = this.beams.get(id);
        if (beam == null) {
            if (isNew || !isBedrock) start(player, isBedrock);
        } else if (!isBedrock) beam.press();
        else if (isNew) beam.stop();
    }

    private void start(Player player, boolean isBedrock) {
        if (!this.services.enabled().getAsBoolean()) {
            player.sendActionBar(this.services.messages().text("mining.off"));
            return;
        }
        if (!MiningBeam.canUse(player) || !this.services.tools().checkBattery(player)) return;
        this.services.tools().fit(player);
        UUID id = player.getUniqueId();
        MiningBeam beam = new MiningBeam(this.services, player, !isBedrock, () -> this.beams.remove(id));
        this.beams.put(id, beam);
        beam.start();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        this.buttons.remove(id);
        MiningBeam beam = this.beams.get(id);
        if (beam != null) beam.stop();
    }
}
