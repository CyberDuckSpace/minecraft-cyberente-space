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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.updater.EntryInfo;
import de.datenente.cyberente.updater.UpdaterModule;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;
import org.jspecify.annotations.Nullable;

/**
 * Whether the resource pack of this server has the looks of all stations. An older one shows them as plain mushrooms, so until
 * then every bench looks like the {@linkplain BenchLook#NORMAL normal one}. Asked once: a new pack changes the benches at the
 * next start, when Geyser has it as well.
 */
public final class BenchPack {

    /** The first pack that has those of the stations. */
    static final Version STATIONS = Version.of(6, 3, 0);

    /** The first one that has the bench of Quakenburg, and with it the inventions made there. */
    static final Version TOWN = Version.of(6, 4, 0);

    /** The first one that has the Lucky Block and the skin of Felix. */
    static final Version GAMES = Version.of(6, 7, 0);

    private static final String ENTRY = "resourcepack";

    /** One for each part of the pack, Java and Bedrock; a part that is not there has only a dash. */
    private static final Pattern PART = Pattern.compile("(?:^|\\s)(\\d+\\.[^\\s,]+|-)(?=,|$)");

    /** Null until it is known, empty if the players get no pack from here. */
    private volatile @Nullable String installed;

    /**
     * Asks Core which pack it gives to the players.
     *
     * @param known runs on the global region when that is known
     */
    public void ask(UpdaterModule updater, CommandSender console, Runnable known) {
        updater.info(console, ENTRY, info -> {
            boolean isSent = updater.getConfig().isEnabled();
            this.installed =
                    info.filter(pack -> isSent).map(EntryInfo::installed).orElse("");
            known.run();
        });
    }

    /** How the bench on a planet has to look; empty until the pack is known. From any thread. */
    public Optional<BenchLook> look(Planet planet) {
        return look(STATIONS, BenchLook.on(planet));
    }

    /** The same for the one in Quakenburg. */
    public Optional<BenchLook> townLook() {
        return look(TOWN, BenchLook.TOWN);
    }

    private Optional<BenchLook> look(Version since, BenchLook own) {
        return Optional.ofNullable(this.installed).map(pack -> isAtLeast(since, pack) ? own : BenchLook.NORMAL);
    }

    /** Whether players with the pack see the models of the inventions. From any thread. */
    public boolean hasInventions() {
        return isAtLeast(TOWN);
    }

    /** The same for the Lucky Block and those who lead to the games. */
    public boolean hasGames() {
        return isAtLeast(GAMES);
    }

    /** Whether the players get at least this version, on Java and Bedrock. From any thread. */
    public boolean isAtLeast(Version since) {
        String pack = this.installed;
        return pack != null && isAtLeast(since, pack);
    }

    /** @param installed like {@code "Java 6.3.0, Bedrock 6.3.0"} or only {@code "6.3.0"} */
    static boolean isAtLeast(Version since, String installed) {
        List<Optional<Version>> parts = PART.matcher(installed)
                .results()
                .map((MatchResult part) -> Version.parse(part.group(1)))
                .toList();
        return !parts.isEmpty()
                && parts.stream()
                        .allMatch(part -> part.filter(version -> version.compareTo(since) >= 0)
                                .isPresent());
    }
}
