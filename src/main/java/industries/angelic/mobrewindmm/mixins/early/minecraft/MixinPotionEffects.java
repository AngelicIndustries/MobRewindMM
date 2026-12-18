package industries.angelic.mobrewindmm.mixins.early.minecraft;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewindmm.common.item.MoonPaw;
import industries.angelic.mobrewindmm.common.item.PoisonResistance;

@Mixin(EntityLivingBase.class)
public abstract class MixinPotionEffects {

    // Remove poison before vanilla starts iterating the active effects.
    @Inject(method = "updatePotionEffects", at = @At("HEAD"), require = 1)
    private void mobrewindmm$resistPoison(CallbackInfo ci) {
        PoisonResistance.clearPoison((EntityLivingBase) (Object) this);
    }

    @Inject(method = "addPotionEffect", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewindmm$eclipse(PotionEffect effect, CallbackInfo ci) {
        if (MoonPaw.suppress((EntityLivingBase) (Object) this, effect)) ci.cancel();
    }
}
