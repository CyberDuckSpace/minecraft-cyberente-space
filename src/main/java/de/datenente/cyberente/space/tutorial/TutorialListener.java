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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.missions.gear.OwnInventory;
import de.datenente.cyberente.space.tour.TourQuestions;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

/** Starts the tutorial for new players, puts everything right when somebody leaves it, and brings clicks to the guide. */
final class TutorialListener implements Listener {

    /** Who has played before is only told once. */
    private static final NamespacedKey TOLD = SpaceKeys.of("tutorial_told");

    /** Other plugins may move a player on the join as well. */
    private static final long JOIN_DELAY_TICKS = 5;

    /** The game of a new player needs a moment until he sees something. */
    private static final long START_DELAY_TICKS = 100;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Tutorials tutorials;
    private final TourQuestions<TutorialStop> questions;
    private final StarterPack pack;

    TutorialListener(
            TaskScheduler scheduler,
            Messages messages,
            BooleanSupplier enabled,
            Tutorials tutorials,
            TourQuestions<TutorialStop> questions,
            StarterPack pack) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
        this.tutorials = tutorials;
        this.questions = questions;
        this.pack = pack;
    }

    // region Join
    /** Also while it is off: somebody may have left in the middle of it. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean isNew = !player.hasPlayedBefore();
        this.scheduler.runOnLater(player, () -> arrive(player, isNew), null, JOIN_DELAY_TICKS);
    }

    private void arrive(Player player, boolean isNew) {
        LentItems.takeBack(player);
        boolean isInterrupted = BeforeTutorial.isAway(player);
        if (isInterrupted) this.tutorials.bringBack(player);
        this.pack.catchUp(player);
        if (!this.enabled.getAsBoolean() || !player.hasPermission(TutorialCommand.PERMISSION)) return;
        if (isNew) this.scheduler.runOnLater(player, () -> startAlone(player), null, START_DELAY_TICKS);
        else if (isInterrupted) tellNext(player);
        else tellOnce(player);
    }

    private void startAlone(Player player) {
        if (this.enabled.getAsBoolean() && !this.tutorials.memory().knowsTour(player)) {
            this.tutorials.start(player, null);
        }
    }

    private void tellNext(Player player) {
        this.tutorials
                .memory()
                .next(player)
                .ifPresent(
                        next -> this.messages.send(player, "tutorial.hint.go-on", this.messages.text(next.nameKey())));
    }

    private void tellOnce(Player player) {
        if (this.tutorials.memory().knowsTour(player)
                || player.getPersistentDataContainer().has(TOLD)) return;
        player.getPersistentDataContainer().set(TOLD, PersistentDataType.BOOLEAN, true);
        this.messages.send(player, "tutorial.hint.new");
    }
    // endregion

    // region Leaving in the middle
    /** His place stays saved on him: he comes back there with the next join. */
    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent event) {
        this.tutorials.interrupt(event.getPlayer());
    }

    /** Before the death skull of CyberEnte takes the drops. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        GearSweep.sweep(event.getDrops(), LentItems.RUN::equals);
        this.tutorials.interrupt(event.getEntity());
        this.tutorials.release(event.getEntity());
    }

    /** Somebody else has brought him there, or he went on his own: that counts. */
    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        Player player = event.getPlayer();
        if (this.tutorials.of(player).filter(TutorialRun::hasLeft).isEmpty()) return;
        this.tutorials.interrupt(player);
        this.tutorials.release(player);
        this.messages.send(player, "tutorial.stopped");
    }

    /** During a flight nobody jumps to other players, as spectators can. */
    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() == TeleportCause.SPECTATE && this.tutorials.isGuiding(event.getPlayer())) {
            event.setCancelled(true);
        }
    }
    // endregion

    // region Guide
    /**
     * First: the leader who stands there anyway would open his missions. A click with its position is the same event, so there must
     * not be a second handler for it that cancels it before.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (isTask(event.getPlayer(), event.getRightClicked(), event)) return;
        boolean isClick = takes(event.getPlayer(), event.getRightClicked(), event);
        if (isClick && event.getHand() == EquipmentSlot.HAND) this.questions.clicked(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        if (isTask(event.getPlayer(), event.getAttacked(), event)) return;
        if (takes(event.getPlayer(), event.getAttacked(), event)) this.questions.hit(event.getPlayer());
    }

    private boolean isTask(Player player, Entity clicked, Cancellable event) {
        if (task(player).filter(task -> task.click(clicked)).isEmpty()) return false;
        event.setCancelled(true);
        return true;
    }

    private Optional<TutorialTask> task(Player player) {
        return this.tutorials.of(player).flatMap(TutorialRun::task);
    }

    /** Also in the air, where the event is cancelled from the start. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL || event.getItem() == null || !LentItems.isLent(event.getItem()))
            return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) task(event.getPlayer()).ifPresent(TutorialTask::useLent);
    }

    private boolean takes(Player player, Entity clicked, Cancellable event) {
        if (this.tutorials.of(player).filter(run -> run.isGuide(clicked)).isEmpty()) return false;
        event.setCancelled(true);
        return true;
    }
    // endregion

    // region Lent things
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (LentItems.isLent(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (OwnInventory.isLeft(event, LentItems::isLent)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (OwnInventory.isLeft(event, LentItems::isLent)) event.setCancelled(true);
    }
    // endregion
}
