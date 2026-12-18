package industries.angelic.mobrewindmm.mixins.early.minecraft.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewindmm.client.AxePose;

@Mixin(ModelBiped.class)
public abstract class MixinAxePose {

    @Unique
    private Runnable mm$restore;

    @Inject(method = "setRotationAngles", at = @At("HEAD"))
    private void mm$reset(float swing, float step, float age, float yaw, float pitch, float scale, Entity e,
        CallbackInfo ci) {
        if (mm$restore != null) {
            mm$restore.run();
            mm$restore = null;
        }
    }

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void mm$pose(float swing, float step, float age, float yaw, float pitch, float scale, Entity e,
        CallbackInfo ci) {
        if (AxePose.active(e)) mm$restore = AxePose.apply((ModelBiped) (Object) this, e);
    }
}
