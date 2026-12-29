package industries.angelic.mobrewindmm.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;

final class GrottolModel extends ModelBase {

    private final ModelRig rig;
    private final ModelRenderer body, head, controller;
    private final Limb[] legs = new Limb[6];
    private final Limb[] claws = new Limb[2];

    GrottolModel() {
        textureWidth = textureHeight = 64;
        rig = new ModelRig(this, ModelRig.Source.GROTTOL);
        body = rig.bone("body");
        head = rig.bone("head");
        controller = rig.bone("dieAnimController");
        for (int side = 0; side < 2; side++) {
            String name = side == 0 ? "Left" : "Right";
            int sign = side == 0 ? 1 : -1;
            claws[side] = new Limb(rig, "claw" + name, "claw" + name, sign, 0);
            for (int i = 1; i <= 3; i++) {
                legs[side * 3 + i - 1] = new Limb(rig, "leg" + i + name, "foot" + i + name, sign, i);
            }
        }
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        EntityGrottol mob = (EntityGrottol) entity;
        float partial = age - mob.ticksExisted;
        rig.reset();
        if (mob.deathTime > 0 || mob.getHealth() <= 0) {
            rig.clip("DIE")
                .apply(mob.deathTime + partial);
            struggle(age);
        } else if (mob.action() != 0) {
            int action = mob.action();
            String clip = action > 0 ? "BURROW" : "IDLE";
            int elapsed = action > 0 ? EntityGrottol.DIG_TICKS - action : EntityGrottol.IDLE_TICKS + action;
            rig.clip(clip)
                .apply(AnimationClock.sample(mob, clip, elapsed, partial));
        } else AnimationClock.reset(mob);

        head.rotateAngleX += (float) Math.toRadians(pitch);
        head.rotateAngleY += (float) Math.toRadians(MathHelper.clamp_float(yaw, -30, 30));
        // The modern renderer stops applying the walk cycle to passengers and dying mobs.
        if (mob.isEntityAlive() && mob.ridingEntity == null) {
            for (Limb leg : legs) leg.walk(swing * 1.5F, Math.min(amount, 0.5F));
        }
        body.render(scale);
    }

    private void struggle(float age) {
        // The two channels are independent. X drives the flip arc, Y the fading leg motion.
        float flip = controller.rotationPointX;
        float strength = controller.rotationPointY * 0.5F;
        body.rotationPointY -= 72 * flip * (1 - flip);
        body.rotateAngleZ -= MathHelper.cos(age) * strength * 0.2F;
        body.rotationPointX -= (float) (Math.cos(age) * strength);
        for (Limb leg : legs) {
            float phase = age + leg.phase;
            leg.upper.rotateAngleZ += leg.sign * 0.9F - strength * 0.5F * MathHelper.cos(phase);
            leg.lower.rotateAngleZ -= leg.sign * 0.4F + strength * 0.8F * MathHelper.cos(phase + 0.5F);
            leg.tip.rotateAngleZ += strength * 0.5F * MathHelper.cos(phase + 1) - leg.sign * 0.1F;
        }
        for (Limb arm : claws) {
            arm.upper.rotateAngleZ += arm.sign * 0.3F - strength * 0.5F * MathHelper.cos(age);
            arm.lower.rotateAngleZ -= strength * 0.5F * MathHelper.cos(age + 0.5F);
        }
    }

    private static final class Limb {

        final ModelRenderer joint, upper, lower, tip;
        final float sign, phase;

        Limb(ModelRig rig, String base, String end, int side, int row) {
            joint = rig.bone(base + "Joint");
            upper = rig.bone(base + "Upper");
            lower = rig.bone(base + "Lower");
            tip = rig.bone(end);
            sign = side;
            phase = row * 1.57F;
        }

        void walk(float angle, float stride) {
            float lift = MathHelper.cos(angle + phase);
            joint.rotateAngleY += (0.6F * MathHelper.cos(angle + (phase - 1.57F)) + sign * 0.1F) * stride;
            upper.rotateAngleZ -= (0.25F * lift + sign * 0.2F) * stride;
            lower.rotateAngleZ -= 0.4F * lift * stride;
            tip.rotateAngleZ += 0.65F * lift * stride;
        }
    }
}
