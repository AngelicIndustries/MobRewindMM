package industries.angelic.mobrewindmm.client;

import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.mobrewindmm.client.ModelRig.Bone;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;

/** Solve in world space so a change of heading does not rotate the entire tail at once. */
final class NagaTail {

    private static final int STEPS = 30;
    private static final double ORIGIN = 1.5078125;
    private final Joint[] joints = new Joint[6];
    private int lastTick = -1;
    private boolean raised;

    private static final class Joint {

        double x, y, z, vx, vy, vz, ax, ay, az;
        double yawSpeed, tiltSpeed, length, mass, spring;
        double heading, tilt;

        Joint(Vec3 rest, Vec3 parent, int index) {
            x = rest.xCoord;
            y = rest.yCoord;
            z = rest.zCoord;
            if (index > 0) {
                mass = 0.5 + 0.5 / (index + 1);
                length = rest.distanceTo(parent);
                spring = 0.5 / Math.sqrt(index);
            }
        }

        private static double wrap(double angle) {
            return Math.IEEEremainder(angle, 2 * Math.PI);
        }

        void bend(Joint parent, double floor) {
            double dx = x - parent.x, dy = y - parent.y, dz = z - parent.z;
            double h = Math.atan2(dz, dx);
            double t = Math.atan2(Math.hypot(dx, dz), dy);
            double inertia = mass * length * length * STEPS;
            double torque = (y < floor ? -0.5 : 0.5) * mass * length * Math.sin(t);
            yawSpeed = wrap(0.97 * (yawSpeed + spring * wrap(heading - h) / inertia));
            tiltSpeed = wrap(0.97 * (tiltSpeed + (spring * wrap(tilt - t) + torque) / inertia));
            h += yawSpeed / STEPS;
            t += tiltSpeed / STEPS;
            double horizontal = length * Math.sin(t);
            x = parent.x + horizontal * Math.cos(h);
            y = parent.y + length * Math.cos(t);
            z = parent.z + horizontal * Math.sin(h);
        }
    }

    /** Forward and inverse of the living renderer's origin and yaw, in model pixels. */
    static final class Space {

        private final double x, y, z, c, s;

        Space(EntityNaga mob, float fraction) {
            x = mob.lastTickPosX + (mob.posX - mob.lastTickPosX) * fraction;
            y = mob.lastTickPosY + (mob.posY - mob.lastTickPosY) * fraction + ORIGIN;
            z = mob.lastTickPosZ + (mob.posZ - mob.lastTickPosZ) * fraction;
            double angle = Math.toRadians(
                mob.prevRenderYawOffset
                    + fraction * MathHelper.wrapAngleTo180_float(mob.renderYawOffset - mob.prevRenderYawOffset));
            c = Math.cos(angle);
            s = Math.sin(angle);
        }

        Vec3 socket(Bone bone) {
            double a = 0, b = 0, d = 0;
            for (Bone node = bone; node != null; node = node.parent) {
                if (node.scaleChildren) {
                    a *= node.sx;
                    b *= node.sy;
                    d *= node.sz;
                }
                double u = Math.cos(node.rotateAngleX), v = Math.sin(node.rotateAngleX);
                double temp = b * u - d * v;
                d = b * v + d * u;
                b = temp;
                u = Math.cos(node.rotateAngleY);
                v = Math.sin(node.rotateAngleY);
                temp = a * u + d * v;
                d = d * u - a * v;
                a = temp;
                u = Math.cos(node.rotateAngleZ);
                v = Math.sin(node.rotateAngleZ);
                temp = a * u - b * v;
                b = a * v + b * u + node.rotationPointY;
                a = temp + node.rotationPointX;
                d += node.rotationPointZ;
            }
            return Vec3.createVectorHelper(x + (c * a + s * d) / 16, y - b / 16, z + (s * a - c * d) / 16);
        }

        void anchor(Bone bone) {
            Vec3 origin = socket(bone);
            double dx = origin.xCoord - x, dz = origin.zCoord - z;
            bone.setRotationPoint(
                (float) (16 * (dx * c + dz * s)),
                (float) (16 * (y - origin.yCoord)),
                (float) (16 * (dx * s - dz * c)));
        }

        void place(Bone bone, Joint point, float f) {
            double dx = point.x - x + f * (point.vx + 0.5 * f * point.ax);
            double dy = point.y - y + f * (point.vy + 0.5 * f * point.ay);
            double dz = point.z - z + f * (point.vz + 0.5 * f * point.az);
            bone.setRotationPoint(
                (float) (16 * (dx * c + dz * s)),
                (float) (-16 * dy),
                (float) (16 * (dx * s - dz * c)));
        }
    }

