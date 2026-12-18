package industries.angelic.mobrewindmm.mixins.late.wrought;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.bobmowzie.mowziesmobs.server.world.MowzieWorldGenerator;

import industries.angelic.mobrewindmm.config.MobConfig;

@Mixin(value = MowzieWorldGenerator.class, remap = false)
public abstract class MixinWroughtChamber {

    @Inject(method = "tryWroughtChamber", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewindmm$checkChamber(CallbackInfo ci) {
        if (!MobConfig.wroughtnaut) ci.cancel();
    }
}
