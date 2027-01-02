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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.StartMark;
import de.datenente.cyberente.space.labels.WallText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.worlds.TickingPlace;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * The texts on the walls of all lobbies. Each is only there while its chunk is loaded and its part of the lobby is finished. None of
 * them is saved; what is missing is put there again, and the signs from before go.
 */
final class LobbyTexts implements Listener {

    /** What the text of the terrace says as long as there are no rounds. */
    static final String SOON = "space-station.wall.rounds-soon";

    private static final long CHECK_TICKS = 2 * 20L;

    /** So short words do not get much larger than long ones. */
    static final double MAX_SCALE = 2;

    static final int LINE_WIDTH = 1000;

    /** One text of every lobby. */
    record Spot(NamespacedKey part, LobbyText text) {}

    private static final List<Spot> SPOTS = spots();

    private record Place(UUID world, LobbyText text) {}

    private record Shown(TextDisplay display, Component words) {}

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier hasRounds;
    private final StartMark mark;

    /** Each only changed on its region. */
    private final Map<Place, Shown> texts = new ConcurrentHashMap<>();

    /** @param hasRounds whether rounds can be played at the moment; asked again and again */
    LobbyTexts(TaskScheduler scheduler, Messages messages, BooleanSupplier hasRounds) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.hasRounds = hasRounds;
        this.mark = new StartMark(SpaceKeys.of("station_text"), scheduler);
    }

    static List<Spot> spots() {
        List<Spot> spots = new ArrayList<>();
        for (LobbyExpansion.Part part : LobbyExpansion.Part.values())
            add(spots, part.key(), part.blueprint().texts());
        add(spots, GamesCorner.TERRACE, List.of(GamesCornerBlueprint.TITLE));
        add(spots, LobbyBay.ROOM, BayBlueprint.TEXTS);
        return List.copyOf(spots);
    }

    private static void add(List<Spot> spots, NamespacedKey part, Collection<LobbyText> texts) {
        texts.forEach(text -> spots.add(new Spot(part, text)));
    }

    /** Once. */
    void start() {
        this.scheduler.runGlobalTimer(timer -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** On the global region. */
    private void check() {
        for (World lobby : Bukkit.getWorlds()) {
            if (!LobbyGenerator.isLobby(lobby)) continue;
            for (Spot spot : SPOTS) {
                Location place = spot.text().in(lobby);
                if (!place.isChunkLoaded() || !LobbyExtension.isFinished(lobby, spot.part())) continue;
                this.scheduler.runAt(place, () -> show(spot.text(), place));
            }
        }
    }

    private void show(LobbyText text, Location place) {
        if (!TickingPlace.isOpen(place)) return;
        Place key = new Place(place.getWorld().getUID(), text);
        Component words = words(text);
        Shown before = this.texts.get(key);
        if (before != null && before.display().isValid()) {
            if (before.words().equals(words)) return;
            write(before.display(), text, words);
            this.texts.put(key, new Shown(before.display(), words));
            return;
        }
        text.signs().forEach(sign -> remove(sign, place.getWorld()));
        TextDisplay display = place.getWorld().spawn(place, TextDisplay.class, made -> {
            this.mark.put(made);
            WallText.lay(made);
            made.setLineWidth(LINE_WIDTH);
            write(made, text, words);
        });
        this.texts.put(key, new Shown(display, words));
    }

    private Component words(LobbyText text) {
        boolean isSoon = text.equals(RoundsBlueprint.TITLE) && !this.hasRounds.getAsBoolean();
        return Component.join(JoinConfiguration.newlines(), this.messages.lines(isSoon ? SOON : text.key()));
    }

    /** As large as its wall allows, whatever somebody has written into the messages. */
    private static void write(TextDisplay display, LobbyText text, Component words) {
        WallText.Size size = WallText.Size.of(words, LINE_WIDTH);
        float scale = size.scaleFor(text.width(), text.height(), MAX_SCALE);
        WallText.scale(display, scale, (float) (-size.height() * scale / 2));
        display.text(words);
    }

    /** Only one of ours: nobody can change those, and players do not wax theirs as a rule. In the chunk of its text. */
    private static void remove(LobbyText.OldSign old, World lobby) {
        BlockPos pos = LobbyExtension.inWorld(old.pos());
        Block block = lobby.getBlockAt(pos.x(), pos.y(), pos.z());
        boolean isOurs = block.getType() == Material.BIRCH_WALL_SIGN
                && block.getBlockData() instanceof WallSign data
                && data.getFacing() == old.facing()
                && block.getState(false) instanceof Sign sign
                && sign.isWaxed();
        if (isOurs) block.setType(Material.AIR, false);
    }

    /** They are never saved, but a crash or a copy of a world may bring one back. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        this.mark.sweep(event.getEntity());
    }
}
