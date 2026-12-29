package industries.angelic.mobrewindmm.common.savanna;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewindmm.config.MMConfig;

public final class MMGroveGameTests {

    private MMGroveGameTests() {}

    @GameTest(description = "Default grove candidates stay put, including in negative chunks")
    public static void spacing(TestContext t) {
        int spacing = MMConfig.groveSpacing, separation = MMConfig.groveSeparation;
        t.onEnd(() -> {
            MMConfig.groveSpacing = spacing;
            MMConfig.groveSeparation = separation;
        });
        MMConfig.groveSpacing = 25;
        MMConfig.groveSeparation = 8;
        // Locations from the original 25/8 placement algorithm.
        long seed = 8844219L;
        t.check(
            Grove.candidate(seed, 10, 13) && Grove.candidate(seed, -20, -17)
                && Grove.candidate(seed, -67, 59)
                && Grove.candidate(seed, 57, -87),
            "default layout changed");
        MMConfig.groveSpacing = 13;
        MMConfig.groveSeparation = 5;
        t.check(Grove.candidate(seed, -9, -11) && !Grove.candidate(seed, -20, -17), "ignored custom spacing");
        MMConfig.groveSeparation = 4;
        t.check(Grove.candidate(seed, -13, -11) && !Grove.candidate(seed, -9, -11), "ignored custom separation");
        MMConfig.groveSpacing = 5;
        MMConfig.groveSeparation = 8;
        for (int x = -5; x < 5; x++) for (int z = -5; z < 5; z++)
            t.check(Grove.candidate(seed, x, z) == (x % 5 == 0 && z % 5 == 0), "invalid separation cap");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Grove pieces clear wildflowers after approval and reject buildings")
    public static void wildflowers(TestContext t) {
        World w = t.world();
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        GrovePiece pit = new GrovePiece("firepit", x, y - 1, z, 0, -3, -2, -3);
        t.setBlock(-1, 0, 0, Blocks.yellow_flower);
        t.setBlock(1, 0, 0, Blocks.red_flower);
        Blocks.double_plant.func_149889_c(w, x, y, z, 2, 2);
        t.setBlock(0, 0, 1, Blocks.chest);
        t.check(!pit.clear(w), "accepted chest");
        t.setBlock(0, 0, 1, Blocks.planks);
        t.check(!pit.clear(w), "accepted planks");
        t.setBlock(0, 0, 1, Blocks.air);
        t.check(pit.clear(w), "wildflowers vetoed firepit");
        t.check(
            w.getBlock(x, y, z) == Blocks.double_plant && w.getBlock(x, y + 1, z) == Blocks.double_plant,
            "planning disturbed plants");
        pit.place(w, new Random(1));
        t.check(
            w.getBlock(x, y, z) != Blocks.double_plant && w.getBlock(x, y + 1, z) != Blocks.double_plant,
            "left a double plant half");
        t.sequence()
            .succeed();
    }
}
