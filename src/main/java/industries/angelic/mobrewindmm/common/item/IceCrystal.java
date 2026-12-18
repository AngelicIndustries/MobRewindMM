package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.common.entity.EntityIceBreath;
import industries.angelic.mobrewindmm.common.entity.FrostEvents;
import industries.angelic.mobrewindmm.config.FrostmawConfig;

public final class IceCrystal extends Item {

    public IceCrystal() {
        setUnlocalizedName("mobrewindmm.ice_crystal");
        setTextureName("mobrewindmm:icecrystal");
        setCreativeTab(CreativeTabs.tabCombat);
        setMaxStackSize(1);
        setMaxDamage(600);
        setNoRepair();
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return FrostmawConfig.durability;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    private boolean ready(ItemStack stack) {
        return FrostmawConfig.breakable || stack.getItemDamage() + 5 < stack.getMaxDamage();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!ready(stack) || FrostEvents.frozen(player) || player.isUsingItem()) return stack;
        if (!world.isRemote) stack.damageItem(5, player);
        if (stack.stackSize > 0) {
            player.setItemInUse(stack, getMaxItemUseDuration(stack));
            if (!world.isRemote) EntityIceBreath.begin(player);
        }
        return stack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int remaining) {
        if (player.worldObj.isRemote) return;
        if (!ready(stack) || FrostEvents.frozen(player)) {
            player.stopUsingItem();
            return;
        }
        stack.damageItem(5, player);
        if (stack.stackSize <= 0) player.stopUsingItem();
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity holder, int slot, boolean selected) {
        if (world.isRemote || FrostmawConfig.breakable
            || !(holder instanceof EntityPlayer)
            || stack.getItemDamage() == 0) return;
        ItemStack using = ((EntityPlayer) holder).isUsingItem() ? ((EntityPlayer) holder).getHeldItem() : null;
        if (using == null || using.getItem() != this) stack.setItemDamage(stack.getItemDamage() - 1);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.mobrewindmm.ice_crystal.cast"));
        if (!FrostmawConfig.breakable) lines.add(StatCollector.translateToLocal("item.mobrewindmm.ice_crystal.charge"));
    }
}
