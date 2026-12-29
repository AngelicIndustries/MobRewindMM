package industries.angelic.mobrewindmm.common.savanna;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import industries.angelic.mobrewindmm.config.MMConfig;

/** Proposed surface changes for one layout. No world writes until the entire layout fits. */
final class GroveTerrain {

    private final List<Edit> edits = new ArrayList<>();
    private int cost;

    void include(GroveTerrain other) {
        edits.addAll(other.edits);
        cost += other.cost;
    }

    int cost() {
        return cost;
    }

    boolean fit(World w, int x, int z, int floor, int min, int max) {
        if (floor < 2) return false;
        int target = Math.max(min, Math.min(floor, max));
        if (floor == target) return true;
        if (!MMConfig.groveTerrainAdaptation || floor - target > MMConfig.groveMaxCut
            || target - floor > MMConfig.groveMaxFill) return false;
        Edit edit = edit(w, x, z, floor, target);
        if (edit == null) return false;
        add(edit);
        return true;
    }

    private void add(Edit edit) {
        edits.add(edit);
        cost += Math.abs(edit.to - edit.from);
    }

    private static boolean natural(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return (b == Blocks.grass || b == Blocks.dirt || b == Blocks.stone) && w.getBlockMetadata(x, y, z) == 0;
    }

    private static Edit edit(World w, int x, int z, int floor, int target) {
        if (target < 2 || target >= w.getHeight() - 1) return null;
        for (int y = Math.min(floor, target); y <= floor; y++) if (!natural(w, x, y, z)) return null;
        for (int y = floor + 1; y <= Math.max(floor + 1, target); y++) {
            Block b = w.getBlock(x, y, z);
            if (b != Blocks.air && b != Blocks.tallgrass && !GrovePiece.wildflower(b)) return null;
        }
        return new Edit(x, z, floor, target, w.getBlock(x, floor, z));
    }

    // Only nudge neighbours that would otherwise be left on the steep side of a new step.
    void blend(World w, List<GrovePiece> pieces, int cx, int cz) {
        int radius = MMConfig.groveTerrainBlendRadius;
        if (radius == 0 || edits.isEmpty()) return;
        Map<Long, Edit> edge = new HashMap<>();
        for (Edit e : edits) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                int x = e.x + dx, z = e.z + dz;
                int distance = Math.max(Math.abs(dx), Math.abs(dz));
                if (distance == 0 || x < cx - 36 || x > cx + 35 || z < cz - 36 || z > cz + 35 || covered(pieces, x, z))
                    continue;
                int delta = e.to - e.from;
                int limit = Integer.signum(delta)
                    * (int) Math.round((double) Math.abs(delta) * (radius + 1 - distance) / (radius + 1));
                if (limit == 0) continue;
                int floor = Grove.ground(w, x, z);
                // Leave cliffs and ravines alone even when their edges are within the blend radius.
                if (floor < 2 || Math.abs(floor - e.from) > distance + 1) continue;
                int step = limit > 0 ? Math.min(limit, e.to - distance - floor)
                    : Math.max(limit, e.to + distance - floor);
                if (step * limit <= 0) continue;
                long key = Grove.key(x, z);
                Edit prior = edge.get(key);
                if (prior != null && Math.abs(prior.to - floor) >= Math.abs(step)) continue;
                Edit proposed = edit(w, x, z, floor, floor + step);
                if (proposed != null) edge.put(key, proposed);
            }
        }
        for (Edit edit : edge.values()) add(edit);
    }

    private static boolean covered(List<GrovePiece> pieces, int x, int z) {
        for (GrovePiece piece : pieces) if (piece.contains(x, z)) return true;
        return false;
    }

    void apply(World w) {
        for (Edit e : edits) {
            GrovePiece.clearPlant(w, e.x, e.from + 1, e.z);
            for (int y = e.from; y > e.to; y--) w.setBlock(e.x, y, e.z, Blocks.air, 0, 2);
            Block fill = e.surface == Blocks.grass ? Blocks.dirt : e.surface;
            for (int y = e.from; y < e.to; y++) w.setBlock(e.x, y, e.z, fill, 0, 2);
            w.setBlock(e.x, e.to, e.z, e.surface, 0, 2);
        }
    }

    private static final class Edit {

        final int x, z, from, to;
        final Block surface;

        Edit(int x, int z, int from, int to, Block surface) {
            this.x = x;
            this.z = z;
            this.from = from;
            this.to = to;
            this.surface = surface;
        }
    }
}
