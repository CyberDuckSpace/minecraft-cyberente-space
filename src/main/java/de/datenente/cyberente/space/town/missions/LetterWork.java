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
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.town.TownLayout;
import java.util.Arrays;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** The letters on their way: the right letter box sparkles for whoever brings one, and a click on it puts it in. */
final class LetterWork implements FieldWork, Listener {

    /** From here the letter box sparkles (blocks). */
    private static final double SPARKLING = 32;

    private final Messages messages;
    private final Missions missions;
    private final TownSpots spots;

    LetterWork(Messages messages, Missions missions, TownSpots spots) {
        this.messages = messages;
        this.missions = missions;
        this.spots = spots;
    }

    // region On the way
    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof LetterTask task) || !task.isOpen()) return;
        Location box = task.place(assignment, player.getWorld()).orElse(null);
        if (box == null || !box.getWorld().equals(player.getWorld())) return;
        if (letter(player, assignment).isEmpty()) {
            player.sendActionBar(this.messages.text("town.mission.letters.none"));
            return;
        }
        double distance = player.getLocation().distance(box);
        player.sendActionBar(this.messages.text("town.mission.letters.next", Math.round(distance)));
        if (distance < SPARKLING) {
            player.spawnParticle(Particle.HAPPY_VILLAGER, box.clone().add(0, 0.6, 0), 8, 0.5, 0.5, 0.5, 0);
        }
    }

    private static Optional<ItemStack> letter(Player player, Assignment assignment) {
        return Arrays.stream(player.getInventory().getContents())
                .filter(item -> LetterTask.isLetter(item, assignment))
                .findFirst();
    }
    // endregion

    // region At the letter boxes
    /** Nobody can use the block itself, also without a letter. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK || !isLetterBox(block)) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        this.missions
                .tracked(player.getUniqueId())
                .filter(assignment -> assignment.mission().task() instanceof LetterTask)
                .ifPresent(assignment -> click(player, assignment, block));
    }

    private boolean isLetterBox(Block block) {
        return this.spots
                .town(block.getWorld())
                .filter(town -> town.world().equals(block.getWorld().getUID()))
                .filter(town -> town.isInside(block.getLocation()))
                .stream()
                .flatMap(town -> town.layout().spots(TownLayout.Kind.LETTER_BOX).stream()
                        .map(spot -> spot.feet().plus(town.middle())))
                .anyMatch(pos -> pos.x() == block.getX() && pos.y() == block.getY() && pos.z() == block.getZ());
    }

    private void click(Player player, Assignment assignment, Block block) {
        boolean isRight = assignment
                .place(block.getWorld())
                .filter(box -> box.getBlock().equals(block))
                .isPresent();
        ItemStack letter = letter(player, assignment).orElse(null);
        if (letter == null) {
            player.sendActionBar(this.messages.text("town.mission.letters.none"));
            return;
        }
        if (!isRight) {
            player.sendActionBar(this.messages.text("town.mission.letters.wrong"));
            return;
        }
        letter.subtract();
        this.missions.countStep(player, assignment);
        SoundGroup.MISSIONS.play(
                player,
                block.getLocation().toCenterLocation(),
                Sound.ITEM_BOOK_PAGE_TURN,
                SoundCategory.PLAYERS,
                1f,
                1.2f);
    }
    // endregion
}
