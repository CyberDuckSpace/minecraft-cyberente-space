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
package de.datenente.cyberente.space.npc;

import de.datenente.cyberente.scheduler.TaskHandle;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The marker over one figure: a display for Java and a stand for Bedrock, each only there while somebody in the world sees it. They
 * do not ride on the figure, as it is hidden from some players. Runs on the timer of the figure.
 */
final class MarkerPost implements Consumer<TaskHandle> {

    /** The pack may be loaded long after the join. */
    static final long PERIOD_TICKS = 10;

    private final NpcMarkers markers;
    private final Entity figure;
    private final NpcMarker marker;
    private final double height;
    private final BooleanSupplier isShown;

    private @Nullable Location place;
    private @Nullable Entity display;
    private @Nullable Entity stand;

    MarkerPost(NpcMarkers markers, Entity figure, NpcMarker marker, double height, BooleanSupplier isShown) {
        this.markers = markers;
        this.figure = figure;
        this.marker = marker;
        this.height = height;
        this.isShown = isShown;
    }

    @Override
    public void accept(TaskHandle task) {
        // Its chunk is at the edge of the loaded ones: nobody is there, and new entities would not be valid either
        if (!this.figure.isValid()) return;
        Location now = this.figure.getLocation();
        // Perhaps into another region, so the old ones go on theirs
        if (this.place != null && !isSame(this.place, now)) clear();
        this.place = now;
        boolean isOn = this.isShown.getAsBoolean();
        this.display = keep(
                this.display,
                player -> isOn && this.markers.seesDisplay(player, this.marker),
                mark -> MarkerEntities.display(now, this.marker, this.height, display -> {
                    if (this.figure instanceof Display other) display.setViewRange(other.getViewRange());
                    mark.accept(display);
                }));
        this.stand = keep(
                this.stand,
                player -> isOn && this.markers.seesStand(player, this.marker),
                mark -> MarkerEntities.stand(now, this.marker, this.height, mark));
    }

    private static boolean isSame(Location one, Location other) {
        return one.getWorld().equals(other.getWorld()) && one.distanceSquared(other) == 0;
    }

    /** One of the two, for those who see it. */
    private @Nullable Entity keep(
            @Nullable Entity present, Predicate<Player> sees, Function<Consumer<Entity>, Entity> maker) {
        List<Player> players = this.figure.getWorld().getPlayers();
        List<Player> viewers = players.stream().filter(sees).toList();
        if (viewers.isEmpty()) {
            if (present != null) this.markers.remove(present);
            return null;
        }
        // Somebody may have removed it with a command
        Entity part = present != null && present.isValid() ? present : maker.apply(this.markers::mark);
        for (Player player : players) {
            boolean isViewer = viewers.contains(player);
            if (player.canSee(part) == isViewer) continue;
            if (isViewer) player.showEntity(this.markers.plugin(), part);
            else player.hideEntity(this.markers.plugin(), part);
        }
        return part;
    }

    /** From any thread, also once the figure is gone. */
    void clear() {
        if (this.display != null) this.markers.remove(this.display);
        if (this.stand != null) this.markers.remove(this.stand);
        this.display = null;
        this.stand = null;
    }
}
