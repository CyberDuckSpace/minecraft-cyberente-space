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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import java.util.Arrays;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Puts on a space suit, which is only lent: it vanishes at the end of the tutorial, see {@link #takeBack}. */
final class SuitTask implements TutorialTask {

    static final String RUN = Gear.outsideRun("tutorial");

    private final Player player;

    private SuitTask(Player player) {
        this.player = player;
    }

    /** Empty if he wears something already or has no room: nobody has to clear up first. */
    static Optional<TutorialTask> begin(Player player, SuitItems suits) {
        ItemStack[] items = player.getInventory().getStorageContents();
        long room = Arrays.stream(items)
                .filter(item -> item == null || item.isEmpty())
                .count();
        boolean isNaked = Arrays.stream(player.getInventory().getArmorContents())
                .allMatch(item -> item == null || item.isEmpty());
        if (!isNaked || room < SuitPiece.values().length) return Optional.empty();
        for (SuitPiece piece : SuitPiece.values()) {
            player.getInventory().addItem(Gear.lend(suits.create(piece, SuitMaterial.LEATHER), RUN));
        }
        return Optional.of(new SuitTask(player));
    }

    @Override
    public String textKey() {
        return "tutorial.task.suit";
    }

    @Override
    public boolean isDone() {
        return Arrays.stream(this.player.getInventory().getArmorContents()).allMatch(SuitItems::isSuit);
    }

    static boolean isLent(ItemStack item) {
        return Gear.run(item).filter(RUN::equals).isPresent();
    }

    /** Whatever he has of it. On his thread. */
    static void takeBack(Player player) {
        GearSweep.sweep(player, RUN::equals);
        GearSweep.sweep(player.getOpenInventory().getTopInventory(), RUN::equals);
    }
}
