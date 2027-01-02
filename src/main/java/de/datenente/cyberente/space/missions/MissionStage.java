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

import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/**
 * A stage of a {@link Mission}.
 *
 * @param number from 1
 * @param goal how many items to deliver, animals to save and so on
 * @param coins paid out by the {@link MissionWallet}
 * @param distance of its places from the station; null for near ones
 * @param coinItem so much money the player gets as an item, besides the coins; 0 for none
 */
public record MissionStage(
        int number,
        int goal,
        int coins,
        int experience,
        List<Reward> rewards,
        @Nullable Distance distance,
        int coinItem) {

    /** Some items. */
    public record Reward(MissionItem item, int amount) {

        /** Takes all of them out of an inventory that has them. */
        public static List<ItemStack> take(PlayerInventory inventory, List<Reward> kinds) {
            return kinds.stream()
                    .flatMap(kind -> kind.item().stacks(kind.item().take(inventory, kind.amount())).stream())
                    .toList();
        }
    }

    /** The items of the reward. */
    List<ItemStack> stacks() {
        return this.rewards.stream()
                .flatMap(kind -> kind.item().stacks(kind.amount()).stream())
                .toList();
    }

    /** Nearby and without an item with money. */
    public MissionStage(int number, int goal, int coins, int experience, List<Reward> rewards) {
        this(number, goal, coins, experience, rewards, null, 0);
    }
}
