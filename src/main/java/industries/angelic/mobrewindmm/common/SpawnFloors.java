package industries.angelic.mobrewindmm.common;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.config.GrottolConfig;
import industries.angelic.mobrewindmm.config.NagaConfig;

/** Resolve the lists once at the first spawn check, after mods and scripts have registered their ores. */
public final class SpawnFloors {

    private static final int ALL = 0xffff;
    private static final String[] ROCK = { "minecraft:stone", "ore:stone", "ore:stoneGranite", "ore:stoneDiorite",
        "ore:stoneAndesite", "ore:stoneBasalt", "ore:stoneMarble", "ore:stoneLimestone" };

    public static final SpawnFloors GROTTOL = new SpawnFloors(
        GrottolConfig.spawnFloors,
        "*:deepslate",
        "DeeperCaves:deep_stone",
        "DeeperCaves:dark_stone",
        "DeeperCaves:abandoned_stone",
        "DeeperCaves:forgotten_stone",
        "DeeperCaves:soul_stone",
        "DeeperCaves:corrupted_soul_stone",
        "DeeperCaves:basalt",
        "DeeperCaves:granite:0",
        "DeeperCaves:diorite:0",
        "DeeperCaves:andesite:0");
    public static final SpawnFloors NAGA = new SpawnFloors(NagaConfig.spawnFloors, "minecraft:grass");

    private final Map<Block, Integer> masks = new IdentityHashMap<>();

    SpawnFloors(String[] entries, String... extraDefaults) {
        for (String entry : entries) {
            String name = entry.trim();
            if (name.equals("@default")) {
                for (String rock : ROCK) add(rock);
                for (String extra : extraDefaults) add(extra);
            } else if (!name.isEmpty()) add(name);
        }
    }

    private void add(String name) {
        if (name.startsWith("ore:")) {
            for (ItemStack stack : OreDictionary.getOres(name.substring(4), false)) {
                if (stack.getItem() instanceof ItemBlock)
                    allow(Block.getBlockFromItem(stack.getItem()), stack.getItemDamage());
            }
            return;
        }
        String[] parts = name.split(":", -1);
        if (parts.length < 2 || parts.length > 3
            || parts[0].isEmpty()
            || parts[1].isEmpty()
            || parts.length == 3 && !parts[2].matches("[0-9]|1[0-5]")) {
            MobRewindMM.LOG.warn("Ignoring invalid spawn floor '{}'", name);
            return;
        }
        int meta = parts.length == 3 ? Integer.parseInt(parts[2]) : OreDictionary.WILDCARD_VALUE;
        String suffix = ":" + parts[1];
        if (parts[0].equals("*")) {
            for (Object key : Block.blockRegistry.getKeys()) {
                if (key.toString()
                    .endsWith(suffix)) allow((Block) Block.blockRegistry.getObject(key), meta);
            }
        } else allow((Block) Block.blockRegistry.getObject(parts[0] + suffix), meta);
    }

    private void allow(Block block, int meta) {
        if (block == null || block == Blocks.air) return;
        if (meta == OreDictionary.WILDCARD_VALUE) masks.put(block, ALL);
        else if (meta >= 0 && meta < 16) masks.merge(block, 1 << meta, (a, b) -> a | b);
    }

    public boolean test(World world, int x, int y, int z) {
        Integer mask = masks.get(world.getBlock(x, y, z));
        return mask != null && (mask == ALL || (mask & (1 << world.getBlockMetadata(x, y, z))) != 0);
    }
}
