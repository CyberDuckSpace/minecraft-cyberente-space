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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;

/** What a {@link Leader} looks like. The only place that knows it: the posts only need an entity to click on. */
final class LeaderFigure {

    private final Messages messages;

    LeaderFigure(Messages messages) {
        this.messages = messages;
    }

    /** Lets the figure appear, not saved with the world. On the region of the place. */
    Entity spawn(Leader leader, Location place) {
        Component tag = this.messages.text("mission.leader.tag", leader.name(this.messages));
        return spawn(leader, place, tag, figure -> {});
    }

    /** @param before what else it needs before it is in the world */
    Entity spawn(Leader leader, Location place, Component name, Consumer<Entity> before) {
        return place.getWorld().spawn(place, Villager.class, figure -> {
            figure.setPersistent(false);
            figure.setAI(false);
            figure.setInvulnerable(true);
            figure.setSilent(true);
            figure.setCollidable(false);
            figure.setGravity(false);
            figure.setAdult();
            figure.setVillagerType(type(leader.home()));
            figure.setProfession(Villager.Profession.CARTOGRAPHER);
            figure.customName(name);
            figure.setCustomNameVisible(true);
            before.accept(figure);
        });
    }

    private static Villager.Type type(Leader.Home home) {
        return switch (home) {
            case MOON_STATION -> Villager.Type.SNOW;
            case MARS_STATION -> Villager.Type.DESERT;
            case EARTH_STATION, QUAKENBURG -> Villager.Type.PLAINS;
            case VERDANIA_STATION -> Villager.Type.JUNGLE;
            case LOBBY -> Villager.Type.TAIGA;
        };
    }
}
