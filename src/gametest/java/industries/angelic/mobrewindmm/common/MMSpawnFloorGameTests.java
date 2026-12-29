package industries.angelic.mobrewindmm.common;

import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;

public final class MMSpawnFloorGameTests {

    private MMSpawnFloorGameTests() {}

    @GameTest(description = "Spawn floors support defaults, ore names, wildcard namespaces and metadata")
    public static void floors(TestContext t) {
        World w = t.world();
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        t.onEnd(() -> t.setBlock(0, 0, 0, Blocks.air));
        SpawnFloors ore = new SpawnFloors(new String[] { "ore:stone" });
        SpawnFloors wool = new SpawnFloors(new String[] { "minecraft:wool:1", "*:wool:15" });
        SpawnFloors extra = new SpawnFloors(new String[] { "@default", "minecraft:wool" });
        t.setBlock(0, 0, 0, Blocks.stone);
        t.check(ore.test(w, x, y, z) && extra.test(w, x, y, z), "missing ore or default stone");
        t.check(!wool.test(w, x, y, z) && !new SpawnFloors(new String[0]).test(w, x, y, z), "kept default stone");
        t.setBlock(0, 0, 0, Blocks.grass);
        t.check(SpawnFloors.NAGA.test(w, x, y, z) && !SpawnFloors.GROTTOL.test(w, x, y, z), "grass defaults");
        t.setBlock(0, 0, 0, Blocks.wool);
        t.check(!wool.test(w, x, y, z) && !ore.test(w, x, y, z), "unexpected wool match");
        for (int meta : new int[] { 1, 15 }) {
            w.setBlockMetadataWithNotify(x, y, z, meta, 2);
            t.check(wool.test(w, x, y, z) && extra.test(w, x, y, z), "missing wool metadata " + meta);
        }
        t.setBlock(0, 0, 0, Blocks.air);
        t.check(!new SpawnFloors(new String[] { "absent:rock" }).test(w, x, y, z), "unknown block allowed air");
        t.sequence()
            .succeed();
    }
}
