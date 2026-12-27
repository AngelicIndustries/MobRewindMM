package industries.angelic.mobrewindmm.common.savanna;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.common.FrostmawSites;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.config.MMConfig;

public final class Grove implements IWorldGenerator {

    static final Block THATCH = new Block(Material.grass) {

        private IIcon top;

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister atlas) {
            top = atlas.registerIcon("mobrewindmm:thatch_block_top");
            blockIcon = atlas.registerIcon("mobrewindmm:thatch_block_side");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return side < 2 ? top : blockIcon;
        }
    }.setBlockName("mobrewindmm.thatch_block")
        .setCreativeTab(CreativeTabs.tabBlock)
        .setHardness(.5F)
        .setStepSound(Block.soundTypeGrass);

    private static final String DATA = "mobrewindmm_groves";

    static long key(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xffffffffL);
    }

    public static final class Sites extends WorldSavedData {

        final Set<Long> pending = new HashSet<>(), built = new HashSet<>();

        public Sites(String id) {
            super(id);
        }

        static Sites get(World world) {
            Sites data = (Sites) world.perWorldStorage.loadData(Sites.class, DATA);
            if (data == null) {
                data = new Sites(DATA);
                world.perWorldStorage.setData(DATA, data);
            }
            return data;
        }

        private void load(Set<Long> target, int[] pairs) {
            target.clear();
            for (int i = 1; i < pairs.length; i += 2) target.add(key(pairs[i - 1], pairs[i]));
        }

        private int[] save(Set<Long> positions) {
            int[] pairs = new int[positions.size() * 2];
            int i = 0;
            for (long k : positions) {
                pairs[i++] = (int) (k >> 32);
                pairs[i++] = (int) k;
            }
            return pairs;
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            n.setIntArray("Pending", save(pending));
            n.setIntArray("Built", save(built));
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            load(pending, n.getIntArray("Pending"));
            load(built, n.getIntArray("Built"));
        }
    }

    static boolean nearby(World w, int x, int z) {
        Sites data = Sites.get(w);
        for (int i = (x >> 4) - 2; i <= (x >> 4) + 2; i++) for (int j = (z >> 4) - 2; j <= (z >> 4) + 2; j++)
            if (data.built.contains(key(i, j)) || data.pending.contains(key(i, j))) return true;
        return false;
    }

    static boolean candidate(long seed, int x, int z) {
        int rx = Math.floorDiv(x, 25), rz = Math.floorDiv(z, 25);
        Random r = new Random(seed + 341873128712L * rx + 132897987541L * rz + 23311138);
        return x == 25 * rx + (r.nextInt(17) + r.nextInt(17)) / 2 && z == 25 * rz + (r.nextInt(17) + r.nextInt(17)) / 2;
    }

    public static boolean habitat(BiomeGenBase biome) {
        if (Savanna.savanna(biome)) return true;
        if (biome == null) return false;
        for (String name : MMConfig.extraGroveBiomes) if (name.trim()
            .equalsIgnoreCase(biome.biomeName)) return true;
        return false;
    }

    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkProvider gen, IChunkProvider provider) {
        if (!MMConfig.groves || w.provider.dimensionId != 0
            || !w.getWorldInfo()
                .isMapFeaturesEnabled()
            || !candidate(w.getSeed(), cx, cz)) return;
        int x = cx * 16 + 8, z = cz * 16 + 8;
        if (!Habitats.GROVE.test(w.getBiomeGenForCoords(x, z)) || FrostmawSites.villageNearby(w, cx, cz)) return;
        Sites sites = Sites.get(w);
        if (!sites.built.contains(key(cx, cz)) && sites.pending.add(key(cx, cz))) sites.markDirty();
    }

    // Population can cross five chunks. Never force neighbouring chunks from an IWorldGenerator.
    @SubscribeEvent
    public void populate(TickEvent.WorldTickEvent ev) {
        World w = ev.world;
        if (!MMConfig.groves || ev.phase != TickEvent.Phase.END
            || w.isRemote
            || w.provider.dimensionId != 0
            || w.getTotalWorldTime() % 20 != 0
            || w.difficultySetting == EnumDifficulty.PEACEFUL) return;
        Sites sites = Sites.get(w);
        if (sites.pending.isEmpty()) return;
        for (EntityPlayer p : w.playerEntities) {
            for (int x = p.chunkCoordX - 6; x <= p.chunkCoordX + 6; x++)
                for (int z = p.chunkCoordZ - 6; z <= p.chunkCoordZ + 6; z++) {
                    if (!sites.pending.contains(key(x, z)) || !ready(w, x, z)) continue;
                    build(w, x, z);
                    return;
                }
        }
    }

    private static boolean ready(World w, int cx, int cz) {
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            if (!w.getChunkProvider()
                .chunkExists(x, z) || !w.getChunkFromChunkCoords(x, z).isTerrainPopulated) return false;
        }
        return true;
    }

    static boolean build(World w, int cx, int cz) {
        Sites s = Sites.get(w);
        if (!s.pending.remove(key(cx, cz))) return false;
        s.markDirty();
        if (s.built.contains(key(cx, cz))) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8, y = ground(w, x, z);
        if (y < 2 || w.villageCollectionObj.findNearestVillage(x, y, z, 160) != null) return false;
        Random r = new Random(w.getSeed() ^ key(cx, cz) ^ 23311138);
        List<GrovePiece> plan = new ArrayList<>();
        int turn = r.nextInt(4);
        plan.add(new GrovePiece("firepit", x, y, z, r.nextInt(4), -3, -2, -3));
        int bx = x + GrovePiece.dx(0, 9, turn), bz = z + GrovePiece.dz(0, 9, turn);
        int by = ground(w, bx, bz);
        if (by < 0 || Math.abs(by - y) > 4) return false;
        plan.add(new GrovePiece("umvuthi_throne", bx, by, bz, turn, -9, 0, 0));
        for (GrovePiece piece : plan) if (!piece.clear(w)) return false;
        scatter(w, plan, r, x, y, z, "platform", 2 + r.nextInt(2), 2, 13, 8, 30);
        scatter(w, plan, r, x, y, z, "tree", 2 + r.nextInt(3), 3, 13, 14, 30);
        scatter(w, plan, r, x, y, z, "firepit_small", 2 + r.nextInt(3), 2, 8, 15, 10);
        scatter(w, plan, r, x, y, z, "spike", 7 + r.nextInt(10), 4, 8, 15, 10);
        if (plan.stream()
            .noneMatch(piece -> piece.name.startsWith("platform"))) return false;
        s.built.add(key(cx, cz));
        for (GrovePiece piece : plan) piece.place(w, r);
        int count = 5 + r.nextInt(5);
        for (int i = 0; i < count; i++) for (int attempt = 0; attempt < 20; attempt++) {
            double a = Math.toRadians(r.nextInt(360));
            int distance = r.nextInt(10) + 2;
            int px = x + (int) Math.round(distance * Math.sin(a)), pz = z + (int) Math.round(distance * Math.cos(a));
            int py = ground(w, px, pz);
            if (py < 0 || Math.abs(py - y) > 3 || w.getBlock(px, py, pz) != Blocks.grass) continue;
            Umvuthana u = new Umvuthana(w);
            u.setLocationAndAngles(px + .5, py + 1, pz + .5, r.nextInt(360), 0);
            if (!w.getCollidingBoundingBoxes(u, u.boundingBox)
                .isEmpty()) continue;
            u.setHomeArea(x, y, z, 20);
            if (w.spawnEntityInWorld(u)) break;
        }
        return true;
    }

    static int ground(World w, int x, int z) {
        int y = w.getPrecipitationHeight(x, z);
        for (; y > 1; y--) {
            Block block = w.getBlock(x, y, z);
            if (block.getMaterial()
                .isLiquid()) return -1;
            if (block.getMaterial()
                .blocksMovement() && !block.isWood(w, x, y, z)
                && !block.isLeaves(w, x, y, z)) return y;
        }
        return -1;
    }

    private static void scatter(World w, List<GrovePiece> plan, Random r, int x, int y, int z, String name, int count,
        int variants, int min, int spread, int attempts) {
        for (int i = 0; i < count; i++) for (int j = 0; j < attempts; j++) {
            double distance = min + r.nextInt(spread), angle = Math.toRadians(r.nextInt(360));
            int px = x + (int) Math.floor(distance * Math.sin(angle)),
                pz = z + (int) Math.floor(distance * Math.cos(angle));
            int py = ground(w, px, pz);
            if (py < 0 || Math.abs(py - y) > 5) continue;
            int n = 1 + r.nextInt(variants), turn = r.nextInt(4);
            int ox = -1, oy = 0, oz = -1;
            switch (name) {
                case "tree" -> {
                    ox = n == 1 ? -5 : -3;
                    oy = 1;
                    oz = -3;
                }
                case "platform" -> {
                    ox = n == 1 ? -5 : 0;
                    oz = -5;
                }
                case "spike" -> {
                    ox = n == 1 ? -1 : 0;
                    oy = 1;
                    oz = 0;
                }
            }
            GrovePiece piece = new GrovePiece(name + "_" + n, px, py, pz, turn, ox, oy, oz);
            if (!piece.fits(w, plan, x, z)) continue;
            if (name.equals("platform") && n == 2) {
                GrovePiece extra = new GrovePiece("platform_extend", px, py, pz, turn, 8, 1, -2);
                if (extra.fits(w, plan, x, z)) plan.add(extra);
            }
            plan.add(piece);
            break;
        }
    }
}
