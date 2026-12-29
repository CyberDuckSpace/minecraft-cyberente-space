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
package de.datenente.cyberente.space.life;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.DyeColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Armadillo;
import org.bukkit.entity.Sheep;

/** The peaceful animals of Mars. They look the same for everybody, with and without the resource pack. */
public enum MarsAnimal {
    /** Wool in the colours of rust. */
    RUST_SHEEP(
            "life.animal.rust-sheep",
            Sheep.class,
            sheep -> sheep.setColor(Rust.COLORS.get(ThreadLocalRandom.current().nextInt(Rust.COLORS.size())))),
    /** A big one that rolls up. */
    SHELLBACK("life.animal.shellback", Armadillo.class, shell -> MonsterKind.attribute(shell, Attribute.SCALE, 1.5));

    /** Not in the enum itself: its constants are made first. */
    private static final class Rust {
        static final List<DyeColor> COLORS = List.of(DyeColor.ORANGE, DyeColor.BROWN, DyeColor.RED);
    }

    private final String nameKey;
    private final Body<?> body;

    /** @param dress runs before the animal is in the world */
    private record Body<T extends Animals>(Class<T> type, Consumer<T> dress) {

        void dress(Animals animal) {
            this.dress.accept(this.type.cast(animal));
        }
    }

    <T extends Animals> MarsAnimal(String nameKey, Class<T> type, Consumer<T> dress) {
        this.nameKey = nameKey;
        this.body = new Body<>(type, dress);
    }

    /** In the file, on the animal and in {@code /summon}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<MarsAnimal> of(String id) {
        for (MarsAnimal animal : values()) {
            if (animal.id().equals(id)) return Optional.of(animal);
        }
        return Optional.empty();
    }

    String nameKey() {
        return this.nameKey;
    }

    Class<? extends Animals> type() {
        return this.body.type();
    }

    void dress(Animals animal) {
        this.body.dress(animal);
    }
}
