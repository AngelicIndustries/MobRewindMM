package industries.angelic.mobrewindmm.client;

import static java.lang.Math.cos;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ModelPose;

import industries.angelic.mobrewindmm.common.entity.EntityElokosa;

/** The walk clip supplies the stance. Foot travel is driven by distance, independent of clip time. */
final class ElokosaGait {

    private final java.util.Map<String, BoneSnapshot> bones;
    private final double weight;
    private final boolean night, run;
    private final double cycle, step;

    private ElokosaGait(ModelPose pose, boolean night, boolean run, float swing, double weight) {
        this.bones = pose.bones();
        this.weight = weight;
        this.night = night;
        this.run = run;
        cycle = swing * .65 * (run ? (night ? .95 : 1) : (night ? 2.1 : 2.7));
        step = run ? cycle : cycle / 2;
    }

    static void apply(EntityElokosa mob, ModelPose pose, float swing, float amount, float partial) {
        float influence = pose.get("locomotionAnimController")
            .map(b -> Math.abs(b.getTranslateX()))
            .orElse(0F);
        if (influence == 0 || amount <= 0) return;
        double strength = influence * Math.min(.7, 2 * amount);
        double run = mob.prevRunBlend + (mob.runBlend - mob.prevRunBlend) * partial;
        if (run < 1) new ElokosaGait(pose, mob.night(), false, swing, strength * (1 - run)).stride();
        if (run > 0) new ElokosaGait(pose, mob.night(), true, swing, strength * run).stride();
    }

    private void stride() {
        double lift = run ? (night ? 1 : 1.15) : (night ? 1.1 : 1.3);
        String suffix = night ? "" : "_day";
        double bounce = run ? (night ? 4 : 2.7) * cos(cycle) + 4 : .3 * cos(cycle) + .2;
        shift("CoM" + suffix, lift * bounce, run && night ? 2 * cos(cycle + 1.9) : 0);
        if (run) {
            turn("stomach" + suffix, -.3 * lift * cos(cycle + 1.5) - (night ? .3 : .5), 0, 0);
            if (night) {
                turn("upperBody", .15 - .4 * cos(cycle - .4), 0, 0);
                turn("headJoint", .15 + .4 * cos(cycle + .185), 0, .16 * cos(cycle + .185));
                shift("headJoint", 2 * cos(cycle + 1), -cos(cycle + 1.9));
            } else turn("headJoint_day", lift * (.45 - .4 * cos(cycle - .8)), 0, 0);
        } else {
            double sway = lift * cos(step - .8), press = lift * pulse(cycle - 1.5, 3);
            turn("CoM" + suffix, -(night ? .12 : .15) * press - (night ? .075 : .175) * lift, -.2 * sway, 0);
            turn("stomach" + suffix, -.1 * lift, 0, 0);
            turn(night ? "upperBody" : "stomach_day", 0, .3 * sway, .3 * sway);
            turn("headJoint" + suffix, (night ? .1 : .4) * lift + .15 * press, -(night ? .2 : .1) * sway, 0);
            if (night) turn("legs", .15 * press, 0, 0);
        }
        if (!night) {
            for (int i = 0; i < 3; i++) {
                double tail = run ? (i == 0 ? .3 : .2) * cos(cycle + .9 - i)
                    : -(i == 0 ? .2 : .13) * cos(cycle + 3.46 - i * .5);
                turn("tail" + (i + 1) + "_day", tail * lift, 0, 0);
            }
        }
        for (int side = 0; side < 2; side++) {
            double foot = step + side * (run ? .7 : Math.PI);
            double hand = step + (run ? (side == 1 ? 1.3 : night ? 0 : .4) : side * Math.PI);
            if (night) upright(side == 1, foot, hand);
            else quadruped(side == 1, foot, hand);
        }
    }

