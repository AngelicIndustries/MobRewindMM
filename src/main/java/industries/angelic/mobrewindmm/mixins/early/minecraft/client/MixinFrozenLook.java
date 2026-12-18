package industries.angelic.mobrewindmm.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewindmm.common.entity.FrostEvents;

// Consume mouse deltas before vanilla or a decoupled camera applies them between game ticks.
@Mixin(value = Entity.class, priority = 1100)
public abstract class MixinFrozenLook {

    @Inject(method = "setAngles", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewindmm$frozenLook(float yaw, float pitch, CallbackInfo ci) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == (Object) this && FrostEvents.ownFreeze(player)) ci.cancel();
    }
}