    private static boolean grounded(EntityNaga mob) {
        // Remote living entities in 1.7 can lose onGround while their position interpolates.
        return mob.onGround || mob.flight() == EntityNaga.Flight.FALLEN && !mob.isInWater()
            && !(mob.action() == EntityNaga.Action.GET_UP && mob.frame() >= 15);
    }

    private void advance(EntityNaga mob, Space space, Bone[] bones) {
        boolean reset = lastTick < 0 || mob.ticksExisted - lastTick > 1;
        lastTick = mob.ticksExisted;
        Vec3 previous = null;
        for (int i = 0; i < joints.length; i++) {
            Vec3 rest = space.socket(bones[i]);
            if (reset) joints[i] = new Joint(rest, previous, i);
            Joint joint = joints[i];
            double px = joint.x, py = joint.y, pz = joint.z;
            if (i == 0) {
                joint.x = rest.xCoord;
                joint.y = rest.yCoord;
                joint.z = rest.zCoord;
            } else {
                double dx = rest.xCoord - previous.xCoord, dz = rest.zCoord - previous.zCoord;
                joint.heading = Math.atan2(dz, dx);
                joint.tilt = Math.atan2(Math.hypot(dx, dz), rest.yCoord - previous.yCoord);
            }
            joint.ax = px + joint.vx;
            joint.ay = py + joint.vy;
            joint.az = pz + joint.vz;
            joint.vx = px;
            joint.vy = py;
            joint.vz = pz;
            previous = rest;
        }
        double floor = grounded(mob) ? mob.posY : Double.NEGATIVE_INFINITY;
        for (int step = 0; step < STEPS; step++) {
            for (int i = 1; i < joints.length; i++) joints[i].bend(joints[i - 1], floor);
        }
        for (Joint joint : joints) {
            joint.ax = joint.x - joint.ax;
            joint.ay = joint.y - joint.ay;
            joint.az = joint.z - joint.az;
            joint.vx = joint.x - joint.vx;
            joint.vy = joint.y - joint.vy;
            joint.vz = joint.z - joint.vz;
        }
    }

    void pose(EntityNaga mob, Space space, Bone[] bones, float partial, float lift) {
        if (mob.ticksExisted != lastTick) advance(mob, space, bones);
        // Extrapolation predicts the direction but stretches the links on fast turns.
        // Project back to the rest lengths, starting at the animated body socket.
        space.anchor(bones[0]);
        for (int i = 0; i < bones.length - 1; i++) {
            Bone current = bones[i];
            Bone next = bones[i + 1];
            space.place(next, joints[i + 1], partial);
            double dx = next.rotationPointX - current.rotationPointX, dy = next.rotationPointY - current.rotationPointY,
                dz = next.rotationPointZ - current.rotationPointZ;
            double length = 16 * joints[i + 1].length;
            double horizontal = Math.hypot(dx, dz);
            double k = length / Math.max(0.00001, Math.hypot(horizontal, dy));
            dy *= k;
            if (grounded(mob)) {
                // Keep the underside of this link above the floor even between physics ticks.
                double limit = 16 * ORIGIN - current.cubeList.get(0).posY2 - current.rotationPointY;
                if (dy > limit) {
                    dy = Math.max(-length, limit);
                    k = Math.sqrt(Math.max(0, length * length - dy * dy)) / Math.max(0.00001, horizontal);
                }
            }
            dx *= k;
            dz *= k;
            next.setRotationPoint(
                (float) (current.rotationPointX + dx),
                (float) (current.rotationPointY + dy),
                (float) (current.rotationPointZ + dz));
            current.rotateAngleX = current.rz - (float) Math.atan2(dy, Math.hypot(dx, dz));
            current.rotateAngleY = current.ry + (float) Math.atan2(dx, dz);
            current.rotateAngleZ = 0;
        }
        if (mob.flight() == EntityNaga.Flight.HOVERING && mob.flap() >= 0.5F) {
            if (lift > 0.9F) raised = true;
            if (raised && lift <= 0.7F) {
                raised = false;
                mob.worldObj.playSound(
                    mob.posX,
                    mob.posY,
                    mob.posZ,
                    "mobrewindmm:naga.flap1",
                    2,
                    0.85F + mob.getRNG()
                        .nextFloat() * 0.2F,
                    false);
            }
        }
    }
}
