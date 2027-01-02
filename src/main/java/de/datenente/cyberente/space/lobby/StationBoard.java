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
package de.datenente.cyberente.space.lobby;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.StartMark;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.worlds.TickingPlace;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * A board with text that every lobby has at the same place, and that players can click. It is only there while its chunk is loaded
 * and the part of the lobby around it is finished. None of it is saved; what is missing is put there again.
 */
public final class StationBoard implements Listener {

    /** Where there is room for one. */
    public enum Place {
        /** On the middle panel of the terrace for rounds. */
        ROUNDS(LobbyExpansion.Part.ROUNDS, RoundsBlueprint.BOARD, 90, 5),
        /** In the trade hall, beside the stall of the auction house. */
        OFFERS(LobbyExpansion.Part.TRADE, TradeHallBlueprint.BOARD, 180, 4);

        private final LobbyExpansion.Part part;
        private final BlockPos foot;
        private final float yaw;

        /** In blocks. */
        private final int width;

        Place(LobbyExpansion.Part part, BlockPos foot, float yaw, int width) {
            this.part = part;
            this.foot = foot;
            this.yaw = yaw;
            this.width = width;
        }

        /** The middle of its lower edge, looking to whoever reads it. */
        public Location in(World lobby) {
            Location place = LobbyGenerator.standing(lobby, this.foot);
            place.setYaw(this.yaw);
            return place;
        }
    }

    /** What is written on it. */
    public interface Content {

        /** On the region of the board. */
        Component text();

        /** From time to time while somebody could read it, before {@link #text}. On the global region. */
        default void refresh() {}
    }

    private static final long CHECK_TICKS = 5 * 20L;
    /** In checks. */
    private static final int REFRESH_EVERY = 6;

    private static final double HEIGHT = 2.8;

    /** A line of text is so many pixels for each block. */
    private static final int PIXELS = 40;

    /** In one lobby. */
    private record Shown(TextDisplay display, List<Interaction> clicks) {

        private boolean isComplete() {
            return this.display.isValid() && this.clicks.stream().allMatch(Entity::isValid);
        }

        private boolean has(Entity entity) {
            return entity.equals(this.display) || this.clicks.contains(entity);
        }

        private void remove() {
            this.display.remove();
            this.clicks.forEach(Entity::remove);
        }
    }

    private final TaskScheduler scheduler;
    private final Place place;
    private final BooleanSupplier isOn;
    private final Content content;
    private final Consumer<Player> onClick;
    private final StartMark mark;

    /** By world; each only changed on the region of its board. */
    private final Map<UUID, Shown> boards = new ConcurrentHashMap<>();

    /** Only on the global region. */
    private int checks;

    /**
     * @param isOn whether it is there at the moment; asked again and again
     * @param onClick on the thread of the player
     */
    public StationBoard(
            TaskScheduler scheduler, Place place, BooleanSupplier isOn, Content content, Consumer<Player> onClick) {
        this.scheduler = scheduler;
        this.place = place;
        this.isOn = isOn;
        this.content = content;
        this.onClick = onClick;
        this.mark = new StartMark(SpaceKeys.of("station_board"), scheduler);
    }

    /** Once. */
    public void start() {
        this.scheduler.runGlobalTimer(timer -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    // region Show
    /** On the global region. */
    private void check() {
        boolean isShown = this.isOn.getAsBoolean();
        List<Location> places = Bukkit.getWorlds().stream()
                .filter(LobbyGenerator::isLobby)
                .filter(lobby -> LobbyExtension.isFinished(lobby, this.place.part.key()))
                .map(this.place::in)
                .filter(Location::isChunkLoaded)
                .toList();
        if (isShown && !places.isEmpty() && this.checks++ % REFRESH_EVERY == 0) this.content.refresh();
        for (Location spot : places) {
            this.scheduler.runAt(spot, () -> {
                if (isShown) show(spot);
                else clear(spot.getWorld());
            });
        }
    }

    private void show(Location spot) {
        if (!TickingPlace.isOpen(spot)) return;
        Shown before = this.boards.get(spot.getWorld().getUID());
        if (before != null && before.isComplete()) {
            before.display.text(this.content.text());
            return;
        }
        clear(spot.getWorld());
        this.boards.put(spot.getWorld().getUID(), new Shown(text(spot), clicks(spot)));
    }

    private void clear(World lobby) {
        Shown before = this.boards.remove(lobby.getUID());
        if (before != null) before.remove();
    }

    private TextDisplay text(Location spot) {
        return spot.getWorld().spawn(spot, TextDisplay.class, made -> {
            this.mark.put(made);
            made.setBillboard(Display.Billboard.FIXED);
            made.setBrightness(new Display.Brightness(15, 15));
            made.setLineWidth(this.place.width * PIXELS);
            made.text(this.content.text());
        });
    }

    /** Several narrow ones side by side: each is as deep as it is wide, and a wide one would stand in the way. */
    private List<Interaction> clicks(Location spot) {
        return IntStream.range(0, this.place.width)
                .mapToObj(index -> {
                    double aside = index - (this.place.width - 1) / 2.0;
                    Location part = spot.clone()
                            .add(spot.getDirection().rotateAroundY(Math.PI / 2).multiply(aside));
                    return spot.getWorld().spawn(part, Interaction.class, made -> {
                        this.mark.put(made);
                        made.setInteractionWidth(1);
                        made.setInteractionHeight((float) HEIGHT);
                        made.setResponsive(true);
                    });
                })
                .toList();
    }

    /** They are never saved, but a crash or a copy of a world may bring one back. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        this.mark.sweep(event.getEntity());
    }
    // endregion

    // region Clicks
    /** Not only if nobody has cancelled it: {@link #onInteractAt} comes first and does. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEntityEvent event) {
        click(event, event.getHand() == EquipmentSlot.HAND, event.getPlayer(), event.getRightClicked());
    }

    /** The same click again, with the position. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        click(event, false, event.getPlayer(), event.getRightClicked());
    }

    /** Tapping on a phone is an attack. */
    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        click(event, true, event.getPlayer(), event.getAttacked());
    }

    private void click(Cancellable event, boolean counts, Player player, Entity clicked) {
        Shown board = this.boards.get(clicked.getWorld().getUID());
        if (board == null || !board.has(clicked)) return;
        event.setCancelled(true);
        if (counts) this.onClick.accept(player);
    }
    // endregion
}
