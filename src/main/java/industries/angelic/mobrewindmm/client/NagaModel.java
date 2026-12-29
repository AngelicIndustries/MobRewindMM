package industries.angelic.mobrewindmm.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.client.ModelRig.Bone;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.entity.EntityNaga.Action;
import industries.angelic.mobrewindmm.common.entity.EntityNaga.Flight;

final class NagaModel extends ModelBase {

    private final ModelRig rig;
    private final Bone root, body, neck, head, fold;
    private final Bone[] tail;
    private final NagaWings left, right;
    private final Map<EntityNaga, NagaTail> motion = new WeakHashMap<>();

    NagaModel() {
        textureWidth = textureHeight = 256;
        rig = new ModelRig(this, ModelRig.Source.NAGA);
        root = rig.bone("root");
        body = rig.bone("body");
        neck = rig.bone("neck");
        head = rig.bone("headJoint");
        fold = rig.bone("wingFolder");
        tail = new Bone[] { rig.bone("tail1"), rig.bone("tail2"), rig.bone("tail3"), rig.bone("tail4"),
            rig.bone("tail5"), rig.bone("tailEnd") };
        left = new NagaWings(rig, false);
        right = new NagaWings(rig, true);
    }

    private void spike(String name, float width, float y, float z) {
        Bone joint = rig.bone(name);
        joint.scaleChildren = true;
        joint.stretch(width, 1, 1);
        joint.rotationPointY += y;
        joint.rotationPointZ += z;
    }

    private void prepare() {
        rig.reset();
        left.reset();
        right.reset();
        root.rotationPointY += 22;
        rig.bone("teethLower")
            .stretch(1.01F, 1.01F, 1.01F);
        spike("spike2joint", 0.99F, 0.28F, -0.15F);
        spike("spike3joint", 0.99F, 0.28F, -0.15F);
        spike("spike4joint", 0.993F, 0.35F, 0.7F);
        spike("spike5joint", 1.02F, 0.15F, -0.42F);
        rig.bone("spike3Bottom")
            .stretch(1, 1.8F, 1);
        tail[0].stretch(1.03F, 1, 1);
        NagaWings.underside(rig.bone("tailFinReversed"), 20);
        rig.bone("tailFin").rotationPointY -= 0.1F;
        Bone reverse = rig.bone("backFin1Reversed");
        reverse.rotateAngleY = (float) Math.PI;
        reverse.rotationPointZ = 20;
    }

    private void fin(String front, String back, float offset, float length) {
        Bone bone = rig.bone(front);
        bone.stretch(1, 1, length);
        bone.scaleChildren = true;
        bone.rotationPointX += offset;
        rig.bone(back).rotationPointX -= 2 * offset;
    }

    private float beat(float phase, float strength, boolean hover) {
        float cycle = 0.5F + 0.5F * (float) Math.cos(phase + 1.4);
        float amount = strength * (0.9F * cycle + 0.05F);
        fold.rotationPointX += amount;
        fold.rotationPointY += amount;
        left.beat(phase, strength, hover);
        right.beat(phase, strength, hover);
        return cycle;
    }

    private void inflate() {
        Bone control = rig.bone("scaler");
        float breath = control.rotationPointX;
        body.stretch(1 + breath, 1 + 2 * breath, 1 + breath);
        double wave = Math.PI * control.rotationPointY;
        float throat = 0.6F * (float) Math.pow(Math.max(0, Math.sin(wave + 0.4)), 3);
        float snout = 0.5F * (float) Math.pow(Math.max(0, Math.sin(wave - 0.4)), 3);
        neck.stretch(1 + throat, 1 + 1.5F * throat, 1 + throat);
        neck.rotationPointY += 6 * throat;
        head.scaleChildren = true;
        head.stretch(1 + snout, 1 + snout, 1 + snout);
        head.rotationPointY += 6 * (snout - throat);
        head.rotationPointZ -= 6 * snout;
    }

    private static float ramp(float value, float center, int speed) {
        return (float) (1 / (1 + Math.exp(speed * (center - value))));
    }

    private void dive(EntityNaga mob, float age, float partial, float time) {
        Bone control = rig.bone("swooper");
        float progress = control.rotationPointX, roll = control.rotationPointY;
        double turn = progress * 2 * Math.PI;
        float offset = (float) (10 * progress * (1 - Math.cos(turn) - progress));
        root.rotationPointX += 30 * Math.sin(turn);
        root.rotationPointZ -= offset;
        root.rotationPointY += offset;
        root.rotateAngleY += turn * progress;
        float gather = ramp(progress, 0.1F, 20), dive = ramp(progress, 0.15F, 20), pull = ramp(progress, 0.7F, 20),
            exit = ramp(progress, 0.95F, 50);
        fold.rotationPointX += 0.9F * gather - 0.4F * exit;
        fold.rotationPointY += 0.9F * gather - 0.8F * exit;
        right.shoulder.rotateAngleZ += gather - 0.6F * exit;
        left.shoulder.rotateAngleZ += 0.2F * exit - gather;
        left.shoulder.rotateAngleY += 0.2F * exit;
        body.rotateAngleX += dive - 1.5F * pull;
        body.rotateAngleZ += 0.6F * (pull - dive) + age % (2 * Math.PI) * roll;
        body.rotationPointX += 10 * exit;
        body.rotateAngleY += 0.2F * exit;
        aim(0.1F * exit, 1.1F * pull - 0.8F * ramp(progress, 0.25F, 20));
        for (int i = 0; i < 4; i++) tail[i].rotateAngleY -= 0.3F * exit;
        if (time >= 23) {
            double dx = mob.lastVX + (mob.motionX - mob.lastVX) * partial;
            double dy = mob.lastVY + (mob.motionY - mob.lastVY) * partial;
            double dz = mob.lastVZ + (mob.motionZ - mob.lastVZ) * partial;
            root.rotateAngleX -= roll * Math.atan2(dy, Math.hypot(dx, dz));
        }
    }

