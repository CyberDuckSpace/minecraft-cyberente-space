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
package de.datenente.cyberente.space.bases.discovery;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.bases.OfficialBase;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Which bases each player has found. The main stations and the Space Station are known to all, the others from the first visit
 * on. Players who have been here before that was switched on also know everything that was open to all until then, see
 * {@link OpenBases}. In creative mode and with {@code cyberente.bases.admin} nothing is hidden.
 *
 * <p>While it is switched off a base is there for everybody as soon as one player has found it. From any thread.
 */
public final class Discoveries implements BaseSight, Listener {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final FoundBases database;
    private final OpenBases open = new OpenBases(System::currentTimeMillis);

    /**
     * Of the players who are here. Nobody is in it while the database is asked.
     *
     * @param isUnknown the database did not answer: then nothing is hidden, so that nobody loses anything
     */
    private record Found(Set<String> bases, boolean isUnknown) {}

    private final Map<UUID, Found> found = new ConcurrentHashMap<>();

    /** Whether a warp leads to the base with this id. */
    private volatile Predicate<String> hasWarp = base -> false;

    public Discoveries(TaskScheduler scheduler, Messages messages, BooleanSupplier enabled, FoundBases database) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
        this.database = database;
    }

    /** @param test whether players can warp to the base with this id now */
    public void warpsBy(Predicate<String> test) {
        this.hasWarp = test;
    }

    public boolean isOn() {
        return this.enabled.getAsBoolean();
    }

    // region Reading
    @Override
    public boolean isKnown(CommandSender sender, OfficialBase base) {
        if (!isOn()) return base.isFound();
        if (isForAll(base) || !(sender instanceof Player player)) return true;
        return player.getGameMode() == GameMode.CREATIVE
                || player.hasPermission(BasesCommand.ADMIN_PERMISSION)
                || hasFound(player, base);
    }

    /** The same without what creative mode and permissions show, for missions. */
    public boolean hasFound(Player player, OfficialBase base) {
        if (isForAll(base) || this.open.isOpen(base, player.getFirstPlayed())) return true;
        Found found = this.found.get(player.getUniqueId());
        return found != null && (found.isUnknown() || found.bases().contains(base.id()));
    }

    private static boolean isForAll(OfficialBase base) {
        return switch (base.kind()) {
            case MAIN, SPACE_STATION -> true;
            case SIDE, OWN, TOWN -> false;
        };
    }
    // endregion

    // region Finding
    /** From now on the player knows it. Nothing happens while it is switched off or known. */
    public void find(UUID uuid, OfficialBase base) {
        Player player = Bukkit.getPlayer(uuid);
        if (!isOn() || isForAll(base)) return;
        if (player != null) {
            if (hasFound(player, base)) return;
            Found before = this.found.get(uuid);
            // Still asking the database: the next visit counts
            if (before == null) return;
            this.found.computeIfPresent(uuid, (id, now) -> with(now, base.id()));
            this.scheduler.runOn(player, () -> tell(player, base), null);
        }
        this.database.add(uuid, base.id());
    }

    private static Found with(Found found, String base) {
        Set<String> bases = new HashSet<>(found.bases());
        bases.add(base);
        return new Found(Set.copyOf(bases), found.isUnknown());
    }

    private void tell(Player player, OfficialBase base) {
        this.messages.send(player, "base.discovered", base.name());
        boolean isInWarps = this.hasWarp.test(base.id());
        this.messages.send(player, isInWarps ? "base.discovered-warp" : "base.discovered-list", base.id());
    }

    /**
     * Notes what everybody can use as long as it is switched off. On the global region, again and again.
     *
     * @param usable the ids of the bases in this world
     */
    public void look(World world, Set<String> usable) {
        this.open.look(world, isOn(), usable);
    }
    // endregion

    // region Players
    /** Switched on: who is here already counts as well. */
    public void switched(boolean isOn) {
        if (isOn) Bukkit.getOnlinePlayers().forEach(this::load);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        if (isOn()) load(event.getPlayer());
    }

    private void load(Player player) {
        UUID uuid = player.getUniqueId();
        this.database.of(uuid).whenComplete((bases, error) -> {
            this.found.put(uuid, error == null ? new Found(bases, false) : new Found(Set.of(), true));
            // Gone in the meantime
            if (Bukkit.getPlayer(uuid) == null) this.found.remove(uuid);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.found.remove(event.getPlayer().getUniqueId());
    }
    // endregion

    /** For its worlds. */
    public Listener worlds() {
        return this.open;
    }

    public void close() {
        this.database.close();
    }
}
