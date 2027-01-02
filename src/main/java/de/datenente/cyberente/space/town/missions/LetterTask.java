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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.town.TownLayout;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Put letters into the letter boxes of a town, one after the other; see {@link LetterWork}. */
record LetterTask(Messages messages, TownSpots spots) implements TownTask {

    /** In {@code missions.json}. */
    static final String TYPE = "town_letters";

    private static final Material LETTER = Material.PAPER;

    @Override
    public MissionType defaultType() {
        return MissionType.TRANSPORT;
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("town.mission.letters.goal", amount);
    }

    /** The letter box this letter is for. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.spots
                .town(here)
                .flatMap(town -> TownSpots.next(
                                town,
                                TownLayout.Kind.LETTER_BOX,
                                assignment.stageSeed(),
                                assignment.progress().delivered())
                        .flatMap(town::at));
    }

    /** All that are left; who loses them gets new ones from the mayor. */
    @Override
    public List<ItemStack> supplies(Assignment assignment) {
        ItemStack letters = Gear.create(
                LETTER,
                assignment.stageId(),
                this.messages.text("town.mission.letters.letter"),
                this.messages.lines("town.mission.letters.lore"),
                null);
        letters.setAmount(Math.clamp(assignment.missing(), 1, letters.getMaxStackSize()));
        return List.of(letters);
    }

    static boolean isLetter(@Nullable ItemStack item, Assignment assignment) {
        return Gear.run(item).filter(assignment.stageId()::equals).isPresent();
    }

    @Override
    public boolean isOpen() {
        return this.spots.has(TownLayout.Kind.LETTER_BOX, 1);
    }
}
