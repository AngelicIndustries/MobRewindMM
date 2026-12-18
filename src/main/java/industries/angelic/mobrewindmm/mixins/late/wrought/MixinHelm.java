package industries.angelic.mobrewindmm.mixins.late.wrought;

import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bobmowzie.mowziesmobs.server.item.ItemWroughtHelm;

import industries.angelic.mobrewindmm.config.WroughtConfig;

@Mixin(value = ItemWroughtHelm.class, remap = false)
public abstract class MixinHelm extends ItemArmor {

    private MixinHelm(ArmorMaterial m, int index, int type) {
        super(m, index, type);
    }

    @Inject(method = { "isDamageable", "func_77645_m" }, at = @At("HEAD"), cancellable = true)
    private void mm$breakable(CallbackInfoReturnable<Boolean> cir) {
        if (WroughtConfig.breakableHelm) cir.setReturnValue(true);
    }

    @Inject(method = "getDamage", at = @At("HEAD"), cancellable = true)
    private void mm$damage(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (WroughtConfig.breakableHelm) cir.setReturnValue(super.getDamage(stack));
    }

    @Inject(method = "setDamage", at = @At("HEAD"), cancellable = true)
    private void mm$write(ItemStack stack, int amount, CallbackInfo ci) {
        if (WroughtConfig.breakableHelm) {
            super.setDamage(stack, amount);
            ci.cancel();
        }
    }
}
