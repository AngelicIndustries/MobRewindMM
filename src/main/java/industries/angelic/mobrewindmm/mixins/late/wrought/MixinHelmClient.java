package industries.angelic.mobrewindmm.mixins.late.wrought;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bobmowzie.mowziesmobs.server.item.ItemWroughtHelm;

import industries.angelic.mobrewindmm.client.WroughtHelmet;

@Mixin(value = ItemWroughtHelm.class, remap = false)
public abstract class MixinHelmClient {

    @Inject(method = "getArmorModel", at = @At("HEAD"), cancellable = true)
    private void mm$model(EntityLivingBase wearer, ItemStack stack, int slot, CallbackInfoReturnable<ModelBiped> out) {
        out.setReturnValue(WroughtHelmet.wornBy(wearer));
    }

    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true)
    private void mm$texture(ItemStack stack, Entity entity, int slot, String type, CallbackInfoReturnable<String> out) {
        out.setReturnValue("mobrewindmm:textures/item/wrought_helmet.png");
    }
}
