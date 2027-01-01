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

import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;

/**
 * The Space Station was called lobby up to 2.10. Commands with the old name still work: it is replaced before the server reads
 * them. Suggested is only the new one.
 */
public final class OldNames implements Listener {

    private static final Pattern WARP = Pattern.compile("(?i)(/?(?:[a-z0-9_-]+:)?warp\\s+)lobby\\s*");

    private static final Pattern OTHERS = Pattern.compile("(?i)(/?(?:[a-z0-9_-]+:)?"
            + "(?:space\\s+features\\s+(?:enable|disable)|vehicle\\s+fly|(?:worlds|w)\\s+generate\\s+\\S+\\s+\\S+)\\s+)"
            + "lobby(_?home)?\\s*");

    private final BooleanSupplier hasStation;

    /** @param hasStation whether there is a station to go to: without one somebody may have a warp of this name */
    public OldNames(BooleanSupplier hasStation) {
        this.hasStation = hasStation;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        event.setMessage(today(event.getMessage()));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onConsole(ServerCommandEvent event) {
        event.setCommand(today(event.getCommand()));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onRemote(RemoteServerCommandEvent event) {
        event.setCommand(today(event.getCommand()));
    }

    /** The line with the name of today. */
    String today(String line) {
        Matcher warp = WARP.matcher(line);
        if (warp.matches()) return this.hasStation.getAsBoolean() ? warp.group(1) + "space_station" : line;
        Matcher other = OTHERS.matcher(line);
        if (!other.matches()) return line;
        return other.group(1) + "space_station" + (other.group(2) == null ? "" : "_home");
    }
}
