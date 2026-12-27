package industries.angelic.mobrewindmm.common;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import cpw.mods.fml.common.IWorldGenerator;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.config.FrostmawConfig;

public final class FrostmawSites implements IWorldGenerator {

    private static final String KEY = "mobrewindmm_frostmaws";
    private NBTTagCompound template;

    public static final class Sites extends WorldSavedData {

        private final Set<Long> generated = new HashSet<>();

        public Sites(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            int[] coords = tag.getIntArray("Sites");
            for (int i = 1; i < coords.length; i += 2) generated.add(key(coords[i - 1], coords[i]));
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            int[] coords = new int[generated.size() * 2];
            int i = 0;
            for (long site : generated) {
                coords[i++] = (int) (site >> 32);
                coords[i++] = (int) site;
            }
            tag.setIntArray("Sites", coords);
        }
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    static boolean candidate(long seed, int cx, int cz) {
        int spacing = FrostmawConfig.spacing, spread = spacing - 8;
        int x = Math.floorDiv(cx, spacing), z = Math.floorDiv(cz, spacing);
        Random r = new Random(seed + 341873128712L * x + 132897987541L * z + 23317578);
        return cx == x * spacing + (r.nextInt(spread) + r.nextInt(spread)) / 2
            && cz == z * spacing + (r.nextInt(spread) + r.nextInt(spread)) / 2;
    }

    // A village can be scheduled before there are villagers or doors to find.
    public static boolean villageNearby(World world, int cx, int cz) {
        if (!world.getWorldInfo()
            .isMapFeaturesEnabled()) return false;
        for (int rx = Math.floorDiv(cx - 10, 32); rx <= Math.floorDiv(cx + 10, 32); rx++) {
            for (int rz = Math.floorDiv(cz - 10, 32); rz <= Math.floorDiv(cz + 10, 32); rz++) {
                Random seed = new Random(world.getSeed() + 341873128712L * rx + 132897987541L * rz + 10387312);
                int vx = rx * 32 + seed.nextInt(24), vz = rz * 32 + seed.nextInt(24);
                if (Math.abs(vx - cx) <= 10 && Math.abs(vz - cz) <= 10
                    && world.getWorldChunkManager()
                        .areBiomesViable(vx * 16 + 8, vz * 16 + 8, 0, MapGenVillage.villageSpawnBiomes))
                    return true;
            }
        }
        return false;
    }

    static boolean snow(BiomeGenBase biome) {
        if (biome == null) return false;
        if (!BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)) return false;
        for (Type type : new Type[] { Type.OCEAN, Type.RIVER, Type.BEACH, Type.FOREST, Type.CONIFEROUS })
            if (BiomeDictionary.isBiomeOfType(biome, type)) return false;
        return true;
    }

    // The source template contains an air clearance mask and a single entity.
    // Reject obstructed sites instead of cutting through existing buildings.
    private NBTTagCompound spawn() {
        if (template != null) return template;
        try (InputStream in = DepEnsurerAPI
            .open(MobRewindMM.MODID, "mm182", "data/mowziesmobs/structures/frostmaw_spawn.nbt")) {
            NBTTagList entries = CompressedStreamTools.readCompressed(in)
                .getTagList("entities", 10);
            NBTTagCompound entry = entries.getCompoundTagAt(0);
            if (entries.tagCount() != 1 || !"mowziesmobs:frostmaw".equals(
                entry.getCompoundTag("nbt")
                    .getString("id")))
                throw new IOException("Unexpected entity");
            template = entry;
            return entry;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read Frostmaw spawn template", e);
        }
    }

    @Override
    public void generate(Random random, int cx, int cz, World world, IChunkProvider generator,
        IChunkProvider provider) {
        if (!FrostmawConfig.generate || world.provider.dimensionId != 0 || !candidate(world.getSeed(), cx, cz)) return;
        Sites sites = (Sites) world.perWorldStorage.loadData(Sites.class, KEY);
        if (sites == null) {
            sites = new Sites(KEY);
            world.perWorldStorage.setData(KEY, sites);
        }
        long site = key(cx, cz);
        if (sites.generated.contains(site)) return;
        NBTTagCompound entry = spawn();
        NBTTagList pos = entry.getTagList("pos", 6);
        // Keep the rotated template in the populated 16 by 16 footprint.
        int turn = random.nextInt(4);
        double u = pos.func_150309_d(0), v = pos.func_150309_d(2);
        double x = cx * 16 + 16 + (turn == 0 ? u : turn == 1 ? -v : turn == 2 ? -u : v);
        double z = cz * 16 + 16 + (turn == 0 ? v : turn == 1 ? u : turn == 2 ? -v : -u);
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!Habitats.FROSTMAW.test(world.getBiomeGenForCoords(bx, bz))) return;
        int y = world.getPrecipitationHeight(bx, bz);
        if (world.getBlock(bx, y - 1, bz) == Blocks.snow_layer) y--;
        if (y < 1 || !world.getBlock(bx, y - 1, bz)
            .getMaterial()
            .isSolid()
            || villageNearby(world, cx, cz)
            || world.villageCollectionObj.findNearestVillage(bx, y, bz, 160) != null) return;
        AxisAlignedBB nearby = AxisAlignedBB.getBoundingBox(x - 100, y - 100, z - 100, x + 100, y + 100, z + 100);
        if (!world.getEntitiesWithinAABB(EntityFrostmaw.class, nearby)
            .isEmpty()
            || !world.getEntitiesWithinAABB(EntityVillager.class, nearby)
                .isEmpty())
            return;
        EntityFrostmaw boss = new EntityFrostmaw(world);
        boss.setLocationAndAngles(x, y + pos.func_150309_d(1), z, turn * 90, 0);
        boss.setCrystal(
            entry.getCompoundTag("nbt")
                .getBoolean("has_crystal"));
        if (boss.boundingBox.maxY > world.getHeight() || !world.getCollidingBoundingBoxes(boss, boss.boundingBox)
            .isEmpty() || world.isAnyLiquid(boss.boundingBox)) return;
        if (world.spawnEntityInWorld(boss)) {
            sites.generated.add(site);
            sites.markDirty();
        }
    }
}