    private void upright(boolean right, double foot, double hand) {
        String prefix = right ? "right" : "left";
        double amp = run ? 1 : .9;
        double hip = foot + (run ? .9 : 1.5);
        double knee = .7 * cos(hip + (run ? 1.2 : 2.2));
        turn(
            prefix + "Thigh",
            amp * ((run ? -1.1 : -.8) * cos(hip) + (run ? -.1 : .1)),
            run ? 0 : .135 * cos(foot - .8),
            run ? 0 : .315 * cos(foot));
        turn(prefix + "Calf", amp * (knee + .2), 0, 0);
        turn(prefix + "Foot", -amp * (knee + .8), 0, 0);
        turn(
            prefix + "Toes",
            amp * (1.7 * cos(hip + (run ? 1.7 : 2.5)) - 1 + (run ? 0 : .3 - pulse(foot - 2, 4))),
            0,
            0);
        if (!run) {
            shift(prefix + "Thigh", 1.1 * (1 - .8 * cos(foot + 3) - pulse(foot - 1.5, 3)), -1.1 * pulse(foot - 1.5, 3));
            shift(prefix + "Arm", -3.3 * pulse(hand + 2, 3), 0);
        }
        double raise = run ? (right ? .5 : -.5) : .165 * pulse(cycle - 1.5, 3) + (right ? .9 : 0);
        turn(prefix + "Arm", raise - .5 * amp * cos(hand - .8), 0, .4 * amp * cos(hand + .52));
        turn(
            prefix + "ForeArm",
            amp * ((!run && right ? -.25 : -.5) * cos(hand - 1.65) - (right ? .87 : 0)),
            0,
            .9 * amp * cos(hand - 1.65));
        turn(
            prefix + "Hand",
            -.8 * amp * cos(hand + 3) + (!run && right ? .1 : -.1) + (run ? 0 : amp * (.3 - .9 * pulse(hand + 1, 2.5))),
            0,
            0);
    }

    private void quadruped(boolean right, double foot, double hand) {
        String side = right ? "R" : "L";
        if (run) {
            turn("Leg" + side + "_Joint_day", 1.8 * (-1.1 * cos(foot + 1.3) - .1), 0, 0);
            shift("Leg" + side + "_day", -1.15 * cos(foot + 1.8), 0);
            shift("UpperArm" + side + "_day", -1.725 * pulse(right ? cycle + .5 : hand, 4), 0);
            shift("Arm" + side + "_Joint_day", 1.725 * pulse(right ? cycle - 1 : hand + 2.5, 4), 0);
            turn("Arm" + side + "_Joint_day", (right ? 1 : 1.4) - 1.26 * cos(hand - .8), 0, 0);
            turn(
                "LowerArm" + side + "_day",
                .9 * cos(hand - 1.65) - (right ? .87 : 1.1) + (right ? .9 * pulse(cycle + 2.3415928, 3) : 0),
                0,
                0);
            turn("Hand" + side + "_day", -(right ? 1.44 : 1.8) * cos(hand + 4.5) - (right ? .8 : .7), 0, 0);
        } else {
            double reach = cos(hand - .8);
            turn("Leg" + side + "_day", 1.3 * (.1 - .8 * cos(foot + 1.5)), 0, 0);
            shift(
                "Leg" + side + "_day",
                1.3 * (-.8 * cos(foot + 3) - .2 - 2 * pulse(foot - 1.7, 5)),
                -1.3 * pulse(foot - (right ? 1.5 : 1.57), 3));
            shift("UpperArm" + side + "_day", 1.3 * reach, 0);
            turn("UpperArm" + side + "_day", 1.3 * (.15 * pulse(cycle - 1.5, 3) - .5 * reach - .1), 0, 0);
            turn("LowerArm" + side + "_day", -.52 * reach, 0, 0);
            turn(
                "Hand" + side + "_day",
                1.3 * (.2 - cos(hand - 2.37) + 1.7 * pulse(hand - 3.3, 10) + 1.1 * pulse(hand - .8, 8)),
                0,
                0);
        }
    }

    private static double pulse(double angle, double exponent) {
        return Math.pow(.5 + .5 * cos(angle), exponent);
    }

    private void turn(String name, double x, double y, double z) {
        BoneSnapshot bone = bones.get(name);
        if (bone != null) bone.setRotation(
            bone.getRotX() + (float) (x * weight),
            bone.getRotY() + (float) (y * weight),
            bone.getRotZ() + (float) (z * weight));
    }

    private void shift(String name, double y, double z) {
        BoneSnapshot bone = bones.get(name);
        if (bone != null) bone.setTranslation(
            bone.getTranslateX(),
            bone.getTranslateY() + (float) (y * weight),
            bone.getTranslateZ() + (float) (z * weight));
    }
}
