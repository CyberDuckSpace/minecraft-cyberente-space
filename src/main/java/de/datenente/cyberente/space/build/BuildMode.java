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
import java.util.function.BiConsumer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Who builds in protected zones right now: admins switch it on with {@code /build}, it ends with their visit. What they carry
 * meanwhile is up to {@link BuildThings}.
 */
public class BuildMode {

    public static final String PERMISSION = "cyberente.build";

    private final Set<UUID> builders = ConcurrentHashMap.newKeySet();

    private volatile BiConsumer<Player, Boolean> turned = (player, isOn) -> {};

    /** @param listener called on the thread of a player when it starts or ends for him */
    public void onTurn(BiConsumer<Player, Boolean> listener) {
        this.turned = listener;
    }

    void start(Player player) {
        this.builders.add(player.getUniqueId());
        this.turned.accept(player, true);
    }

    /** @return whether it was on */
    boolean end(Player player) {
        boolean wasOn = this.builders.remove(player.getUniqueId());
        if (wasOn) this.turned.accept(player, false);
        return wasOn;
    }

    /** From any thread. */
    public boolean isOn(@Nullable Entity entity) {
        return entity instanceof Player player
                && this.builders.contains(player.getUniqueId())
                && player.hasPermission(PERMISSION);
    }
}
