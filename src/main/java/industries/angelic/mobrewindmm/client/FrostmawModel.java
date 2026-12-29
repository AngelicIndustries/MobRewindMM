package industries.angelic.mobrewindmm.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.client.ModelRig.Bone;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw.Action;
import industries.angelic.mobrewindmm.common.item.MMItems;

final class FrostmawModel extends ModelBase {

    private static final float HALF_PI = (float) Math.PI / 2;
    private final ModelRig rig;
    private final Bone head, chest, waist, root, handCrystal;
    private final Side left, right;

    FrostmawModel() {
        textureWidth = 512;
        textureHeight = 256;
        rig = new ModelRig(this, ModelRig.Source.FROSTMAW);
        root = rig.bone("root");
        head = rig.bone("headJoint");
        chest = rig.bone("chest");
        waist = rig.bone("waist");
        handCrystal = rig.bone("iceCrystalHand");
        left = new Side("Left", "left", 1);
        right = new Side("Right", "right", -1);
    }

    private static float cos(float t) {
        return MathHelper.cos(t);
    }

    private final class Side {

        final int sign;
        final Bone hip, thigh, shin, foot, arm, elbow, forearm, hand, thumb, fingers, knuckles, lid;

        Side(String name, String lower, int direction) {
            sign = direction;
            hip = rig.bone("leg" + name + "Joint");
            thigh = rig.bone("leg" + name + "1");
            shin = rig.bone("leg" + name + "2");
            foot = rig.bone(lower + "Foot");
            arm = rig.bone("arm" + name + "Joint");
            elbow = rig.bone("arm" + name + "Joint2");
            forearm = rig.bone("arm" + name + "2");
            hand = rig.bone(lower + "Hand");
            thumb = rig.bone(lower + "Thumb");
            fingers = rig.bone(lower + "Fingers");
            knuckles = rig.bone(lower + "FingersJoint");
            lid = rig.bone("eyeLid" + name);
        }

        void grip(float amount, boolean closed) {
            lid.showModel = closed;
            hand.stretch(1.001F, 1.001F, 1.001F);
            knuckles.stretch(1.002F, 1.002F, 1.002F);
            fingers.rotateAngleX -= amount * HALF_PI;
            knuckles.rotateAngleX -= amount * HALF_PI;
            thumb.rotateAngleY -= sign * amount * Math.PI;
            thumb.rotateAngleZ -= sign * amount * 0.7F;
            thumb.rotationPointZ -= amount * 6;
        }

        void breathe(float pulse) {
            arm.rotateAngleX -= 0.05F * pulse;
            hip.rotateAngleX -= 0.05F * pulse;
            elbow.rotateAngleX -= 0.07F * pulse;
            hand.rotateAngleX += 0.07F * pulse;
            arm.rotationPointZ += 1.8F * pulse;
            arm.rotationPointY -= 0.4F * pulse;
        }

        void stride(float phase, float amount, float upright, float pitch, float roll, float shoulderRoll) {
            float ground = (1 - upright) * amount, stand = upright * amount;
            float stride = 0.8F * ground + stand;
            float front = 0.88F * ground;
            float reach = phase + HALF_PI;
            hip.rotateAngleX -= pitch;
            thigh.rotateAngleZ -= roll;
            thigh.rotateAngleY += 0.2F * stride * cos(phase) + sign * 0.6F * amount;
            thigh.rotateAngleX += sign * 0.7F * stride * cos(phase) + 0.4F * amount;
            shin.rotateAngleX += sign * 0.6F * stride * cos(phase - 1.8F) + 0.2F * amount;
            foot.rotateAngleX += 0.4F * stride * (1 + sign * cos(phase - 1.5F));
            arm.rotateAngleZ += shoulderRoll;
            arm.rotateAngleX += sign * (0.22F * stand - 0.4F * front) * cos(reach) + 0.7F * front
                + 0.4F * stand
                - (pitch - stand * (0.05F * cos(2 * phase - 1) + 0.1F));
            elbow.rotateAngleX -= sign * (0.4F * front + 0.22F * stand) * cos(reach + 2) + 0.6F * (front + stand);
            forearm.rotateAngleY -= front * (0.3F * cos(reach) + sign * 0.4F);
            hand.rotateAngleX += sign * (0.5F * front - 0.22F * stand) * cos(reach + 1.5F)
                + 0.05F * (sign * front - stand);
        }

        void support(float rear, float otherRear, float front, float otherFront, float tilt) {
            float lift = Math.max(0, otherRear - rear) * 0.6F;
            hip.rotateAngleX -= tilt;
            thigh.rotationPointY += 8 * Math.max(0, rear - otherRear);
            thigh.rotateAngleX -= lift;
            shin.rotateAngleX += lift;
            float reach = Math.max(0, otherFront - front) * 0.65F;
            arm.rotationPointY += 8 * Math.max(0, front - otherFront);
            arm.rotateAngleX += reach - tilt;
            elbow.rotateAngleX -= reach;
        }
    }

