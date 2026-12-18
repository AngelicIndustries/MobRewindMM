package industries.angelic.mobrewindmm.client;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.mobrewindmm.client.ModelRig.Bone;

/** Forward and inverse of the living renderer's origin and yaw, in model pixels. */
class ModelSpace {

    final double x, y, z, c, s;

    ModelSpace(EntityLivingBase mob, float fraction) {
        x = mob.lastTickPosX + (mob.posX - mob.lastTickPosX) * fraction;
        y = mob.lastTickPosY + (mob.posY - mob.lastTickPosY) * fraction + 1.5078125;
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

}
