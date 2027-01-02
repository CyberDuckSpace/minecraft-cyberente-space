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
package de.datenente.cyberente.space.battery;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.BatteryConfig.Usage;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Drains and wears the devices. The items only have whole percent, so they do not change with every shot; what is less is
 * remembered for the player until it is a whole one.
 */
public final class Batteries implements DevicePower, Listener {

    /** What a player has used of a device and is not on the item yet. */
    private record Rest(DeviceKind kind, boolean isWear) {}

    private final BatteryConfig config;
    private final Messages messages;
    private final ChargeText text;
    private final ChargeLook look;
    private final BooleanSupplier enabled;
    private final Map<UUID, Map<Rest, Double>> rests = new ConcurrentHashMap<>();

    public Batteries(
            BatteryConfig config, Messages messages, ChargeText text, ChargeLook look, BooleanSupplier enabled) {
        this.config = config;
        this.messages = messages;
        this.text = text;
        this.look = look;
        this.enabled = enabled;
    }

    /** Whether it costs this player something to use this item. */
    private boolean counts(Player player, ItemStack item) {
        return this.enabled.getAsBoolean() && player.getGameMode() != GameMode.CREATIVE && !Gear.isGear(item);
    }

    // region Asking
    @Override
    public boolean works(Player player, ItemStack item, DeviceKind kind) {
        return !counts(player, item) || problem(Charge.of(item, kind)) == null;
    }

    @Override
    public boolean check(Player player, ItemStack item, DeviceKind kind) {
        String problem = counts(player, item) ? problem(Charge.of(item, kind)) : null;
        if (problem != null) player.sendActionBar(this.messages.text(problem));
        return problem == null;
    }

    private static @Nullable String problem(Charge charge) {
        if (charge.isWornOut()) return "battery.worn-out";
        return charge.isEmpty() ? "battery.empty" : null;
    }

    @Override
    public void show(Player player, ItemStack item, DeviceKind kind) {
        if (counts(player, item) && check(player, item, kind)) {
            player.sendActionBar(this.text.bar(Charge.of(item, kind)));
        }
    }

    @Override
    public Component hint(Player player, ItemStack item, DeviceKind kind) {
        return counts(player, item) ? this.text.hint(Charge.of(item, kind)) : Component.empty();
    }
    // endregion

    // region Using
    @Override
    public void use(Player player, ItemStack item, DeviceKind kind, double uses) {
        if (!counts(player, item)) return;
        Usage usage = this.config.usage(kind);
        Charge before = Charge.of(item, kind);
        int drain = whole(player, new Rest(kind, false), usage.drain(uses));
        int wear = whole(player, new Rest(kind, true), usage.wear(kind, uses));
        if (drain == 0 && wear == 0) return;
        if (kind.hasDurability()) {
            before.drainedBy(drain).save(item, kind);
            // The game asks others first, an enchantment may keep it
            EquipmentSlot slot = kind == DeviceKind.JETPACK ? EquipmentSlot.CHEST : EquipmentSlot.HAND;
            if (wear > 0) player.damageItemStack(slot, wear);
        } else {
            before.drainedBy(drain).wornBy(wear).save(item, kind);
        }
        Charge after = Charge.of(item, kind);
        this.look.show(item, kind, after);
        tell(player, kind, before, after);
    }

    /** What is a whole percent or point by now. */
    private int whole(Player player, Rest rest, double more) {
        Map<Rest, Double> mine = this.rests.computeIfAbsent(player.getUniqueId(), id -> new ConcurrentHashMap<>());
        double sum = mine.getOrDefault(rest, 0.0) + more;
        // Many small parts are never exactly one
        int whole = (int) Math.floor(sum + 1e-6);
        mine.put(rest, sum - whole);
        return whole;
    }

    private void tell(Player player, DeviceKind kind, Charge before, Charge after) {
        String problem = problem(after);
        if (problem != null) {
            player.sendActionBar(this.messages.text(problem));
            SoundGroup.WARNINGS.play(
                    player, player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.6f, 1.4f);
            return;
        }
        Component name = this.messages.text(kind.nameKey());
        if (this.text.isLow(after.left()) && !this.text.isLow(before.left())) {
            this.messages.send(player, "battery.low", name, after.left());
            SoundGroup.WARNINGS.play(
                    player, player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, SoundCategory.PLAYERS, 0.6f, 0.7f);
        }
        if (this.text.isLow(Charge.FULL - after.worn()) && !this.text.isLow(Charge.FULL - before.worn())) {
            this.messages.send(player, "battery.wearing", name, after.worn());
        }
    }
    // endregion

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.rests.remove(event.getPlayer().getUniqueId());
    }
}
