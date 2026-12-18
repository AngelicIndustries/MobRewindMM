package industries.angelic.mobrewindmm.mixins.late.wrought;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bobmowzie.mowziesmobs.server.entity.MowzieEntity;
import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;
import com.bobmowzie.mowziesmobs.server.item.ItemHandler;

import industries.angelic.mobrewindmm.common.wrought.Wrought;

@Mixin(value = EntityWroughtnaut.class, remap = false)
public abstract class MixinWroughtnaut extends MowzieEntity implements Wrought.State {

    @Unique
    private boolean mm$always, mm$loot;
    @Unique
    private int mm$previous;

    @Override
    public boolean mm$alwaysActive() {
        return mm$always;
    }

    @Override
    public int mm$previousWalk() {
        return mm$previous;
    }

    // Legacy drops both items before vanilla checks whether death was cancelled.
    @Inject(method = { "onDeath", "func_70645_a" }, at = @At("HEAD"), cancellable = true)
    private void mm$death(DamageSource cause, CallbackInfo ci) {
        super.onDeath(cause);
        if (!worldObj.isRemote && dead) mm$loot = recentlyHit > 0 && worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot");
        ci.cancel();
    }

    protected MixinWroughtnaut(World world) {
        super(world);
    }

    @Inject(method = { "getHurtSound", "func_70621_aR" }, at = @At("HEAD"), cancellable = true)
    private void mm$hurtSound(CallbackInfoReturnable<String> result) {
        result.setReturnValue("mobrewindmm:wroughtnaut.hurt1");
    }

    @Inject(method = { "getDeathSound", "func_70673_aS" }, at = @At("HEAD"), cancellable = true)
    private void mm$deathSound(CallbackInfoReturnable<String> result) {
        result.setReturnValue("mobrewindmm:wroughtnaut.scream");
    }

    @Inject(method = { "getLivingSound", "func_70639_aQ" }, at = @At("HEAD"), cancellable = true)
    private void mm$ambient(CallbackInfoReturnable<String> result) {
        result.setReturnValue(active && getAnimation() == NO_ANIMATION ? "mobrewindmm:wroughtnaut.ambient" : null);
    }

    @Shadow
    private void doVerticalAttackHitFX() {
        throw new AssertionError();
    }

    @Inject(method = { "entityInit", "func_70088_a" }, at = @At("RETURN"))
    private void mm$init(CallbackInfo ci) {
        dataWatcher.addObject(Wrought.POSE, 0);
        // The axe and shoulders can stay on screen after the collision box leaves the camera frustum.
        ignoreFrustumCheck = true;
    }

    // The old onUpdate runs a second attack selector outside its AI tasks.
    // Keep the MowzieEntity tick, including its animation and death clocks.
    @Inject(method = { "onUpdate", "func_70071_h_" }, at = @At("HEAD"), cancellable = true)
    private void mm$tick(CallbackInfo ci) {
        super.onUpdate();
        EntityWroughtnaut mob = (EntityWroughtnaut) (Object) this;
        mm$previous = mob.walkAnim.getTimer();
        Wrought.tick(mob);
        if (mm$loot && isDead && deathTime >= getDeathAnimation().getDuration() - 20) {
            mm$loot = false;
            dropItem(ItemHandler.INSTANCE.wrought_axe, 1);
            dropItem(ItemHandler.INSTANCE.wrought_helmet, 1);
        }
        if (worldObj.isRemote && getAnimation() == EntityWroughtnaut.VERTICAL_ATTACK_ANIMATION
            && getAnimationTick() == 29) doVerticalAttackHitFX();
        if (isEntityAlive()) repelEntities(1.7F, 4, 1.7F, 1.7F);
        ci.cancel();
    }

    @Inject(method = { "attackEntityFrom", "func_70097_a" }, at = @At("RETURN"))
    private void mm$hit(DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        if (!worldObj.isRemote && cir.getReturnValueZ()) Wrought.hurt((EntityWroughtnaut) (Object) this);
    }

    @Inject(method = { "writeEntityToNBT", "func_70014_b" }, at = @At("RETURN"))
    private void mm$save(NBTTagCompound nbt, CallbackInfo ci) {
        nbt.setBoolean("alwaysActive", mm$always);
        nbt.setBoolean("MMPendingGear", mm$loot);
        nbt.setBoolean("active", ((EntityWroughtnaut) (Object) this).isActive());
    }

    @Inject(method = { "readEntityFromNBT", "func_70037_a" }, at = @At("RETURN"))
    private void mm$load(NBTTagCompound nbt, CallbackInfo ci) {
        mm$always = nbt.getBoolean("alwaysActive");
        mm$loot = nbt.getBoolean("MMPendingGear");
        EntityWroughtnaut mob = (EntityWroughtnaut) (Object) this;
        mob.setActive(mm$always || nbt.getBoolean("active"));
        if (!nbt.hasKey("restPosX")) mob.onSpawn();
    }
}
