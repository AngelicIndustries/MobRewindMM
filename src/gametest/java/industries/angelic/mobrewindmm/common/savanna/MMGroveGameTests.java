package industries.angelic.mobrewindmm.common.savanna;

import java.util.Collections;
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

    private static void loadSite(World w, int x, int z) {
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) w.getChunkProvider()
            .loadChunk((x >> 4) + i, (z >> 4) + j);
    }

    @GameTest(description = "The throne ignores unused corners and protects occupied columns in every rotation")
    public static void footprint(TestContext t) {
        World w = t.world();
        int x = -296, z = -296, y = 120;
        loadSite(w, x, z);
        for (int turn = 0; turn < 4; turn++) {
            GrovePiece throne = new GrovePiece("umvuthi_throne", x, y, z, turn, 0, 0, 0);
            for (int i = 0; i < 19; i++) for (int j = 0; j < 25; j++)
                w.setBlock(x + GrovePiece.dx(i, j, turn), y, z + GrovePiece.dz(i, j, turn), Blocks.grass, 0, 2);
            w.setBlock(x, y + 10, z, Blocks.stone, 0, 2);
            t.check(throne.clear(w), "unused corner rejected direction " + turn);
            int bx = x + GrovePiece.dx(9, 2, turn), bz = z + GrovePiece.dz(9, 2, turn);
            w.setBlock(bx, y + 1, bz, Blocks.chest, 0, 2);
            t.check(!throne.clear(w), "accepted chest in base");
            w.setBlock(bx, y + 1, bz, Blocks.water, 0, 2);
            t.check(!throne.clear(w), "accepted flooded base");
            w.setBlock(bx, y + 1, bz, Blocks.air, 0, 2);
        }
        t.sequence()
            .succeed();
    }

    private static void terrainDefaults(TestContext t) {
        boolean turns = MMConfig.groveTryAllRotations, adapt = MMConfig.groveTerrainAdaptation;
        int shift = MMConfig.groveMaxVerticalAdjustment;
        int cut = MMConfig.groveMaxCut, fill = MMConfig.groveMaxFill, radius = MMConfig.groveTerrainBlendRadius;
        t.onEnd(() -> {
            MMConfig.groveTryAllRotations = turns;
            MMConfig.groveTerrainAdaptation = adapt;
            MMConfig.groveMaxVerticalAdjustment = shift;
            MMConfig.groveMaxCut = cut;
            MMConfig.groveMaxFill = fill;
            MMConfig.groveTerrainBlendRadius = radius;
        });
        MMConfig.groveTerrainAdaptation = true;
        MMConfig.groveMaxCut = 2;
        MMConfig.groveMaxFill = 2;
        MMConfig.groveTerrainBlendRadius = 3;
    }

    @GameTest(description = "Grove earthwork is bounded, deferred, blended and protects artificial blocks")
    public static void earthwork(TestContext t) {
        terrainDefaults(t);
        World w = t.world();
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(4), z = MathHelper.floor_double(t.z(0));
        t.fill(-4, 1, -4, 4, 3, 4, Blocks.dirt);
        t.fill(-4, 4, -4, 4, 4, 4, Blocks.grass);
        t.setBlock(1, 5, 0, Blocks.chest);
        t.setBlock(0, 5, 1, Blocks.planks);
        t.setBlock(0, 5, -1, Blocks.water);
        GroveTerrain plan = new GroveTerrain();
        t.check(!plan.fit(w, x, z, y, y + 3, y + 6), "filled too deep");
        t.check(!plan.fit(w, x, z, y, y - 6, y - 3), "cut too deep");
        MMConfig.groveMaxFill = 0;
        MMConfig.groveMaxCut = 0;
        t.check(
            !plan.fit(w, x, z, y, y + 1, y + 6) && !plan.fit(w, x, z, y, y - 6, y - 1),
            "ignored disabled cut or fill");
        MMConfig.groveMaxFill = 2;
        MMConfig.groveMaxCut = 2;
        t.check(plan.fit(w, x, z, y, y + 2, y + 6), "rejected shallow fill");
        t.check(plan.fit(w, x + 4, z, y, y - 6, y - 2), "rejected shallow cut");
        plan.blend(w, Collections.emptyList(), x, z);
        t.check(Grove.ground(w, x, z) == y && Grove.ground(w, x + 4, z) == y, "premature edit");
        plan.apply(w);
        t.check(w.getBlock(x, y + 2, z) == Blocks.grass && w.getBlock(x, y + 1, z) == Blocks.dirt, "fill lost topsoil");
        t.check(Grove.ground(w, x + 4, z) == y - 2 && w.getBlock(x + 4, y - 2, z) == Blocks.grass, "cut lost topsoil");
        t.check(Grove.ground(w, x - 1, z) == y + 1, "missing transition");
        t.check(
            w.getBlock(x + 1, y + 1, z) == Blocks.chest && w.getBlock(x, y + 1, z + 1) == Blocks.planks
                && w.getBlock(x, y + 1, z - 1)
                    .getMaterial()
                    .isLiquid(),
            "blend overwrote a protected block");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Retry other directions, prefer less earthwork and leave failed sites untouched")
    public static void retry(TestContext t) {
        World w = t.world();
        terrainDefaults(t);
        int x = 392, z = 392, y = 150;
        loadSite(w, x, z);
        for (int a = -36; a <= 35; a++) for (int b = -36; b <= 35; b++) w.setBlock(x + a, y, z + b, Blocks.grass, 0, 2);
        long seed = 117L;
        int turn = new Random(seed).nextInt(4);
        int bx = x + GrovePiece.dx(0, 11, turn), bz = z + GrovePiece.dz(0, 11, turn);
        w.setBlock(bx, y, bz, Blocks.air, 0, 2);
        w.setBlock(bx, y - 8, bz, Blocks.grass, 0, 2);
        t.check(Grove.ground(w, bx, bz) == y - 8, "test depression at " + Grove.ground(w, bx, bz));
        MMConfig.groveTryAllRotations = false;
        MMConfig.groveTerrainAdaptation = false;
        t.check(Grove.plan(w, x, y, z, seed) == null, "steep site accepted");
        MMConfig.groveTerrainAdaptation = true;
        MMConfig.groveMaxVerticalAdjustment = 0;
        Grove.Layout fixed = Grove.plan(w, x, y, z, seed);
        t.check(fixed != null && fixed.terrain.cost() == 2, "expected two blocks of fill");
        MMConfig.groveMaxVerticalAdjustment = 2;
        Grove.Layout shifted = Grove.plan(w, x, y, z, seed);
        t.check(shifted != null && shifted.terrain.cost() == 0, "missed vertical fit");
        MMConfig.groveMaxVerticalAdjustment = 0;
        MMConfig.groveTryAllRotations = true;
        Grove.Layout best = Grove.plan(w, x, y, z, seed);
        t.check(best != null && best.terrain.cost() == 0, "missed cheaper rotation");
        t.check(Grove.ground(w, bx, bz) == y - 8, "discarded trial edited terrain");
        for (int i = 0; i < 4; i++)
            w.setBlock(x + GrovePiece.dx(0, 12, i), y + 1, z + GrovePiece.dz(0, 12, i), Blocks.chest, 0, 2);
        t.check(Grove.plan(w, x, y, z, seed) == null && Grove.ground(w, bx, bz) == y - 8, "invalid plan made changes");
        t.sequence()
            .succeed();
    }
}
