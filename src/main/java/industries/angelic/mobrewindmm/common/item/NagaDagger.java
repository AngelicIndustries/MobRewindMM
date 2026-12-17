package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.google.common.collect.Multimap;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class NagaDagger extends ItemSword {

    public NagaDagger() {
        super(ToolMaterial.STONE);
        setUnlocalizedName("mobrewindmm.naga_fang_dagger");
        setTextureName("mobrewindmm:naga_fang_dagger");
    }

    @Override
    public Multimap<String, AttributeModifier> getItemAttributeModifiers() {
        Multimap<String, AttributeModifier> modifiers = super.getItemAttributeModifiers();
        String key = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
        modifiers.removeAll(key);
        modifiers.put(key, new AttributeModifier(field_111210_e, "Naga Fang Dagger", 2, 0));
        return modifiers;
    }

    @Override
    public boolean getIsRepairable(ItemStack weapon, ItemStack material) {
        return material.getItem() == MMItems.NAGA_FANG;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (!target.worldObj.isRemote) target.addPotionEffect(new PotionEffect(Potion.poison.id, 40, 3));
        stack.damageItem(1, attacker);
        return true;
    }

    @SubscribeEvent
    public void backstab(LivingHurtEvent hit) {
        EntityLivingBase target = hit.entityLiving;
        if (target.worldObj.isRemote || !(hit.source.getSourceOfDamage() instanceof EntityPlayer)
            || !"player".equals(hit.source.damageType)) return;
        EntityPlayer player = (EntityPlayer) hit.source.getSourceOfDamage();
        if (player.getHeldItem() == null || player.getHeldItem()
            .getItem() != this) return;
        double x = target.posX - player.posX, z = target.posZ - player.posZ,
            angle = Math.toRadians(target.rotationYawHead);
        if (-x * Math.sin(angle) + z * Math.cos(angle) > 0.7 * Math.hypot(x, z)) {
            hit.ammount *= 2;
            target.playSound("mobrewindmm:naga.acidhit", 1, 1.2F);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.mobrewindmm.naga_fang_dagger.tip"));
    }
}
