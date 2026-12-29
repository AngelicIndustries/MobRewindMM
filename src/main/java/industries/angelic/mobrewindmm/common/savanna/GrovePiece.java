package industries.angelic.mobrewindmm.common.savanna;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.world.World;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.common.ClawedLog;

final class GrovePiece {

    private static final Map<String, Template> TEMPLATES = new HashMap<>();
    private static final int[] STAIR = { 2, 1, 3, 0 }, WALL = { 3, 4, 2, 5 }, TRAP = { 1, 2, 0, 3 };
    private static JsonObject loot;
    final String name;
    private final NBTTagList palette, blocks;
    private final int[][] bottom;
    private final int x, y, z, turn, minX, minZ, maxX, maxZ, height;

    // Template bounds also contain untouched corners. Explicit air and marker writes still count.
    private static final class Template {

        final NBTTagList palette, blocks;
        final int[][] bottom;
        final int height;

        Template(String name) {
            NBTTagCompound data = load(name);
            palette = data.getTagList("palette", 10);
            blocks = data.getTagList("blocks", 10);
            NBTTagList size = data.getTagList("size", 3);
            height = num(size, 1);
            bottom = new int[num(size, 0)][num(size, 2)];
            for (int[] row : bottom) Arrays.fill(row, -1);
            for (int i = 0; i < blocks.tagCount(); i++) {
                NBTTagList pos = blocks.getCompoundTagAt(i)
                    .getTagList("pos", 3);
                int x = num(pos, 0), y = num(pos, 1), z = num(pos, 2);
                if (bottom[x][z] < 0 || y < bottom[x][z]) bottom[x][z] = y;
            }
        }
    }

    private static InputStream open(String path) throws IOException {
        return DepEnsurerAPI.open("mobrewindmm", "mm182", "data/mowziesmobs/" + path);
    }

    private static NBTTagCompound load(String name) {
        String path = name.equals("umvuthi_throne") ? name : "umvuthana_" + name;
        try (InputStream in = open("structures/umvuthana/" + path + ".nbt")) {
            return CompressedStreamTools.readCompressed(in);
        } catch (IOException e) {
            throw new IllegalStateException("Missing grove template " + path, e);
        }
    }

    static int dx(int x, int z, int rot) {
        return switch (rot & 3) {
            case 0 -> x;
            case 1 -> -z;
            case 2 -> -x;
            default -> z;
        };
    }

    static int dz(int x, int z, int rot) {
        return dx(z, -x, rot);
    }

    GrovePiece(String name, int px, int py, int pz, int turn, int ox, int oy, int oz) {
        this.name = name;
        this.turn = turn;
        x = px + dx(ox, oz, turn);
        y = py + oy;
        z = pz + dz(ox, oz, turn);
        Template template = TEMPLATES.computeIfAbsent(name, Template::new);
        palette = template.palette;
        blocks = template.blocks;
        bottom = template.bottom;
        height = template.height;
        int w = bottom.length - 1, d = bottom[0].length - 1;
        int endX = x + dx(w, d, turn), endZ = z + dz(w, d, turn);
        minX = Math.min(x, endX);
        minZ = Math.min(z, endZ);
        maxX = Math.max(x, endX);
        maxZ = Math.max(z, endZ);
    }

    private static int num(NBTTagList list, int i) {
        return Integer.parseInt(list.getStringTagAt(i));
    }

    boolean fits(World w, List<GrovePiece> others, int cx, int cz) {
        if (minX < cx - 36 || minZ < cz - 36 || maxX > cx + 35 || maxZ > cz + 35) return false;
        for (GrovePiece p : others)
            if (minX <= p.maxX && maxX >= p.minX && minZ <= p.maxZ && maxZ >= p.minZ) return false;
        return clear(w);
    }

    boolean contains(int bx, int bz) {
        return bx >= minX && bx <= maxX && bz >= minZ && bz <= maxZ;
    }

    private int bottomAt(int bx, int bz) {
        return bottom[dx(bx - x, bz - z, -turn)][dz(bx - x, bz - z, -turn)];
    }

