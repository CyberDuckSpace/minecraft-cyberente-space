package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A part of the town that is different in towns from before. It is only changed as a whole, and only if all of it is still as it was
 * built.
 *
 * @param name for the log
 */
public record Refit(String name, List<Change> changes) {

    /**
     * One block, relative to the middle and the ground.
     *
     * @param before as block data
     * @param now as block data
     */
    public record Change(BlockPos pos, String before, String now) {}

    public Refit {
        changes = List.copyOf(changes);
    }

    /** All that is different between two drawings of the same part. */
    static Refit between(String name, Map<BlockPos, String> before, Map<BlockPos, String> now) {
        Set<BlockPos> all = new HashSet<>(before.keySet());
        all.addAll(now.keySet());
        List<Change> changes = all.stream()
                .map(pos -> new Change(
                        pos,
                        before.getOrDefault(pos, StationCanvas.AIR),
                        now.getOrDefault(pos, StationCanvas.AIR)))
                .filter(change -> !change.before().equals(change.now()))
                .toList();
        return new Refit(name, changes);
    }
}
