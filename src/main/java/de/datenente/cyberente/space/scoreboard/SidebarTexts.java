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
package de.datenente.cyberente.space.scoreboard;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.Way;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

/** The title and the lines of the sidebar. */
final class SidebarTexts {

    /** What the {@code config.json} of the core says until the admin gives the server a name. */
    private static final String NO_NAME = "server";

    private final Messages messages;
    private final Component server;

    /** Without the word in front. */
    private final Component serverName;

    private final Component versions;

    /** With the logo, for Java players. */
    private final Component title;

    private final Component bedrockTitle;

    /** @param versions of Space and of the core */
    SidebarTexts(Messages messages, String server, String spaceVersion, String coreVersion) {
        this.messages = messages;
        Component name = NO_NAME.equals(server) ? messages.text("scoreboard.unnamed") : Component.text(server);
        this.server = messages.text("scoreboard.server", name);
        this.serverName = messages.text("scoreboard.simple.server", name);
        this.versions = messages.text("scoreboard.versions", spaceVersion, coreVersion);
        this.bedrockTitle = messages.text("scoreboard.title");
        this.title = messages.text("scoreboard.title-logo", this.bedrockTitle);
    }

    /** Java clients show the logo only if their resource pack has it. */
    Component title(boolean bedrock) {
        return bedrock ? this.bedrockTitle : this.title;
    }

    List<Component> lines(SidebarContent content) {
        if (!content.has(SidebarPart.NAMES)) return simple(content);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        if (content.has(SidebarPart.SERVER)) lines.addAll(List.of(this.server, this.versions));
        if (content.has(SidebarPart.WORLD)) lines.add(this.messages.text("scoreboard.world", content.world()));
        if (content.money() != null) lines.add(this.messages.text("scoreboard.money", content.money()));
        // The first coordinates to compare the own ones with
        int compared = -1;
        for (MissionBoard.Active mission : content.missions()) {
            lines.add(this.messages.text("scoreboard.mission", mission.name(), mission.delivered(), mission.goal()));
            if (mission.timeLeft() != null) lines.add(this.messages.text("scoreboard.time-left", mission.timeLeft()));
            if (compared < 0 && SidebarContent.isHere(mission.target(), content.world())) compared = lines.size();
            if (mission.target() != null) lines.add(target(mission.target(), content));
            if (compared < 0 && SidebarContent.isHere(mission.delivery(), content.world())) compared = lines.size();
            if (mission.delivery() != null)
                delivery(mission.delivery(), content).ifPresent(lines::add);
        }
        SidebarContent.Position own = content.position();
        if (own != null && compared >= 0 && content.has(SidebarPart.WORLD)) {
            lines.add(compared, this.messages.text("scoreboard.position", own.x(), own.z()));
        }
        return lines;
    }

    /** Only the values, one line each, and for a mission how far it is instead of coordinates. */
    private List<Component> simple(SidebarContent content) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        if (content.has(SidebarPart.SERVER)) lines.add(this.serverName);
        if (content.has(SidebarPart.WORLD)) lines.add(this.messages.text("scoreboard.simple.world", content.world()));
        if (content.money() != null) lines.add(this.messages.text("scoreboard.simple.money", content.money()));
        for (MissionBoard.Active mission : content.missions()) {
            lines.add(this.messages.text(
                    "scoreboard.simple.mission", mission.name(), mission.delivered(), mission.goal()));
            if (mission.timeLeft() != null) {
                lines.add(this.messages.text("scoreboard.simple.time-left", mission.timeLeft()));
            }
            Way next = mission.target() != null ? mission.target() : mission.delivery();
            if (next != null) simple(next, content).ifPresent(lines::add);
        }
        return lines;
    }

    /** Empty if the player is there. */
    private Optional<Component> simple(Way way, SidebarContent content) {
        return switch (way) {
            case Way.At at
            when SidebarContent.isHere(at, content.world()) -> {
                SidebarContent.Position own = Objects.requireNonNull(content.position());
                long blocks = Math.round(Math.hypot(at.x() - own.x(), at.z() - own.z()));
                yield Optional.of(this.messages.text("scoreboard.simple.blocks", blocks));
            }
            case Way.At at -> Optional.of(this.messages.text("scoreboard.simple.way", away(at)));
            case Way.By by -> Optional.of(this.messages.text("scoreboard.simple.way", names(by)));
            case Way.OnSite onSite -> Optional.empty();
        };
    }

    private Component target(Way way, SidebarContent content) {
        return switch (way) {
            case Way.At at
            when SidebarContent.isHere(at, content.world()) -> compared("scoreboard.target-way", at, content);
            case Way.At at -> this.messages.text("scoreboard.target-away", away(at));
            case Way.By by -> this.messages.text("scoreboard.target-leader", names(by));
            case Way.OnSite onSite -> this.messages.text("scoreboard.target-here");
        };
    }

    /** Empty if there is nowhere else to go after the target. */
    private Optional<Component> delivery(Way way, SidebarContent content) {
        return switch (way) {
            case Way.At at
            when SidebarContent.isHere(at, content.world()) ->
                Optional.of(compared("scoreboard.delivery-way", at, content));
            case Way.At at -> Optional.of(this.messages.text("scoreboard.delivery-away", away(at)));
            case Way.By by -> Optional.of(this.messages.text("scoreboard.delivery-by", names(by)));
            case Way.OnSite onSite -> Optional.empty();
        };
    }

    /** The coordinates, and behind each how far it is still, plus or minus as the numbers of the player have to change. */
    private Component compared(String key, Way.At at, SidebarContent content) {
        SidebarContent.Position own = Objects.requireNonNull(content.position());
        return this.messages.text(key, at.x(), signed(at.x() - own.x()), at.z(), signed(at.z() - own.z()));
    }

    static String signed(int blocks) {
        return blocks > 0 ? "+" + blocks : Integer.toString(blocks);
    }

    /** The coordinates would only be confusing in another world. */
    private Component away(Way.At at) {
        return at.planet() == null
                ? Component.text(at.world())
                : this.messages.text(at.planet().nameKey());
    }

    private Component names(Way.By by) {
        List<Component> names = by.leaders().stream()
                .sorted()
                .map(leader -> leader.name(this.messages))
                .toList();
        return Component.join(JoinConfiguration.separator(Component.text("/")), names);
    }
}
