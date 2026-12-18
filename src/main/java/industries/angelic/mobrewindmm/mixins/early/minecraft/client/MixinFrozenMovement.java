package industries.angelic.mobrewindmm.mixins.early.minecraft.client;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewindmm.common.entity.FrostEvents;

@Mixin(EntityPlayerSP.class)
public abstract class MixinFrozenMovement {

    @Inject(
        method = "onLivingUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/MovementInput;updatePlayerMoveState()V",
            shift = At.Shift.AFTER),
        require = 1)
    private void mobrewindmm$frozenMovement(CallbackInfo ci) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        if (!FrostEvents.ownFreeze(player)) return;
        // Clear only this tick's input. Held keys work again on the first tick after thaw.
        MovementInput input = player.movementInput;
        input.moveForward = input.moveStrafe = 0;
        input.jump = input.sneak = false;
        player.motionX = player.motionZ = 0;
        player.motionY = Math.min(0, player.motionY);
    }
}
