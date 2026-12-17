package industries.angelic.mobrewindmm.client;

import net.minecraft.util.MathHelper;

import industries.angelic.mobrewindmm.client.ModelRig.Bone;

/** The two sides share the same fan geometry but have independent fold controls. */
final class NagaWings {

    private static final float OPEN = (float) Math.toRadians(35);
    private static final int[] WIDTH = { 53, 50, 43, 31, -4, 4 };
    private final int side;
    final Bone shoulder;
    private final Bone mount, arm, forearm, elbow, wrist, hand, back, underside;
    private final Bone[] ribs = new Bone[4], web = new Bone[6], reverse = new Bone[6];

    NagaWings(ModelRig rig, boolean right) {
        side = right ? 1 : -1;
        String suffix = right ? "_R" : "_L";
        mount = rig.bone(right ? "shoulderRJoint" : "shoulderLJoint");
        shoulder = rig.bone("shoulder1" + suffix);
        arm = rig.bone("upperArm" + suffix);
        forearm = rig.bone("lowerArm" + suffix);
        elbow = rig.bone("lowerArmJoint" + suffix);
        wrist = rig.bone("handJoint" + suffix);
        hand = rig.bone("hand" + suffix);
        back = rig.bone("backWing" + suffix);
        underside = rig.bone("backWing" + suffix + "Reversed");
        for (int i = 0; i < web.length; i++) {
            String key = "wingWebbing" + (i + 1) + suffix;
            web[i] = rig.bone(key);
            reverse[i] = rig.bone(key + "Reversed");
            if (i < ribs.length) ribs[i] = rig.bone("wingFrame" + (i + 1) + suffix);
        }
    }

    static void underside(Bone bone, int x) {
        bone.rotateAngleX = bone.rotateAngleY = (float) Math.PI;
        bone.rotateAngleZ = 0;
        bone.rotationPointX = x;
    }

    void reset() {
        back.rotationPointX -= 2 * side;
        wrist.rotationPointY += 0.01F;
        underside(underside, -30 * side);
        for (int i = 0; i < web.length; i++) underside(reverse[i], -side * WIDTH[i]);
    }

    void beat(float phase, float strength, boolean hover) {
        float amplitude = side * strength;
        shoulder.rotateAngleZ += amplitude * MathHelper.cos(phase) - (hover ? side * 0.05F : 0);
        elbow.rotateAngleZ += 0.7F * amplitude * MathHelper.cos(phase - 0.6F);
        wrist.rotateAngleZ += 0.6F * amplitude * MathHelper.cos(phase - 1.2F);
        back.rotateAngleZ += amplitude * (hover ? 0.8F * MathHelper.cos(phase - 1.5F) : MathHelper.cos(phase - 0.5F))
            - side * 0.2F;
    }

    void fold(float amount, float pitch) {
        mount.rotateAngleX -= pitch;
        float angle = side * amount;
        shoulder.rotateAngleY += 0.8F * angle;
        arm.rotateAngleY += 0.3F * angle;
        forearm.rotateAngleY -= 2.7F * angle;
        hand.rotateAngleY += 1.8F * angle;
        for (int i = 0; i < ribs.length; i++) ribs[i].rotateAngleY += (0.8F - i * 0.5F) * angle;
    }

    // Each membrane bisects the gap between the ribs that support it. Keeping its
    // underside in the same transform prevents the two surfaces separating on a dive.
    void tension(float leftShoulder) {
        for (Bone strip : web) strip.scaleChildren = true;
        for (int i = 0; i < 3; i++) {
            float gap = ribs[i + 1].rotateAngleY - ribs[i].rotateAngleY;
            float width = 0.2F + 0.8F * side * gap / OPEN;
            web[i].rotateAngleY += (gap - side * OPEN) / 2;
            web[i].stretch(1 - 0.07F * width, 1, width);
        }
        float palm = 1 - 0.5F * side * hand.rotateAngleY;
        web[3].rotateAngleY += (3 * side * OPEN - ribs[3].rotateAngleY - hand.rotateAngleY) / 2;
        web[3].stretch(1 - 0.02F * palm, 1, palm);
        float bend = side * (shoulder.rotateAngleY - shoulder.ry);
        web[4].rotationPointX += 12 * arm.rotateAngleY / OPEN;
        web[4].stretch(2 - bend / 1.5F, 1, 0.915F - bend / 1.2F);
        web[5].rotationPointX += 14 * side * leftShoulder;
        web[5].stretch(1 + bend / 4, 1, 1 - bend / 1.6F);
        web[2].rotationPointY += 0.01F;
        web[3].rotationPointY -= 0.01F;
        web[4].rotationPointY += 0.01F;
    }
}
