package industries.angelic.mobrewindmm.common.savanna;

import java.util.Arrays;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewindmm.common.FrostmawSites;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.config.FrostmawConfig;
import industries.angelic.mobrewindmm.config.MMConfig;

public final class MMStructureGameTests {

    private MMStructureGameTests() {}

    @GameTest(description = "A snowy surface at Y 200 gets one sleeping Frostmaw")
    public static void snowySite(TestContext t) {
        World w = t.world();
        int spacing = FrostmawConfig.spacing;
        t.onEnd(() -> FrostmawConfig.spacing = spacing);
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) w.getChunkProvider()
            .loadChunk(x, z);
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) Arrays.fill(
            w.getChunkFromChunkCoords(x, z)
                .getBiomeArray(),
            (byte) BiomeGenBase.icePlains.biomeID);
        FrostmawConfig.spacing = 9;
        FrostmawSites sites = new FrostmawSites();
        int top = w.getHeight() - 2;
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) w.setBlock(x, top, z, Blocks.snow, 0, 2);
        sites.generate(new Random(1), 0, 0, w, null, null);
        t.check(
            w.getEntitiesWithinAABB(EntityFrostmaw.class, AxisAlignedBB.getBoundingBox(0, top, 0, 32, top + 6, 32))
                .isEmpty(),
            "Frostmaw clipped the ceiling");
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) {
            w.setBlockToAir(x, top, z);
            w.setBlock(x, 199, z, Blocks.snow, 0, 2);
        }
        t.check(w.getPrecipitationHeight(16, 16) == 200, "missing snow floor");
        sites.generate(new Random(1), 0, 0, w, null, null);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(0, 200, 0, 32, 205, 32);
        t.check(
            w.getEntitiesWithinAABB(EntityFrostmaw.class, box)
                .size() == 1,
            "missing high Frostmaw");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "A raised savanna supports a grove with one chief and no repeat build")
    public static void grove(TestContext t) {
        World w = t.world();
        String[] extra = MMConfig.extraGroveBiomes;
        t.onEnd(() -> MMConfig.extraGroveBiomes = extra);
        MMConfig.extraGroveBiomes = new String[0];
        t.check(Grove.habitat(BiomeGenBase.savanna) && !Grove.habitat(BiomeGenBase.plains), "default biomes");
        MMConfig.extraGroveBiomes = new String[] { BiomeGenBase.plains.biomeName };
        t.check(Grove.habitat(BiomeGenBase.plains) && !Grove.habitat(BiomeGenBase.ocean), "extra biome leaked");
        int cx = 12, cz = 12, x = cx * 16 + 8, z = cz * 16 + 8;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.getChunkProvider()
            .loadChunk(cx + dx, cz + dz);
        for (int dx = -36; dx <= 35; dx++)
            for (int dz = -36; dz <= 35; dz++) w.setBlock(x + dx, 199, z + dz, Blocks.grass, 0, 2);
        t.check(Grove.ground(w, x, z) == 199, "missing grass floor");
        int top = w.getHeight() - 2;
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 4; dz++) w.setBlock(x + dx, top, z + dz, Blocks.grass, 0, 2);
        t.check(!new GrovePiece("firepit", x, top, z, 0, -3, -2, -3).clear(w), "firepit clipped the ceiling");
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 4; dz++) w.setBlockToAir(x + dx, top, z + dz);
        Grove.Sites sites = Grove.Sites.get(w);
        sites.pending.add(Grove.key(cx, cz));
        t.check(Grove.build(w, cx, cz), "high grove rejected");
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 36, 199, z - 36, x + 36, 230, z + 36);
        t.check(
            w.getEntitiesWithinAABB(Umvuthi.class, box)
                .size() == 1,
            "missing chief");
        t.check(!Grove.build(w, cx, cz), "duplicate grove");
        t.sequence()
            .succeed();
    }
}