    boolean clear(World w) {
        return clear(w, null);
    }

    boolean clear(World w, GroveTerrain terrain) {
        if (y < 0 || y + height >= w.getHeight()) return false;
        for (int bx = minX; bx <= maxX; bx++) for (int bz = minZ; bz <= maxZ; bz++) {
            int low = bottomAt(bx, bz);
            if (low < 0) continue;
            int floor = Grove.ground(w, bx, bz);
            if (floor < 0) return false;
            if (terrain == null || low > 2) {
                if (Math.abs(floor - y) > 6) return false;
            } else {
                // Stone firepit blocks need ground underneath. The throne has its own descending posts.
                boolean firepit = name.equals("firepit");
                int min = firepit ? y + low - 1 : y - 6;
                int max = firepit ? y + 4 : y + 6;
                if (!terrain.fit(w, bx, bz, floor, min, max)) return false;
            }
            for (int by = Math.min(floor, y); by <= y + height; by++) {
                Block b = w.getBlock(bx, by, bz);
                if (b.getMaterial()
                    .isLiquid() || b.hasTileEntity(w.getBlockMetadata(bx, by, bz))) return false;
                if (b != Blocks.air && b != Blocks.grass
                    && b != Blocks.dirt
                    && b != Blocks.stone
                    && b != Blocks.sand
                    && b != Blocks.gravel
                    && !wildflower(b)
                    && !"etfuturum:coarse_dirt".equals(Block.blockRegistry.getNameForObject(b))
                    && !b.isLeaves(w, bx, by, bz)
                    && !b.isWood(w, bx, by, bz)
                    && !b.isReplaceable(w, bx, by, bz)) return false;
            }
        }
        return true;
    }

    static boolean wildflower(Block b) {
        return b == Blocks.yellow_flower || b == Blocks.red_flower || b == Blocks.double_plant;
    }

