package industries.angelic.mobrewindmm.common;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public final class SpawnTerrain {

    private SpawnTerrain() {}

    public static boolean surface(World world, int x, int y, int z) {
        return y >= 1 && y < world.getHeight() && !covered(world, x, y, z, 1);
    }

    // Ignore trees. Stop at a full section of open air so a sky island cannot turn the ground below into a cave.
    public static boolean covered(World world, int x, int y, int z, int depth) {
        int top = world.getHeightValue(x, z);
        if (top - y < depth) return false;
        if (depth <= 0) return true;
        Chunk chunk = world.getChunkFromBlockCoords(x, z);
        int ground = y;
        for (int by = y + 1; by < top && by < ground + 16; by++) {
            Block block = chunk.getBlock(x & 15, by, z & 15);
            if (!block.getMaterial()
                .blocksMovement() || block.isLeaves(world, x, by, z) || block.isWood(world, x, by, z)) continue;
            ground = by + 1;
            if (ground - y >= depth) return true;
        }
        return false;
    }
}