    // Four ground samples, back pair first. Interpolate cached heights once per render.
    private void terrain(EntityFrostmaw mob, float partial) {
        if (mob.feet == null) mob.feet = new float[9];
        float[] feet = mob.feet;
        if (feet[8] != mob.ticksExisted) {
            feet[8] = mob.ticksExisted;
            double yaw = Math.toRadians(mob.renderYawOffset);
            for (int i = 0; i < 4; i++) {
                float side = (i < 2 ? 1.5F : 2) * (i % 2 == 0 ? 1 : -1), forward = i < 2 ? -1 : 1;
                int x = MathHelper.floor_double(mob.posX + Math.cos(yaw) * side - Math.sin(yaw) * forward);
                int z = MathHelper.floor_double(mob.posZ + Math.sin(yaw) * side + Math.cos(yaw) * forward);
                int y = MathHelper.floor_double(mob.posY + 0.001);
                Block block = mob.worldObj.getBlock(x, y, z);
                AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(mob.worldObj, x, y, z);
                if (box == null) box = mob.worldObj.getBlock(x, y - 1, z)
                    .getCollisionBoundingBoxFromPool(mob.worldObj, x, y - 1, z);
                float distance = (float) (mob.posY - (box == null ? y - 1 : box.maxY));
                feet[i + 4] = feet[i];
                if (mob.onGround && feet[i] <= distance) feet[i] = Math.min(distance, feet[i] + 0.3F);
                else if (feet[i] > 0) feet[i] = Math.max(distance, feet[i] - 0.4F);
            }
        }
        float a = height(feet, 0, partial), b = height(feet, 1, partial), c = height(feet, 2, partial),
            d = height(feet, 3, partial);
        if (Math.max(Math.max(a, b), Math.max(c, d)) <= 0) return;
        float tilt = (float) Math.atan2(c + d - a - b, 4);
        waist.rotationPointY += 8 * (a + b);
        waist.rotateAngleX += tilt;
        head.rotateAngleX -= tilt;
        left.support(a, b, c, d, tilt);
        right.support(b, a, d, c, tilt);
    }

    private static float height(float[] feet, int i, float t) {
        return feet[i + 4] + t * (feet[i] - feet[i + 4]);
    }

    private void locomotion(float swing, float amount, float yaw, float pitch, float age, Action action) {
        float upright = rig.bone("standUpController").rotationPointX;
        float phase = swing * 0.25F;
        float stand = amount * upright, ground = amount - stand;
        yaw = MathHelper.clamp_float(yaw, -50, 50);
        if (action == Action.ROAR && age > 0) {
            yaw /= age;
            pitch /= age;
        }
        head.rotateAngleX += Math.toRadians(pitch);
        head.rotateAngleY += Math.toRadians(yaw) * (1 - upright);
        head.rotateAngleZ += Math.toRadians(yaw) * upright;
        float twist = 0.16F * ground * cos(phase);
        float roll = 0.18F * ground * cos(phase + 1);
        float reach = phase + HALF_PI;
        float turn = 0.264F * ground * cos(reach);
        float shoulders = 0.088F * ground * cos(reach + 1);
        float lean = 0.2F * stand * cos(phase - 1);
        float bend = ground * (0.144F * cos(phase * 2 + HALF_PI) + 0.08F) + stand * (0.05F * cos(phase * 2 - 1) + 0.1F);
        root.rotateAngleZ -= 0.1F * stand * cos(phase - 0.7F);
        waist.rotationPointY += 3 * (1.2F * ground + stand) * (MathHelper.sin(2 * phase) - 1);
        waist.rotateAngleX += bend;
        waist.rotateAngleY -= twist;
        waist.rotateAngleZ += roll;
        chest.rotateAngleX += 0.05F * stand * (cos(phase * 2 - 2) + 1);
        chest.rotateAngleY += turn;
        chest.rotateAngleZ += lean - roll - shoulders;
        head.rotateAngleX -= ground * (0.144F * cos(phase * 2 + HALF_PI + 0.4F) + 0.08F)
            + stand * 0.1F * (cos(2 * phase - 2) - 1);
        head.rotateAngleY += twist - turn;
        head.rotateAngleZ += shoulders - lean;
        left.stride(phase, amount, upright, bend, roll, shoulders);
        right.stride(phase, amount, upright, bend, roll, shoulders);
        if (action != Action.DIE) {
            float pulse = cos(age * 0.08F);
            waist.rotateAngleX += 0.05F * pulse;
            head.rotateAngleX -= 0.05F * cos(age * 0.08F + 0.8F);
            left.breathe(pulse);
            right.breathe(pulse);
        }
    }

