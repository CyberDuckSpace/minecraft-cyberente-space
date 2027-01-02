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
package de.datenente.cyberente.space.features;

import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/**
 * What costs nothing in creative mode for who has the permission, each with a switch of its own. What another player gets for it is never free.
 *
 * @param coins what the server sells
 * @param items the material for what is built, made better or repaired
 * @param missions the items and the material a mission wants
 */
public record CreativeFree(BooleanSupplier coins, BooleanSupplier items, BooleanSupplier missions) {

    public static final String PERMISSION = "cyberente.creative.free";

    public static CreativeFree of(Features features) {
        return new CreativeFree(
                features.when(Feature.FREE_COINS),
                features.when(Feature.FREE_ITEMS),
                features.when(Feature.FREE_MISSIONS));
    }

    public boolean coins(Player player) {
        return isAllowed(player) && this.coins.getAsBoolean();
    }

    public boolean items(Player player) {
        return isAllowed(player) && this.items.getAsBoolean();
    }

    public boolean missions(Player player) {
        return isAllowed(player) && this.missions.getAsBoolean();
    }

    private static boolean isAllowed(Player player) {
        return player.getGameMode() == GameMode.CREATIVE && player.hasPermission(PERMISSION);
    }
}
