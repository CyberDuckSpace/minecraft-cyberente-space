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
package de.datenente.cyberente.space.bases.own;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseAdmin;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** {@code /bases admin create|rename|area|warp|delete}: the own bases. What stands in them comes with the items of {@code /build}. */
public final class OwnBaseAdmin implements BaseAdmin {

    private static final String CREATE = "create";
    private static final String RENAME = "rename";
    private static final String AREA = "area";
    private static final String WARP = "warp";
    private static final String DELETE = "delete";
    private static final List<String> WORDS = List.of(CREATE, RENAME, AREA, WARP, DELETE);

    private static final String OFF = "off";
    private static final String CONFIRM = "confirm";

    private final Messages messages;
    private final OwnBases bases;
    private final OwnBaseChanges changes;
    private final AreaTool areas;

    public OwnBaseAdmin(Messages messages, OwnBases bases, OwnBaseChanges changes, AreaTool areas) {
        this.messages = messages;
        this.bases = bases;
        this.changes = changes;
        this.areas = areas;
    }

    // region Typing
    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> arguments(Nodes nodes) {
        return List.of(
                nodes.literal(CREATE).then(nodes.text("name", (sender, typed) -> List.of())),
                nodes.literal(RENAME).then(word(nodes).then(nodes.text("name", (sender, typed) -> List.of()))),
                nodes.literal(AREA).then(word(nodes)),
                nodes.literal(WARP).then(word(nodes).then(nodes.literal(OFF))),
                nodes.literal(DELETE).then(word(nodes).then(nodes.literal(CONFIRM))));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> word(Nodes nodes) {
        return nodes.word("base", sender -> names());
    }

    private List<String> names() {
        return this.bases.all().map(found -> found.base().word()).distinct().toList();
    }
    // endregion

    @Override
    public boolean run(CommandSender sender, List<String> words) {
        if (words.isEmpty() || !WORDS.contains(words.getFirst())) return false;
        String rest = String.join(" ", words.subList(1, words.size())).strip();
        if (rest.isEmpty()) {
            this.messages.send(sender, "base.own.usage");
        } else if (!(sender instanceof Player admin)) {
            this.messages.send(sender, "common.player-only");
        } else if (words.getFirst().equals(CREATE)) {
            create(admin, rest);
        } else {
            change(admin, words.getFirst(), words.get(1), words.subList(2, words.size()));
        }
        return true;
    }

    private void create(Player admin, String name) {
        Location place = admin.getLocation();
        Selection area = this.areas.of(admin, admin.getWorld()).orElse(null);
        if (area == null) this.messages.send(admin, "base.own.no-area");
        else if (!canArrive(place)) this.messages.send(admin, "base.own.no-floor");
        else this.changes.create(admin, name, area, place);
    }

    private void change(Player admin, String what, String typed, List<String> more) {
        OwnBases.Found found = find(admin, typed);
        if (found == null) {
            this.messages.send(admin, "base.unknown", typed);
            return;
        }
        switch (what) {
            case RENAME -> rename(admin, found, String.join(" ", more));
            case AREA -> area(admin, found);
            case WARP -> warp(admin, found, more.equals(List.of(OFF)));
            default -> delete(admin, found, more.equals(List.of(CONFIRM)));
        }
    }

    /** If several worlds have it, the one in this world. */
    private OwnBases.@Nullable Found find(Player admin, String typed) {
        List<OwnBases.Found> found = this.bases
                .all()
                .filter(each -> Stream.of(each.base().word(), each.base().id()).anyMatch(typed::equalsIgnoreCase))
                .toList();
        return found.stream()
                .filter(each -> each.world().equals(admin.getWorld()))
                .findFirst()
                .orElse(found.isEmpty() ? null : found.getFirst());
    }

    private void rename(Player admin, OwnBases.Found found, String name) {
        if (name.isBlank()) this.messages.send(admin, "base.own.usage");
        else this.changes.rename(admin, found, name.strip());
    }

    private void area(Player admin, OwnBases.Found found) {
        this.areas
                .of(admin, found.world())
                .ifPresentOrElse(
                        area -> this.changes.resize(admin, found, area, admin.getLocation()),
                        () -> this.messages.send(admin, "base.own.no-area"));
    }

    private void warp(Player admin, OwnBases.Found found, boolean isOff) {
        Location place = admin.getLocation();
        if (isOff) this.changes.closeWarp(admin, found);
        else if (!canArrive(place)) this.messages.send(admin, "base.own.no-floor");
        else this.changes.openWarp(admin, found, place);
    }

    private void delete(Player admin, OwnBases.Found found, boolean isSure) {
        if (isSure) this.changes.delete(admin, found);
        else {
            this.messages.send(
                    admin,
                    "base.own.delete-question",
                    found.base().name(),
                    found.base().word());
        }
    }

    /** Others would fall down there. */
    private static boolean canArrive(Location place) {
        return !place.getBlock().getRelative(BlockFace.DOWN).isPassable()
                || !place.getBlock().isPassable();
    }
}
