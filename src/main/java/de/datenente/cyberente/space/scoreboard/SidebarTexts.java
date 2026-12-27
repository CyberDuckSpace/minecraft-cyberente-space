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
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;

/** The title and the lines of the sidebar. */
final class SidebarTexts {

    /** What the {@code config.json} of the core says until the admin gives the server a name. */
    private static final String NO_NAME = "server";

    private final Messages messages;
    private final Component server;
    private final Component versions;

    /** With the logo, for Java players. */
    private final Component title;

    private final Component bedrockTitle;

    /** @param versions of Space and of the core */
    SidebarTexts(Messages messages, String server, String spaceVersion, String coreVersion) {
        this.messages = messages;
        this.server = messages.text(
                "scoreboard.server",
                NO_NAME.equals(server) ? messages.text("scoreboard.unnamed") : Component.text(server));
        this.versions = messages.text("scoreboard.versions", spaceVersion, coreVersion);
        this.bedrockTitle = messages.text("scoreboard.title");
        this.title = messages.text("scoreboard.title-logo", this.bedrockTitle);
    }

    /** Java clients show the logo only if their resource pack has it. */
    Component title(boolean bedrock) {
        return bedrock ? this.bedrockTitle : this.title;
    }

    List<Component> lines(SidebarContent content) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        lines.add(this.server);
        lines.add(this.versions);
        lines.add(this.messages.text("scoreboard.world", content.world()));
        if (content.money() != null) lines.add(this.messages.text("scoreboard.money", content.money()));
        for (MissionBoard.Active mission : content.missions()) {
            lines.add(this.messages.text("scoreboard.mission", mission.name(), mission.delivered(), mission.goal()));
            MissionBoard.Target target = mission.target();
            if (target != null) lines.add(this.messages.text("scoreboard.target", target.x(), target.z()));
            MissionBoard.Target delivery = mission.delivery();
            if (delivery != null) lines.add(this.messages.text("scoreboard.delivery", delivery.x(), delivery.z()));
            else if (mission.forLeader()) lines.add(this.messages.text("scoreboard.delivery-leader"));
        }
        return lines;
    }
}