    static void clearPlant(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b != Blocks.tallgrass && !wildflower(b)) return;
        if (b == Blocks.double_plant && w.getBlock(x, y + 1, z) == b) w.setBlock(x, y + 1, z, Blocks.air, 0, 2);
        w.setBlock(x, y, z, Blocks.air, 0, 2);
    }

    void place(World w, Random r) {
        // Template writes skip neighbor updates. Clear both halves before replacing their support.
        for (int bx = minX; bx <= maxX; bx++) for (int bz = minZ; bz <= maxZ; bz++) {
            if (bottomAt(bx, bz) >= 0) clearPlant(w, bx, Grove.ground(w, bx, bz) + 1, bz);
        }
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound b = blocks.getCompoundTagAt(i), state = palette.getCompoundTagAt(b.getInteger("state"));
            String id = state.getString("Name");
            id = id.substring(id.indexOf(':') + 1);
            boolean marker = id.equals("structure_block");
            if (marker != (pass == 1)) continue;
            NBTTagList p = b.getTagList("pos", 3);
            int u = num(p, 0), v = num(p, 2);
            int bx = x + dx(u, v, turn), by = y + num(p, 1), bz = z + dz(u, v, turn);
            if (marker) marker(
                w,
                r,
                bx,
                by,
                bz,
                b.getCompoundTag("nbt")
                    .getString("metadata"));
            else block(w, bx, by, bz, id, state.getCompoundTag("Properties"));
        }
    }

    private int dir(String facing) {
        return (turn + switch (facing) {
            case "west" -> 1;
            case "north" -> 2;
            case "east" -> 3;
            default -> 0;
        }) & 3;
    }

    private static Block campfire() {
        Block b = GameRegistry.findBlock("campfirebackport", "campfire");
        return b == null ? Blocks.torch : b;
    }

    private void block(World w, int x, int y, int z, String id, NBTTagCompound props) {
        int face = dir(props.getString("facing")), top = "top".equals(props.getString("type")) ? 8 : 0;
        int stairs = STAIR[face] + ("top".equals(props.getString("half")) ? 4 : 0);
        int axis = switch (props.getString("axis")) {
            case "x" -> turn % 2 == 0 ? 4 : 8;
            case "z" -> turn % 2 == 0 ? 8 : 4;
            default -> 0;
        };
        Block b;
        int meta = 0;
        switch (id) {
            case "air" -> b = Blocks.air;
            case "acacia_leaves" -> {
                b = Blocks.leaves2;
                meta = 4;
            }
            case "acacia_planks" -> {
                b = Blocks.planks;
                meta = 4;
            }
            case "stripped_jungle_wood" -> {
                b = Blocks.log;
                meta = 15;
            }
            case "stripped_mangrove_log" -> {
                b = Blocks.log2;
                meta = axis;
            }
            case "clawed_log" -> {
                b = ClawedLog.INSTANCE;
                meta = axis;
            }
            case "mangrove_fence" -> b = Blocks.fence;
            case "mangrove_wall_sign" -> {
                b = Blocks.wall_sign;
                meta = WALL[face];
            }
            case "mangrove_trapdoor" -> {
                b = Blocks.trapdoor;
                meta = TRAP[face] + ("true".equals(props.getString("open")) ? 4 : 0)
                    + ("top".equals(props.getString("half")) ? 8 : 0);
            }
            case "mangrove_slab", "acacia_slab" -> {
                b = Blocks.wooden_slab;
                meta = top + 4;
            }
            case "mangrove_stairs", "acacia_stairs" -> {
                b = Blocks.acacia_stairs;
                meta = stairs;
            }
            case "smooth_red_sandstone_stairs" -> {
                b = Blocks.sandstone_stairs;
                meta = stairs;
            }
            case "andesite_slab", "cobblestone_slab", "smooth_red_sandstone_slab" -> {
                b = Blocks.stone_slab;
                meta = top + (id.startsWith("andesite") ? 0 : id.startsWith("cobble") ? 3 : 1);
            }
            case "andesite" -> b = Blocks.stone;
            case "andesite_wall" -> b = Blocks.cobblestone_wall;
            case "magma_block" -> b = Blocks.netherrack;
            case "red_terracotta", "smooth_red_sandstone" -> {
                b = Blocks.stained_hardened_clay;
                meta = 14;
            }
            case "campfire" -> {
                b = campfire();
                meta = b == Blocks.torch ? 5 : WALL[face];
            }
            case "skeleton_skull" -> {
                skull(w, x, y, z, (turn * 4 + Integer.parseInt(props.getString("rotation"))) & 15);
                return;
            }
            case "torch" -> {
                b = Blocks.torch;
                meta = 5;
            }
            default -> b = Block.getBlockFromName("minecraft:" + id);
        }
        if (b != null) w.setBlock(x, y, z, b, meta, 2);
    }

    private void skull(World w, int x, int y, int z, int rotation) {
        w.setBlock(x, y, z, Blocks.skull, 1, 2);
        if (w.getTileEntity(x, y, z) instanceof TileEntitySkull skull) {
            skull.func_152107_a(0);
            skull.func_145903_a(rotation);
        }
    }

    private void marker(World w, Random r, int x, int y, int z, String op) {
        String[] args = op.split("_");
        switch (args[0]) {
            case "trunk", "leg", "base", "support" -> {
                while (y > 1 && !w.getBlock(x, y, z)
                    .getMaterial()
                    .blocksMovement()) {
                    Block b = op.equals("trunk") ? (r.nextInt(5) == 0 ? ClawedLog.INSTANCE : Blocks.log)
                        : op.equals("base") && r.nextBoolean() ? Blocks.planks : Blocks.log2;
                    w.setBlock(x, y--, z, b, b == Blocks.log ? 15 : b == Blocks.planks ? 4 : 0, 2);
                }
            }
            case "umvuthi" -> {
                w.setBlockToAir(x, y, z);
                Umvuthi chief = new Umvuthi(w);
                chief.facing = 180 + 90 * turn;
                chief.setLocationAndAngles(x + .5, y, z + .5, chief.facing, 0);
                chief.setHomeArea(x + dx(0, -18, turn), y - 8, z + dz(0, -18, turn), 32);
                w.spawnEntityInWorld(chief);
            }
            case "chest" -> {
                if (args.length > 1 && r.nextBoolean()) return;
                if (args.length > 1) while (y > 1 && w.isAirBlock(x, y - 1, z)) y--;
                w.setBlock(x, y, z, Blocks.chest, WALL[turn], 2);
                if (w.getTileEntity(x, y, z) instanceof TileEntityChest c) fill(c, r);
            }
            case "campfire" -> w.setBlock(x, y + 1, z, campfire(), 5, 2);
            case "skull" -> skull(w, x, y, z, r.nextInt(16));
            case "mask" -> {
                int d = dir(args[1]);
                EntityItemFrame frame = new EntityItemFrame(w, x - dx(0, 1, d), y, z - dz(0, 1, d), d);
                frame.setDisplayedItem(new ItemStack(Masks.ITEMS[r.nextInt(6)]));
                if (frame.onValidSurface()) w.spawnEntityInWorld(frame);
            }
            case "stairs" -> {
                int d = dir(args[1]);
                for (int i = 0; i < 4 && w.isAirBlock(x, y, z); i++) {
                    w.setBlock(x, y, z, Blocks.wooden_slab, 4 + (i % 2 == 0 ? 8 : 0), 2);
                    x += dx(0, 1, d);
                    z += dz(0, 1, d);
                    if (i % 2 == 1) y--;
                }
            }
            case "spike" -> {
                while (y > 1 && w.isAirBlock(x, y - 1, z)) y--;
                for (int j = 1; j <= 3; j++) for (int i = 0; i < Integer.parseInt(args[j]); i++)
                    w.setBlock(x, y++, z, j == 1 ? Blocks.log2 : j == 2 ? Blocks.fence : Blocks.iron_bars, 0, 2);
                if ("1".equals(args[4]) && r.nextInt(10) == 0) skull(w, x, y, z, r.nextInt(16));
            }
        }
    }

    private static int weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight")
            .getAsInt() : 1;
    }

    private static int roll(JsonObject range, Random r) {
        int min = range.get("min")
            .getAsInt();
        return min + r.nextInt(
            1 + range.get("max")
                .getAsInt() - min);
    }

    static void fill(TileEntityChest chest, Random r) {
        if (loot == null) try (InputStream in = open("loot_tables/chests/umvuthana_grove_chest.json")) {
            loot = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject()
                .getAsJsonArray("pools")
                .get(0)
                .getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        JsonArray entries = loot.getAsJsonArray("entries");
        int total = 0;
        for (JsonElement e : entries) total += weight(e.getAsJsonObject());
        int n = roll(loot.getAsJsonObject("rolls"), r);
        for (int i = 0; i < n; i++) {
            int choice = r.nextInt(total);
            for (JsonElement e : entries) {
                JsonObject o = e.getAsJsonObject();
                if ((choice -= weight(o)) >= 0) continue;
                String[] key = o.get("name")
                    .getAsString()
                    .split(":");
                int count = o.has("functions") ? roll(
                    o.getAsJsonArray("functions")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonObject("count"),
                    r) : 1;
                ItemStack item = switch (key[1]) {
                    case "grass", "tall_grass" -> new ItemStack(Blocks.tallgrass, count, 1);
                    case "acacia_sapling" -> new ItemStack(Blocks.sapling, count, 4);
                    default -> new ItemStack(
                        GameRegistry.findItem(key[0].equals("minecraft") ? "minecraft" : "mobrewindmm", key[1]),
                        count);
                };
                int slot = r.nextInt(27);
                for (int k = 0; k < 27; k++, slot = (slot + 1) % 27) if (chest.getStackInSlot(slot) == null) {
                    chest.setInventorySlotContents(slot, item);
                    break;
                }
                break;
            }
        }
    }
}
