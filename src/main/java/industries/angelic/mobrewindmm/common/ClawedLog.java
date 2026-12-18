package industries.angelic.mobrewindmm.common;

import net.minecraft.block.BlockLog;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ClawedLog extends BlockLog {

    public static final ClawedLog INSTANCE = new ClawedLog();

    private ClawedLog() {
        setBlockName("mobrewindmm.clawed_log");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons) {
        field_150167_a = new IIcon[] { icons.registerIcon("mobrewindmm:clawed_log_1"),
            icons.registerIcon("mobrewindmm:clawed_log_2") };
        field_150166_b = new IIcon[] { icons.registerIcon("log_jungle_top") };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        int orientation = world.getBlockMetadata(x, y, z) & 12;
        if (orientation == 0 && side < 2 || orientation == 4 && side >= 4
            || orientation == 8 && (side == 2 || side == 3)) return getTopIcon(0);
        return getSideIcon((x * 31 + y * 73 + z * 19) & 1);
    }

    public static void register() {
        ClawedLog block = INSTANCE;
        GameRegistry.registerBlock(block, "clawed_log");
        GameRegistry.addShapelessRecipe(new ItemStack(Blocks.planks, 4, 3), block);
        GameRegistry.addSmelting(block, new ItemStack(Items.coal, 1, 1), .15F);
    }
}