    private void swipe(EntityFrostmaw mob, int t) {
        boolean twice = mob.action() == Action.SWIPE_TWICE;
        if (t > (twice ? 25 : 14)) return;
        boolean first = t <= 15;
        float p = rig.bone("swingOffsetController").rotationPointX;
        float arc = 0.0817F * p * (7 - p);
        float dip = arc * (twice && first ? 0.3F : 0.1F);
        waist.rotateAngleX += dip;
        left.hip.rotateAngleX -= dip;
        right.hip.rotateAngleX -= dip;
        if (twice && first) head.rotateAngleX -= dip;
        Side support = mob.left() == first ? left : right;
        Side swing = support == left ? right : left;
        support.arm.rotateAngleX -= 0.2F * arc;
        support.arm.rotationPointY -= 6 * arc;
        swing.arm.rotateAngleX += 0.4F * arc;
        swing.forearm.rotateAngleX -= 0.2F * arc;
        swing.forearm.rotateAngleY -= swing.sign * arc;
    }

    private void sleep(float age) {
        // The first wake pose is also the curled resting pose.
        rig.clip("ACTIVATE")
            .apply(0);
        float pulse = 0.05F * cos(age * 0.05F);
        float scale = 1.05F + pulse;
        chest.stretch(scale, scale, scale);
        Bone hair = rig.bone("backHair");
        hair.stretch(scale, scale, scale);
        hair.rotationPointZ -= pulse * 20;
        head.rotateAngleX += 0.04F * cos(age * 0.05F - 1);
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float unit) {
        EntityFrostmaw mob = (EntityFrostmaw) entity;
        float partial = age - mob.ticksExisted;
        Action action = mob.action();
        rig.reset();
        rig.bone("headHair")
            .stretch(0.999F, 1, 1);
        boolean waking = action == Action.ACTIVATE || action == Action.ACTIVATE_NO_CRYSTAL;
        if (mob.awake() && !waking) terrain(mob, partial);
        boolean swipe = action == Action.SWIPE || action == Action.SWIPE_TWICE;
        String clip = swipe && !mob.left() ? action.name() + "_OTHER" : action.name();
        float time = AnimationClock.sample(mob, clip, action == Action.NONE ? -1 : mob.frame(), partial);
        if (action != Action.NONE) rig.clip(clip)
            .apply(time);
        if (swipe) swipe(mob, (int) time);
        waist.rotationPointZ += 10;
        if (!mob.awake() && !waking) sleep(age);
        else if (!waking && action != Action.DEACTIVATE) locomotion(swing, amount, yaw, pitch, age, action);
        boolean shut = !mob.awake() || action == Action.DIE && time >= 51;
        Bone grip = rig.bone("handController"), roar = rig.bone("roarController"), jaw = rig.bone("jawJoint");
        left.grip(grip.rotationPointX, shut);
        right.grip(grip.rotationPointY, shut);
        jaw.rotateAngleX += 0.08F * roar.rotationPointX * cos(2 * age);
        rig.bone("headBack")
            .stretch(1, 1 - roar.rotationPointY, 1);
        rig.bone("iceCrystalJoint").rotateAngleX = 0.9F - head.rotateAngleX
            - chest.rotateAngleX
            - waist.rotateAngleX
            - root.rotateAngleX;
        Bone crystal = rig.bone("iceCrystal");
        crystal.showModel = mob.crystal() && (action != Action.ACTIVATE || time >= 29);
        crystal.rotationPointY += 2 * cos(0.15F * age) + 5 - 6 * (1 - Math.min(1, jaw.rotateAngleX - jaw.rx));
        if (action == Action.ICE_BALL || action == Action.ICE_BREATH) crystal.rotateAngleY += age;
        crystal.stretch(2, 2, 2);
        crystal.rotateAngleZ += Math.PI;
        handCrystal.showModel = mob.crystal() && !mob.awake();
        handCrystal.rotationPointY += 1 - 1.7F * cos(0.1F * age);
        handCrystal.rotateAngleY -= 0.05F * age;
        handCrystal.rotateAngleZ += Math.PI;
        Bone mouth = rig.bone("mouthSocket");
        mouth.setRotationPoint(0, 16, -20);
        ModelSpace space = new ModelSpace(mob, partial);
        mob.mouth = space.socket(mouth);
        mob.leftHand = space.socket(rig.bone("leftHandSocket"));
        mob.rightHand = space.socket(rig.bone("rightHandSocket"));
        root.render(unit);
        handCrystal.render(unit);
    }

    void crystals() {
        item(handCrystal);
        item(rig.bone("iceCrystal"));
    }

    private void socket(Bone bone) {
        if (bone.parent != null) socket(bone.parent);
        bone.postRender(0.0625F);
        GL11.glScalef(bone.sx, bone.sy, bone.sz);
    }

    private void item(Bone bone) {
        if (!bone.showModel) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT);
        try {
            socket(bone);
            // The generated item's ground transform raises the center two pixels.
            GL11.glTranslatef(0, 0.125F, 0);
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(-0.5F, -0.5F, 0.03125F);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            IIcon icon = MMItems.ICE_CRYSTAL.getIconFromDamage(0);
            ItemRenderer.renderItemIn2D(
                Tessellator.instance,
                icon.getMaxU(),
                icon.getMinV(),
                icon.getMinU(),
                icon.getMaxV(),
                icon.getIconWidth(),
                icon.getIconHeight(),
                0.0625F);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
