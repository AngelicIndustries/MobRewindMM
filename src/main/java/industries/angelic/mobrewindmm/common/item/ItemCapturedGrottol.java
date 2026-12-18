package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Facing;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.config.MobConfig;

public final class ItemCapturedGrottol extends Item {

    ItemCapturedGrottol() {
        setCreativeTab(CreativeTabs.tabMisc);
        setMaxStackSize(1);
        setTextureName(MobRewindMM.MODID + ":captured_grottol");
        setUnlocalizedName(MobRewindMM.MODID + ".captured_grottol");
    }

    public ItemStack capture(EntityGrottol mob) {
        ItemStack item = new ItemStack(this);
        // Only portable state belongs on the item. A released mob gets a fresh UUID and no rider tree.
        NBTTagCompound data = new NBTTagCompound();
        mob.writeAppearance(data);
        data.setFloat("Health", mob.getHealth());
        if (mob.hasCustomNameTag()) data.setString("CustomName", mob.getCustomNameTag());
        item.setTagInfo("EntityTag", data);
        return item;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!MobConfig.grottol || side < 1 || side > 5 || stack.stackSize <= 0) return false;
        x += Facing.offsetsXForSide[side];
        y += Facing.offsetsYForSide[side];
        z += Facing.offsetsZForSide[side];
        if (y < 0 || y + 1 >= world.getHeight() || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (world.isRemote) return true;
        EntityGrottol mob = new EntityGrottol(world);
        mob.setLocationAndAngles(x + 0.5, y, z + 0.5, player.rotationYaw + 180, 0);
        if (!world.checkNoEntityCollision(mob.boundingBox) || !world.getCollidingBoundingBoxes(mob, mob.boundingBox)
            .isEmpty() || world.isAnyLiquid(mob.boundingBox)) return false;
        if (stack.hasTagCompound()) {
            NBTTagCompound tag = stack.getTagCompound()
                .getCompoundTag("EntityTag");
            mob.readAppearance(tag);
            if (tag.getFloat("Health") > 0) mob.setHealth(tag.getFloat("Health"));
            if (tag.hasKey("CustomName")) mob.setCustomNameTag(tag.getString("CustomName"));
        }
        if (stack.hasDisplayName()) mob.setCustomNameTag(stack.getDisplayName());
        mob.func_110163_bv();
        if (!world.spawnEntityInWorld(mob)) return false;
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.mobrewindmm.captured_grottol.tip"));
    }
}