    private void aim(float yaw, float pitch) {
        neck.rotateAngleY += yaw;
        head.rotateAngleY += yaw;
        neck.rotateAngleX += pitch;
        head.rotateAngleX += pitch;
    }

    private void animate(EntityNaga mob, float age, float yaw, float pitch, float partial) {
        prepare();
        float hover = mob.oldHover + partial * (mob.hover() - mob.oldHover);
        float flap = mob.oldFlap + partial * (mob.flap() - mob.oldFlap);
        float strength = hover * flap;
        beat(age * 0.28F - 0.5F, strength, true);
        root.rotationPointY += 18 * strength * MathHelper.sin((age - 0.5F) * 0.28F);
        body.rotateAngleX -= 0.2F * hover;
        aim((float) Math.toRadians(yaw / 4), 0.2F * hover + (float) Math.toRadians(pitch / 4));
        Action action = mob.action();
        if (action == Action.NONE || action == Action.DODGE) AnimationClock.reset(mob);
        if (action == Action.NONE) {
            if (mob.flight() == Flight.FALLEN) rig.clip("GET_UP")
                .apply(0);
            if (mob.flight() == Flight.FALLING) rig.clip("HURT_TO_FALL")
                .apply(20);
        } else if (action != Action.DODGE) {
            float time = AnimationClock.sample(mob, action.name(), mob.frame(), partial);
            rig.clip(action.name())
                .apply(time);
            if (action == Action.SPIT) inflate();
            if (action == Action.SWOOP) dive(mob, age, partial, time);
        }
        double stroke = Math.PI * fold.rotateAngleX;
        float cycle = beat(
            (float) (2 * stroke - Math.PI / 2),
            1.1F * (1 - (float) Math.pow(Math.cos(stroke), 8)),
            false);
        float correction = 0;
        if (action != Action.DIE_AIR) {
            float glide = 1 - hover;
            float tilt = (float) Math.toRadians(-pitch);
            root.rotateAngleX += glide * tilt;
            correction = Math.min(tilt, 0) * glide * (1 - cycle);
            float tuck = MathHelper.clamp_float(tilt, 0.1F, 0.8F) * glide * (1 - flap) * cycle;
            fold.rotationPointX += tuck;
            fold.rotationPointY += tuck;
            body.rotateAngleZ -= 10 * glide * Math.toRadians(mob.oldBank + partial * (mob.bank() - mob.oldBank));
        }
        float open = Math.min(1, rig.bone("jaw").rotateAngleX);
        rig.bone("teethUpper")
            .stretch(1, 1, 0.5F + 0.5F * open);
        rig.bone("underHead")
            .stretch(1, 1, 1 - 0.2F * open);
        rig.bone("underHead").rotationPointZ += 1.2F * open;
        // A swoop or fall may have folded the wing already. Avoid rotating the same joints twice.
        right.fold(Math.max(fold.rotationPointX, mob.terrainFold(true, partial)), correction);
        left.fold(Math.max(fold.rotationPointY, mob.terrainFold(false, partial)), correction);
        right.tension();
        left.tension();
    }

    @Override
    public void render(Entity entity, float swing, float speed, float age, float yaw, float pitch, float unit) {
        EntityNaga mob = (EntityNaga) entity;
        float partial = age - mob.ticksExisted;
        animate(mob, age, yaw, pitch, partial);
        NagaTail.Space space = new NagaTail.Space(mob, partial);
        mob.mouth = space.socket(rig.bone("mouthSocket"));
        motion.computeIfAbsent(mob, key -> new NagaTail())
            .pose(mob, space, tail, partial, right.shoulder.rotateAngleZ);
        fin("backFin1", "backFin1Reversed", 0.003F, 1 - 0.5F * tail[0].rotateAngleX);
        fin("backFin2", "backFin2Reversed", 0.0015F, 1 - 0.2F * tail[1].rotateAngleX);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        try {
            GL11.glEnable(GL11.GL_CULL_FACE);
            // Tail joints now have absolute coordinates. Render each subtree exactly once.
            tail[0].isHidden = true;
            root.render(unit);
            for (int i = 0; i < tail.length - 1; i++) {
                tail[i].isHidden = false;
                tail[i + 1].isHidden = true;
                tail[i].render(unit);
            }
        } finally {
            for (Bone bone : tail) bone.isHidden = false;
            GL11.glPopAttrib();
        }
    }
}
