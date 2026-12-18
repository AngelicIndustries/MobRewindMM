package industries.angelic.mobrewindmm.common.wrought;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

final class Impact {

    private static DamageSource damage(EntityLivingBase owner) {
        return owner instanceof EntityPlayer player ? DamageSource.causePlayerDamage(player)
            : DamageSource.causeMobDamage(owner);
    }

    private static boolean exposed(EntityLivingBase player, EntityLivingBase target) {
        Vec3 from = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        for (int i = 1; i <= 3; i++) {
            Vec3 to = Vec3
                .createVectorHelper(target.posX, target.boundingBox.minY + target.height * i / 4, target.posZ);
            if (player.worldObj.func_147447_a(from, to, false, true, false) == null) return true;
        }
        return false;
    }

    static boolean strike(EntityLivingBase owner, float range, float arc, float power, float knockback) {
        boolean player = owner instanceof EntityPlayer;
        float yaw = player ? owner.rotationYaw : owner.renderYawOffset;
        boolean hit = false;
        for (EntityLivingBase other : owner.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, owner.boundingBox.expand(range, player ? 2 : 3, range))) {
            if (other == owner || !other.isEntityAlive() || other.getDistanceSqToEntity(owner) > range * range)
                continue;
            double bearing = Math.toDegrees(Math.atan2(owner.posX - other.posX, other.posZ - owner.posZ));
            if (Math.abs(MathHelper.wrapAngleTo180_double(bearing - yaw)) > arc * .5) continue;
            if (player && !exposed(owner, other)) continue;
            float bonus = player ? EnchantmentHelper.getEnchantmentModifierLiving(owner, other) : 0;
            if (!other.attackEntityFrom(damage(owner), power + bonus)) continue;
            if (player) {
                int fire = EnchantmentHelper.getFireAspectModifier(owner);
                if (fire > 0) other.setFire(fire * 4);
                int push = EnchantmentHelper.getKnockbackModifier(owner, other) + (owner.isSprinting() ? 1 : 0);
                if (push > 0) other.addVelocity(
                    -Math.sin(Math.toRadians(yaw)) * push * .5,
                    .1,
                    Math.cos(Math.toRadians(yaw)) * push * .5);
            }
            hit = true;
            other.motionX *= knockback;
            other.motionZ *= knockback;
            other.velocityChanged = true;
        }
        return hit;
    }

    static void wave(EntityLivingBase owner, double x, double y, double z, float yaw, int radius, boolean stomp) {
        double arc = stomp ? 2 * Math.PI : Math.toRadians(63);
        int points = (int) Math.ceil(arc * radius);
        float force = 1 - radius / (stomp ? 6F : 16F);
        for (int i = 0; i < points; i++) {
            double angle = Math.toRadians(yaw) + arc * (i / (double) (points - 1) - .5);
            double vx = -Math.sin(angle), vz = Math.cos(angle);
            double px = x + vx * radius, pz = z + vz * radius;
            AxisAlignedBB area = AxisAlignedBB
                .getBoundingBox(px - 1.5, y, pz - 1.5, px + 1.5, y + owner.height, pz + 1.5);
            for (EntityLivingBase other : owner.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
                if (other == owner || !other.onGround || !other.isEntityAlive() || !stomp && !exposed(owner, other))
                    continue;
                boolean hit = other.attackEntityFrom(damage(owner), 1 + 5 * force);
                if (!stomp && !hit) continue;
                double resist = 1 - other.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue();
                double horizontal = stomp ? force * (.1 + owner.getRNG()
                    .nextDouble() * .15) : -4 * (1 - force);
                other.addVelocity(
                    vx * horizontal * resist,
                    (stomp ? .1 + force * .15 : .15) * resist,
                    vz * horizontal * resist);
                other.velocityChanged = true;
            }
            if (owner.getRNG()
                .nextBoolean())
                AxeAttack.debris(
                    owner.worldObj,
                    MathHelper.floor_double(px),
                    MathHelper.floor_double(y - .5),
                    MathHelper.floor_double(pz),
                    stomp ? .4F + .2F * force : .3F);
        }
    }
}
