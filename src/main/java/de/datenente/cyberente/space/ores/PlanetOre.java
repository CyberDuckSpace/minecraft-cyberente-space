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
package de.datenente.cyberente.space.ores;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.planets.PlanetGenerator;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;

/**
 * The raw materials that only one planet has. The game has no free blocks, so each is a giant mushroom block without bark on
 * any side: the resource pack gives only this state the look of an ore. Block updates only take bark away, so the state is
 * stable. The brown block without bark is the suit bench; glow resin has bark on top and never touches another one.
 */
public enum PlanetOre {
    MOON_CRYSTAL(Material.MUSHROOM_STEM, Feature.MOON, MoonRules::isMoon, "crystal.item.name", "ore.moon.found"),
    MARS_ORE(Material.RED_MUSHROOM_BLOCK, Feature.MARS, LandingPads::isMars, "ore.mars.name", "ore.mars.found"),
    GLOW_RESIN(
            Material.BROWN_MUSHROOM_BLOCK,
            Set.of(BlockFace.UP),
            Feature.VERDANIA,
            world -> PlanetGenerator.isOf(world, Feature.VERDANIA.name()),
            "ore.verdania.name",
            "ore.verdania.found");

    /** Decides about tools and speed. */
    private static final Material LIKE = Material.DEEPSLATE_IRON_ORE;

    private final Material material;
    private final Set<BlockFace> bark;
    private final Feature planet;
    private final Predicate<World> home;
    private final String nameKey;
    private final String loreKey;

    PlanetOre(Material material, Feature planet, Predicate<World> home, String nameKey, String loreKey) {
        this(material, Set.of(), planet, home, nameKey, loreKey);
    }

    /** @param bark the sides that have some */
    PlanetOre(
            Material material,
            Set<BlockFace> bark,
            Feature planet,
            Predicate<World> home,
            String nameKey,
            String loreKey) {
        this.material = material;
        this.bark = bark;
        this.planet = planet;
        this.home = home;
        this.nameKey = nameKey;
        this.loreKey = loreKey;
    }

    /** The name of the item, its mark and its model. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Material material() {
        return this.material;
    }

    Set<BlockFace> bark() {
        return this.bark;
    }

    /** Who switches the planet off can get no more of it. */
    public Feature planet() {
        return this.planet;
    }

    String nameKey() {
        return this.nameKey;
    }

    String loreKey() {
        return this.loreKey;
    }

    public BlockData block() {
        MultipleFacing block = (MultipleFacing) this.material.createBlockData();
        for (BlockFace face : block.getAllowedFaces()) block.setFace(face, this.bark.contains(face));
        return block;
    }

    /** The ore at this place, if its planet is this world. */
    public static Optional<PlanetOre> at(Block block) {
        return Arrays.stream(values())
                .filter(ore -> block.getType() == ore.material
                        && ore.isOre(block.getBlockData())
                        && ore.home.test(block.getWorld()))
                .findFirst();
    }

    /** As what a block is mined: the ores of the planets like iron ore in deepslate, all others as they are. */
    public static BlockData mined(Block block) {
        return at(block).isPresent() ? LIKE.createBlockData() : block.getBlockData();
    }

    boolean isOre(BlockData data) {
        return data.getMaterial() == this.material
                && data instanceof MultipleFacing faces
                && faces.getFaces().equals(this.bark);
    }
}
