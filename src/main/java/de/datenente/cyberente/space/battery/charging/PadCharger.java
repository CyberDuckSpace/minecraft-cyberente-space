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
package de.datenente.cyberente.space.battery.charging;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.ChargeText;
import de.datenente.cyberente.space.battery.gear.Devices;
import de.datenente.cyberente.space.battery.gear.Devices.Carried;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Charges everything with a battery that somebody has with them while they stand on a {@link ChargingPad}. */
public final class PadCharger implements Consumer<Player> {

    /** The feet are a bit above or, after a jump, a bit in the block. */
    private static final double BELOW_FEET = 0.2;

    private final Devices devices;
    private final ChargeLook look;
    private final ChargeText text;
    private final Messages messages;
    private final Predicate<Player> hidden;
    private final double percentPerRound;

    /** What is less than a percent, of those who stand on one. */
    private final Map<UUID, Double> rests = new ConcurrentHashMap<>();

    /**
     * @param hidden whether somebody is invisible: sparks and noise would give them away
     * @param seconds for an empty battery; there is a round each second
     */
    public PadCharger(
            Devices devices,
            ChargeLook look,
            ChargeText text,
            Messages messages,
            Predicate<Player> hidden,
            int seconds) {
        this.devices = devices;
        this.look = look;
        this.text = text;
        this.messages = messages;
        this.hidden = hidden;
        this.percentPerRound = (double) Charge.FULL / seconds;
    }

    /** One round for one player, on their thread. */
    @Override
    public void accept(Player player) {
        Block floor = player.getLocation().subtract(0, BELOW_FEET, 0).getBlock();
        boolean isOnPad = !player.isDead()
                && !player.isInsideVehicle()
                && player.getGameMode() != GameMode.SPECTATOR
                && ChargingPad.isPad(floor);
        if (!isOnPad) {
            this.rests.remove(player.getUniqueId());
            return;
        }
        ChargingPad.restore(floor);
        List<Carried> empty = this.devices.carriedBy(player).stream()
                .filter(device -> charge(device).used() > 0)
                .toList();
        if (empty.isEmpty()) return;
        double sum = this.rests.getOrDefault(player.getUniqueId(), 0.0) + this.percentPerRound;
        int percent = (int) sum;
        this.rests.put(player.getUniqueId(), sum - percent);
        for (Carried device : empty) {
            Charge better = charge(device).drainedBy(-percent);
            better.save(device.item(), device.kind());
            this.look.show(device.item(), device.kind(), better);
        }
        show(
                player,
                floor,
                empty.stream().mapToInt(device -> charge(device).left()).min().orElseThrow());
    }

    private static Charge charge(Carried device) {
        return Charge.of(device.item(), device.kind());
    }

    /** @param left of the emptiest one */
    private void show(Player player, Block pad, int left) {
        boolean isFull = left == Charge.FULL;
        player.sendActionBar(
                isFull ? this.messages.text("battery.pad.full") : this.text.bar("battery.pad.charging", left));
        player.playSound(
                player,
                isFull ? Sound.BLOCK_BEACON_POWER_SELECT : Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.BLOCKS,
                isFull ? 0.5f : 0.3f,
                1.5f);
        if (this.hidden.test(player)) return;
        Location top = pad.getLocation().add(0.5, 1.1, 0.5);
        pad.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, top, 12, 0.35, 0.5, 0.35, 0.02);
    }
}
