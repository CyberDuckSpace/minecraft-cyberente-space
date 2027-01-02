package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

/** Joins fences and panes with what is next to them: blocks are placed without physics, so nothing does that later. */
public final class Joints {

    private record Side(String name, BlockPos step) {}

    private static final List<Side> SIDES = List.of(
            new Side("east", new BlockPos(1, 0, 0)),
            new Side("north", new BlockPos(0, 0, -1)),
            new Side("south", new BlockPos(0, 0, 1)),
            new Side("west", new BlockPos(-1, 0, 0)));

    /** Parts of the names of what is no full block, so nothing joins it. */
    private static final Set<String> THIN = Set.of(
            "air",
            "water",
            "stairs",
            "slab",
            "carpet",
            "lantern",
            "door",
            "button",
            "banner",
            "leaves",
            "flower",
            "tulip",
            "poppy",
            "dandelion",
            "daisy",
            "cornflower",
            "bluet",
            "allium",
            "fern",
            "grass",
            "sugar_cane",
            "lily_pad",
            "chain",
            "rod",
            "torch",
            "campfire",
            "candle",
            "potted",
            "anvil",
            "cauldron",
            "lever",
            "cake",
            "ladder",
            "bell",
            "sign");

    private Joints() {}

    public static Map<BlockPos, String> join(Map<BlockPos, String> blocks) {
        Map<BlockPos, String> joined = new HashMap<>(blocks);
        blocks.forEach((pos, block) -> {
            if (isJoining(block)) joined.put(pos, block + sides(blocks, pos, block));
        });
        return Map.copyOf(joined);
    }

    private static boolean isFence(String block) {
        return block.endsWith("_fence");
    }

    private static boolean isJoining(String block) {
        return isFence(block) || block.endsWith("_pane") || block.equals("iron_bars");
    }

    private static String sides(Map<BlockPos, String> blocks, BlockPos pos, String block) {
        StringJoiner sides = new StringJoiner(",", "[", "]");
        for (Side side : SIDES) {
            String next = blocks.getOrDefault(pos.plus(side.step()), StationCanvas.AIR);
            sides.add(side.name() + "=" + joins(block, next));
        }
        return sides.toString();
    }

    private static boolean joins(String block, String next) {
        if (isJoining(next)) return isFence(block) == isFence(next);
        String name = next.split("\\[")[0];
        // Grass is a plant, the block of it is not
        return name.equals("grass_block") || THIN.stream().noneMatch(name::contains);
    }
}
