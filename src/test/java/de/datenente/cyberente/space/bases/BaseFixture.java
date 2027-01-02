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
package de.datenente.cyberente.space.bases;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;

/** Two moons and Mars with their bases, one of them not found yet, and the town of the ducks. */
abstract class BaseFixture {

    final World moon = world(MoonGenerator.class);
    final World secondMoon = world(MoonGenerator.class);
    final World mars = world(MarsGenerator.class);
    final BaseDirectory directory = mock();
    final WayCompass compass = mock();
    final Player player = mock();
    final CommandSender console = mock();
    final Menus menus = mock();
    final List<String> told = new ArrayList<>();
    boolean isMarsOn = true;

    /** The ids of bases that nobody is told of although somebody has found them. */
    final Set<String> secret = new HashSet<>();

    final OfficialBase station = base("moon_station", this.moon, OfficialBase.Kind.MAIN, true);
    final OfficialBase secondStation = base("moon_station", this.secondMoon, OfficialBase.Kind.MAIN, true);
    final OfficialBase found = base("base_aurora", this.moon, OfficialBase.Kind.SIDE, true);
    final OfficialBase hidden = base("base_selene", this.moon, OfficialBase.Kind.SIDE, false);
    final OfficialBase onMars = base("mars_station", this.mars, OfficialBase.Kind.MAIN, true);
    /** In a world without a generator of its own, which the plugin takes for the earth. */
    OfficialBase town;

    /** No planet: {@link Planet} does not know its generator. */
    OfficialBase spaceStation;

    final KnownBases bases = new KnownBases(
            this.directory,
            planet -> planet != Planet.MARS || this.isMarsOn,
            () -> Stream.of(this.town, this.spaceStation)
                    .filter(Objects::nonNull)
                    .toList(),
            (sender, base) -> base.isFound() && !this.secret.contains(base.id()));
    final BaseGuide guide = new BaseGuide(
            TestMessages.bundled(),
            this.menus,
            this.bases,
            this.compass,
            new BaseGuide.Travel(new ShipHint(TestMessages.bundled(), () -> true), () -> true));

    static World world(Class<? extends ChunkGenerator> generator) {
        World world = mock();
        ChunkGenerator terrain = mock(generator);
        when(world.getGenerator()).thenReturn(terrain);
        return world;
    }

    static OfficialBase base(String id, World world, OfficialBase.Kind kind, boolean isFound) {
        return new OfficialBase(id, Component.text(id), kind, new Location(world, 700, 80, -300), isFound);
    }

    @BeforeEach
    void bases() {
        when(this.directory.all())
                .thenReturn(List.of(this.station, this.found, this.hidden, this.secondStation, this.onMars));
        when(this.player.getWorld()).thenReturn(this.moon);
        listen(this.player);
        listen(this.console);
    }

    private void listen(CommandSender sender) {
        doAnswer(call -> this.told.add(plain(call.getArgument(0)))).when(sender).sendMessage(any(Component.class));
    }

    static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    String everything() {
        return String.join("\n", this.told);
    }

    /** The menu the player sees now. */
    Menu shown() {
        ArgumentCaptor<Menu> shown = ArgumentCaptor.forClass(Menu.class);
        verify(this.menus, atLeastOnce()).show(eq(this.player), shown.capture());
        return shown.getValue();
    }
}
