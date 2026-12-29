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
package de.datenente.cyberente.space.moon.station;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.block.BlockFace;

/**
 * How a blueprint stands in the world. Blueprints are drawn with their way out to the east; this turns and mirrors them,
 * also the directions in their block data. Blocks with a side for each direction, like panes, cannot be turned.
 *
 * @param ahead where the east of the blueprint is
 * @param aside where its south is
 */
public record Turn(BlockFace ahead, BlockFace aside) {

    private static final Pattern FACING = Pattern.compile("facing=(north|east|south|west)");
    private static final Pattern AXIS = Pattern.compile("axis=([xz])");

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST, BlockFace.NORTH);

    public Turn {
        if (!SIDES.contains(ahead) || !SIDES.contains(aside) || isAlongX(ahead) == isAlongX(aside)) {
            throw new IllegalArgumentException("Not two sides at a right angle: " + ahead + ", " + aside);
        }
    }

    /** All eight; worlds save the place in this list. */
    public static final List<Turn> ALL = all();

    private static List<Turn> all() {
        List<Turn> all = new ArrayList<>();
        for (BlockFace ahead : SIDES) {
            SIDES.stream()
                    .filter(aside -> isAlongX(aside) != isAlongX(ahead))
                    .forEach(aside -> all.add(new Turn(ahead, aside)));
        }
        return List.copyOf(all);
    }

    /** Away from the middle of a station: what lies in the south or east of a way does so on every side. */
    public static Turn outwards(BlockFace direction) {
        return new Turn(direction, isAlongX(direction) ? BlockFace.SOUTH : BlockFace.EAST);
    }

    private static boolean isAlongX(BlockFace face) {
        return face.getModX() != 0;
    }

    /** First this one inside of a blueprint, then {@code outer} for all of it. */
    Turn then(Turn outer) {
        return new Turn(outer.side(this.ahead), outer.side(this.aside));
    }

    public BlockPos place(BlockPos pos) {
        return new BlockPos(
                this.ahead.getModX() * pos.x() + this.aside.getModX() * pos.z(),
                pos.y(),
                this.ahead.getModZ() * pos.x() + this.aside.getModZ() * pos.z());
    }

    /** Where a side of the blueprint looks. */
    public BlockFace side(BlockFace face) {
        return switch (face) {
            case EAST -> this.ahead;
            case WEST -> this.ahead.getOppositeFace();
            case SOUTH -> this.aside;
            case NORTH -> this.aside.getOppositeFace();
            default -> face;
        };
    }

    /** @param block as block data, e.g. {@code furnace[facing=west]} */
    public String block(String block) {
        String facing = replace(
                block,
                FACING,
                side -> side(BlockFace.valueOf(side.toUpperCase(Locale.ROOT)))
                        .name()
                        .toLowerCase(Locale.ROOT));
        return isAlongX(this.ahead) ? facing : replace(facing, AXIS, axis -> axis.equals("x") ? "z" : "x");
    }

    private static String replace(String block, Pattern property, UnaryOperator<String> turned) {
        Matcher matcher = property.matcher(block);
        return matcher.replaceAll(found -> found.group().replaceFirst("=.*", "=") + turned.apply(found.group(1)));
    }

    /** All blocks, moved so that the middle of the blueprint is at {@code middle}. */
    public Map<BlockPos, String> blocks(Map<BlockPos, String> blueprint, BlockPos middle) {
        return blueprint.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        block -> place(block.getKey()).plus(middle), block -> block(block.getValue())));
    }
}
