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
package de.datenente.cyberente.space.town.residents;

import static de.datenente.cyberente.space.town.TownLayout.Kind.BANK;
import static de.datenente.cyberente.space.town.TownLayout.Kind.CROSSING;
import static de.datenente.cyberente.space.town.TownLayout.Kind.DOOR;
import static de.datenente.cyberente.space.town.TownLayout.Kind.HALL;
import static de.datenente.cyberente.space.town.TownLayout.Kind.HARBOUR;
import static de.datenente.cyberente.space.town.TownLayout.Kind.JETTY;
import static de.datenente.cyberente.space.town.TownLayout.Kind.STALL;
import static de.datenente.cyberente.space.town.TownLayout.Kind.SWIM;
import static de.datenente.cyberente.space.town.TownLayout.Kind.TOUR;
import static de.datenente.cyberente.space.town.TownLayout.Kind.WORKSHOP;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.residents.DuckLook.Outfit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Everybody who lives in Quakenburg. Names and sentences are in the texts, {@code town.resident.<id>.name} and {@code .lines}.
 * Those with a post stay there, so players find them; the others spend the day where they like it and the night at their house.
 */
public enum Townsfolk {
    MATHILDE(ResidentRole.MISSIONS, DuckLook.dressed(Plumage.CREAM, Outfit.MAYOR), HALL),
    ZAHNRAD(ResidentRole.WORKSHOP, DuckLook.whole("zahnrad"), WORKSHOP),
    FRIDOLIN(ResidentRole.GUIDE, DuckLook.whole("fridolin"), TOUR),
    FIETE(ResidentRole.HARBOUR, DuckLook.dressed(Plumage.BROWN, Outfit.HARBOUR), HARBOUR),
    KATHI(ResidentRole.SHOP, DuckLook.dressed(Plumage.RUST, Outfit.MARKET), STALL),
    BENNO(ResidentRole.SHOP, DuckLook.dressed(Plumage.BROWN, Outfit.MARKET), STALL),
    ODA(ResidentRole.SHOP, DuckLook.dressed(Plumage.LILAC, Outfit.MARKET), STALL),
    JULE(ResidentRole.SHOP, DuckLook.dressed(Plumage.CREAM, Outfit.MARKET), STALL),
    KASIMIR(ResidentRole.BANK, DuckLook.dressed(Plumage.LILAC, Outfit.BANKER), BANK),
    PELLE(DuckLook.dressed(Plumage.BROWN, Outfit.KNIT_CAP), SWIM, SWIM, SWIM, JETTY),
    LINDE(DuckLook.dressed(Plumage.OLIVE, Outfit.STRAW_HAT), DOOR, CROSSING, CROSSING, SWIM),
    PAULINE(DuckLook.dressed(Plumage.RUST, Outfit.KERCHIEF, 0x5CB8A0), CROSSING),
    THEO(DuckLook.dressed(Plumage.SLATE, Outfit.KNIT_CAP, 0x9A9AA5), JETTY, JETTY, HARBOUR, SWIM),
    NELE(DuckLook.dressed(Plumage.CREAM, Outfit.KERCHIEF, 0x4F86D9), SWIM, CROSSING, JETTY),
    IDA(DuckLook.dressed(Plumage.SLATE, Outfit.STRAW_HAT), HARBOUR, JETTY, CROSSING),
    BRUNO(DuckLook.dressed(Plumage.OLIVE, Outfit.KNIT_CAP, 0x4E9A57), CROSSING, HARBOUR, DOOR),
    SMILLA(DuckLook.dressed(Plumage.LILAC, Outfit.KERCHIEF, 0xE56FA5), SWIM, SWIM, CROSSING),
    ANTON(DuckLook.dressed(Plumage.SLATE, Outfit.KERCHIEF), CROSSING, SWIM, DOOR),
    HEDDA(new Chicks(4, Down.LEMON), DuckLook.dressed(Plumage.BROWN, Outfit.SHAWL), SWIM, CROSSING, CROSSING, JETTY),
    WIEBKE(
            new Chicks(3, Down.COCOA),
            DuckLook.dressed(Plumage.OLIVE, Outfit.SHAWL, 0xD9A441),
            CROSSING,
            CROSSING,
            SWIM,
            HARBOUR),
    GRETA(new Chicks(4, Down.APRICOT), DuckLook.dressed(Plumage.SLATE, Outfit.SHAWL, 0x8A6BB8), SWIM, CROSSING, DOOR);

    /** @param count how many walk behind their mother */
    record Chicks(int count, Down down) {}

    private final ResidentRole role;
    private final DuckLook look;
    private final List<Kind> places;
    private final Optional<Chicks> chicks;

    /** With a post. */
    Townsfolk(ResidentRole role, DuckLook look, Kind post) {
        this(role, look, List.of(post), Optional.empty());
    }

    /** @param likes where they go by day; what is there twice, they like twice as much */
    Townsfolk(DuckLook look, Kind... likes) {
        this(ResidentRole.CITIZEN, look, List.of(likes), Optional.empty());
    }

    /** A mother. */
    Townsfolk(Chicks chicks, DuckLook look, Kind... likes) {
        this(ResidentRole.CITIZEN, look, List.of(likes), Optional.of(chicks));
    }

    Townsfolk(ResidentRole role, DuckLook look, List<Kind> places, Optional<Chicks> chicks) {
        this.role = role;
        this.look = look;
        this.places = places;
        this.chicks = chicks;
    }

    public ResidentRole role() {
        return this.role;
    }

    public DuckLook look() {
        return this.look;
    }

    Optional<Chicks> chicks() {
        return this.chicks;
    }

    boolean hasPost() {
        return this.role != ResidentRole.CITIZEN;
    }

    /** Where they are when they are not on their way: their post, or in front of a house. */
    Kind base() {
        return hasPost() ? this.places.getFirst() : DOOR;
    }

    List<Kind> likes() {
        return this.places;
    }

    /** Everybody knows it, but nobody talks about it. */
    boolean swims() {
        return this != BRUNO;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String nameKey() {
        return "town.resident." + id() + ".name";
    }

    /** Short sentences, one of them for each click. */
    public String linesKey() {
        return "town.resident." + id() + ".lines";
    }
}
