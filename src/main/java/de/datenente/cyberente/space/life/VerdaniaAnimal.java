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

import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The rare animals of Verdania: the body of an animal of the game with parts that glow, see {@link AnimalLook}. With the resource
 * pack the parts are models of their own, without it blocks and plants of the game that fit as well.
 */
public enum VerdaniaAnimal implements PlanetAnimal {
    /** Mushrooms and stripes that shine on its back. */
    GLOW_PANDA(
            "life.animal.glow-panda",
            Panda.class,
            panda -> {
                // The others roll around or lie on their back, where the mushrooms are
                panda.setMainGene(Panda.Gene.NORMAL);
                panda.setHiddenGene(Panda.Gene.NORMAL);
            },
            Particle.GLOW,
            new Look(1.25f, 0, List.of(Part.onBody(Material.SHROOMLIGHT, "glow_panda", cube(0.6f), 1.15f, 0)))),
    /** Antlers and a back of crystal. It cannot be ridden: whoever wants to sit there sits on the crystals. */
    CRYSTAL_DEER(
            "life.animal.crystal-deer",
            Llama.class,
            deer -> {
                deer.setColor(Llama.Color.CREAMY);
                deer.setStrength(1);
            },
            Particle.END_ROD,
            new Look(
                    1.37f,
                    -0.3f,
                    List.of(
                            Part.onHead(
                                    Material.AMETHYST_CLUSTER,
                                    "crystal_antlers",
                                    cube(0.9f),
                                    2.5f,
                                    0.5625f,
                                    1.0625f,
                                    0.375f),
                            Part.onBody(Material.LARGE_AMETHYST_BUD, "crystal_back", cube(0.7f), 1.625f, -0.0625f)))),
    /** A crest like embers. */
    GLOW_PARROT(
            "life.animal.glow-parrot",
            Parrot.class,
            parrot -> parrot.setVariant(Parrot.Variant.RED),
            Particle.SMALL_FLAME,
            new Look(0.4625f, 0, List.of(Part.onBody(Material.TORCHFLOWER, "glow_parrot", cube(0.45f), 0.8f, 0.15f)))),
    /** Always in a cloud. */
    FOG_CAT(
            "life.animal.fog-cat",
            Cat.class,
            cat -> cat.setCatType(Cat.Type.BRITISH_SHORTHAIR),
            Particle.WHITE_SMOKE,
            new Look(
                    0.5125f,
                    0,
                    List.of(Part.onBody(
                            Material.LIGHT_BLUE_STAINED_GLASS,
                            "fog_cat",
                            new Vector3f(0.36f, 0.36f, 0.85f),
                            0.35f,
                            -0.05f))));

    /**
     * What it wears, in blocks at the size of the grown-up animal.
     *
     * @param seatHeight where passengers ride (vanilla), above the ground
     * @param seatForward and in front of the middle
     */
    record Look(float seatHeight, float seatForward, List<Part> parts) {}

    /**
     * One thing that rides along.
     *
     * @param material what is seen without the pack
     * @param name of the model in the pack
     * @param size what a full block is stretched to
     * @param height of its middle above the ground, while the animal looks straight ahead
     * @param forward of its middle, in front of the middle of the animal
     * @param neck it turns around with the head; null if it stays with the body
     */
    record Part(
            Material material,
            String name,
            Vector3f size,
            float height,
            float forward,
            @Nullable Neck neck) {

        static Part onBody(Material material, String name, Vector3f size, float height, float forward) {
            return new Part(material, name, size, height, forward, null);
        }

        static Part onHead(
                Material material,
                String name,
                Vector3f size,
                float height,
                float forward,
                float neckHeight,
                float neckForward) {
            return new Part(material, name, size, height, forward, new Neck(neckHeight, neckForward));
        }
    }

    /** Where the head turns, like the middle of a {@link Part}. */
    record Neck(float height, float forward) {}

    private final String nameKey;
    private final Body<?> body;
    private final Particle glow;
    private final Look look;

    <T extends Animals> VerdaniaAnimal(String nameKey, Class<T> type, Consumer<T> dress, Particle glow, Look look) {
        this.nameKey = nameKey;
        this.body = new Body<>(type, dress);
        this.glow = glow;
        this.look = look;
    }

    private static Vector3f cube(float size) {
        return new Vector3f(size);
    }

    @Override
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<VerdaniaAnimal> of(Entity entity) {
        return PlanetAnimal.idOf(entity, Planet.VERDANIA)
                .flatMap(id -> Arrays.stream(values())
                        .filter(animal -> animal.id().equals(id))
                        .findFirst());
    }

    @Override
    public String nameKey() {
        return this.nameKey;
    }

    @Override
    public Planet home() {
        return Planet.VERDANIA;
    }

    @Override
    public Body<?> body() {
        return this.body;
    }

    /** Around it now and then, also without the pack and on Bedrock. */
    Particle glow() {
        return this.glow;
    }

    Look look() {
        return this.look;
    }

    /** For Bedrock: an item of the pack with all parts, worn by a stand. */
    String itemModel() {
        return "cyberente:" + id();
    }

    /** Its voice in the pack, besides that of the game. */
    String voice() {
        return "cyberente:animal." + id();
    }
}
