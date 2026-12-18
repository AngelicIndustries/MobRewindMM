package industries.angelic.mobrewindmm.mixins.late.wrought;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bobmowzie.mowziesmobs.server.item.ItemWroughtAxe;
import com.google.common.collect.Multimap;

import industries.angelic.mobrewindmm.common.wrought.AxeAttack;
import industries.angelic.mobrewindmm.config.WroughtConfig;

@Mixin(value = ItemWroughtAxe.class, remap = false)
public abstract class MixinAxe extends ItemSword {

    private MixinAxe(ToolMaterial material) {
        super(material);
    }

    @Override
    public Multimap getAttributeModifiers(ItemStack stack) {
        Multimap attributes = super.getAttributeModifiers(stack);
        String attack = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
        attributes.removeAll(attack);
        attributes.put(attack, new AttributeModifier(field_111210_e, "Weapon modifier", 8, 0));
        return attributes;
    }

    @Inject(method = { "hitEntity", "func_77644_a" }, at = @At("HEAD"))
    private void mm$wear(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker,
        CallbackInfoReturnable<Boolean> cir) {
        if (WroughtConfig.breakableAxe && !attacker.worldObj.isRemote) stack.damageItem(2, attacker);
    }

    @Inject(method = { "onItemRightClick", "func_77659_a" }, at = @At("HEAD"), cancellable = true)
    private void mm$attack(ItemStack stack, World world, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        AxeAttack.use(player, stack);
        cir.setReturnValue(stack);
    }
}
