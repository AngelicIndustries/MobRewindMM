package industries.angelic.mobrewindmm.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewindmm.common.entity.EntityElokosaHowler;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.config.GrottolConfig;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.mobrewindmm.config.MobConfig;
import industries.angelic.mobrewindmm.config.NagaConfig;

public final class MMSpawnGameTests {

    private MMSpawnGameTests() {}

    private static void column(TestContext t, BiomeGenBase biome) {
        World w = t.world();
        int x = MathHelper.floor_double(t.x(0)), z = MathHelper.floor_double(t.z(0));
        byte[] biomes = w.getChunkFromBlockCoords(x, z)
            .getBiomeArray();
        int index = (x & 15) + 16 * (z & 15);
        byte old = biomes[index];
        boolean check = MobConfig.recheckSpawnBiomes;
        int light = w.skylightSubtracted;
        t.onEnd(() -> {
            biomes[index] = old;
            MobConfig.recheckSpawnBiomes = check;
            w.skylightSubtracted = light;
        });
        biomes[index] = (byte) biome.biomeID;
        MobConfig.recheckSpawnBiomes = true;
        w.skylightSubtracted = 15;
    }

    @GameTest(description = "Grottol depth and skin follow the surface at Y 64 and 200")
    public static void deepCave(TestContext t) {
        column(t, BiomeGenBase.mushroomIsland);
        int depth = GrottolConfig.minimumDepth;
        t.onEnd(() -> GrottolConfig.minimumDepth = depth);
        GrottolConfig.minimumDepth = 48;
        for (int surface : new int[] { 64, 200 }) {
            int base = surface - 60 - (int) t.y(0);
            t.onEnd(() -> t.fill(0, base, 0, 0, base + 59, 0, Blocks.air));
            t.fill(0, base + 15, 0, 0, base + 59, 0, Blocks.stone);
            EntityGrottol mob = new EntityGrottol(t.world());
            t.setBlock(0, base + 12, 0, Blocks.stone);
            mob.setPosition(t.x(0), surface - 47, t.z(0));
            MobConfig.recheckSpawnBiomes = false;
            t.check(!mob.getCanSpawnHere(), "shallow cave at " + surface);
            t.setBlock(0, base + 12, 0, Blocks.air);
            t.setBlock(0, base + 11, 0, Blocks.stone);
            mob.setPosition(t.x(0), surface - 48, t.z(0));
            MobConfig.recheckSpawnBiomes = true;
            t.check(!mob.getCanSpawnHere(), "ignored mushroom biome");
            MobConfig.recheckSpawnBiomes = false;
            t.check(mob.getCanSpawnHere(), "deep cave rejected at " + surface);
            mob.onSpawnWithEgg(null);
            t.check(mob.skin() == 0, "dark skin too shallow");
            mob.setPosition(t.x(0), surface - 56, t.z(0));
            mob.onSpawnWithEgg(null);
            t.check(mob.skin() == 0, "dark skin at the boundary");
            mob.setPosition(t.x(0), surface - 57, t.z(0));
            mob.onSpawnWithEgg(null);
            t.check(mob.skin() == 1, "missing dark skin");
            t.fill(0, base + 15, 0, 0, base + 45, 0, Blocks.air);
            mob.setPosition(t.x(0), surface - 48, t.z(0));
            t.check(!mob.getCanSpawnHere(), "island counted as cave cover");
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "External biome selection keeps the Naga cliff, light, sky and lift checks")
    public static void shore(TestContext t) {
        column(t, BiomeGenBase.beach);
        World w = t.world();
        int y = 200 - (int) t.y(0);
        int drop = NagaConfig.minimumDrop;
        boolean darkness = NagaConfig.needsDarkness;
        NagaConfig.minimumDrop = 5;
        NagaConfig.needsDarkness = true;
        t.onEnd(() -> {
            NagaConfig.minimumDrop = drop;
            NagaConfig.needsDarkness = darkness;
            t.setBlock(2, y, 0, Blocks.air);
            t.setBlock(12, y - 5, 0, Blocks.air);
            t.setBlock(12, y - 6, 0, Blocks.air);
            for (int dx = -12; dx <= 12; dx += 12)
                for (int dz = -12; dz <= 12; dz += 12) t.setBlock(dx, y - 1, dz, Blocks.air);
            t.setBlock(0, y + 8, 0, Blocks.air);
        });
        EntityNaga naga = new EntityNaga(w);
        naga.setPosition(t.x(0), 200, t.z(0));
        t.setBlock(0, y - 1, 0, Blocks.stone);
        t.check(!naga.getCanSpawnHere(), "accepted flat beach biome");
        MobConfig.recheckSpawnBiomes = false;
        t.setBlock(0, y + 8, 0, Blocks.stone);
        t.check(!naga.getCanSpawnHere(), "ignored roof");
        t.setBlock(0, y + 8, 0, Blocks.air);
        for (int dx = -12; dx <= 12; dx += 12)
            for (int dz = -12; dz <= 12; dz += 12) t.setBlock(dx, y - 1, dz, Blocks.stone);
        t.check(!naga.getCanSpawnHere(), "flat terrain");
        t.setBlock(12, y - 1, 0, Blocks.air);
        t.setBlock(12, y - 5, 0, Blocks.stone);
        t.check(!naga.getCanSpawnHere(), "four block drop");
        t.setBlock(12, y - 5, 0, Blocks.air);
        t.setBlock(12, y - 6, 0, Blocks.stone);
        t.check(naga.getCanSpawnHere() && naga.posY == 205, "cliff rejected or lift wrong");
        EntityNaga lit = new EntityNaga(w);
        lit.setPosition(t.x(0), 200, t.z(0));
        w.skylightSubtracted = 0;
        t.check(!lit.getCanSpawnHere(), "accepted daylight");
        w.skylightSubtracted = 15;
        t.setBlock(2, y, 0, Blocks.glowstone);
        t.check(!lit.getCanSpawnHere(), "accepted block light");
        w.skylightSubtracted = 0;
        NagaConfig.needsDarkness = false;
        t.setBlock(0, y + 8, 0, Blocks.stone);
        t.check(!lit.getCanSpawnHere(), "disabling darkness also disabled the sky check");
        t.setBlock(0, y + 8, 0, Blocks.air);
        t.check(lit.getCanSpawnHere() && lit.posY == 205, "lit cliff rejected with darkness disabled");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Howlers and patrols accept spawner biomes under trees but reject caves")
    public static void packs(TestContext t) {
        column(t, BiomeGenBase.plains);
        String patrols = MMConfig.patrols;
        t.onEnd(() -> MMConfig.patrols = patrols);
        MMConfig.patrols = "ON";
        EntityElokosaHowler howler = new EntityElokosaHowler(t.world());
        Umvuthana.Raptor patrol = new Umvuthana.Raptor(t.world());
        howler.setPosition(t.x(0), t.y(0), t.z(0));
        patrol.setPosition(t.x(0), t.y(0), t.z(0));
        t.setBlock(0, 5, 0, Blocks.leaves);
        t.check(!howler.getCanSpawnHere() && !patrol.getCanSpawnHere(), "ignored biome");
        MobConfig.recheckSpawnBiomes = false;
        t.check(howler.getCanSpawnHere() && patrol.getCanSpawnHere(), "rejected canopy");
        t.setBlock(0, 5, 0, Blocks.stone);
        t.check(!howler.getCanSpawnHere() && !patrol.getCanSpawnHere(), "accepted cave");
        t.sequence()
            .succeed();
    }
}
