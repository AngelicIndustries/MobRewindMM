package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Angles;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.Walker;
import industries.angelic.mobrewindmm.common.entity.EntityNaga.Action;
import industries.angelic.mobrewindmm.common.entity.EntityNaga.Flight;

public final class NagaFlight extends Task<EntityNaga> {

    public static final Behavior<EntityNaga> BEHAVIOR = Behavior
        .builder(Nodes.<EntityNaga>action("flight", NagaFlight::new))
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1)
                    .withTurnRate(100)))
        .headAlongBody()
        // Its brain carries its speed from tick to tick: thinking less often, it would sink.
        .fullDetail()
        .build();
    private Vec3 destination;
    private int change;
    private float yaw;
    private double vx, vy, vz;

    private NagaFlight(String path) {
        super(path);
    }

    @Override
    protected Status onTick(Agent<EntityNaga> agent) {
        EntityNaga mob = agent.host();
        if (!mob.isEntityAlive()) return Status.RUNNING;
        if (mob.spitDelay > 0) --mob.spitDelay;
        if (mob.swoopDelay > 0) --mob.swoopDelay;
        if (mob.grounded > 0) --mob.grounded;
        EntityLivingBase target = target(mob);
        if (target != mob.getAttackTarget()) {
            mob.setAttackTarget(target);
            destination = null;
        }
        yaw = mob.rotationYaw;
        vx = mob.motionX;
        vy = mob.motionY;
        vz = mob.motionZ;
        boolean room = NagaSpace.canFly(mob);
        if (!room && mob.action() != Action.HURT_TO_FALL
            && mob.flight() != Flight.FALLING
            && (mob.flight() != Flight.FALLEN || mob.action() == Action.GET_UP)) {
            // Fold and lose lift. Only an attack should put the Naga into its stunned fall.
            destination = null;
            mob.pose(Action.NONE, 0, Flight.FALLEN);
            mob.motionY = vy = Math.min(0, vy);
        }
        advance(mob, target);
        boolean overWater = mob.isInWater() || mob.handleLavaMovement();
        if (mob.flight() == Flight.FALLING && (mob.onGround || overWater)) {
            mob.pose(Action.NONE, 0, Flight.FALLEN);
            mob.start(Action.LAND);
            vx = vz = 0;
            destination = null;
        }
        if (room && mob.flight() == Flight.FALLEN && mob.grounded <= 0 && mob.action() == Action.NONE) {
            if (mob.onGround || overWater) mob.start(Action.GET_UP);
            else mob.pose(Action.NONE, 0, Flight.HOVERING);
        }
        if (mob.flight() != Flight.FALLING && mob.flight() != Flight.FALLEN) {
            boolean near = target != null && mob.getDistanceSqToEntity(target) < 29.5 * 29.5;
            if (mob.action() == Action.NONE || mob.action() == Action.FLAP
                || mob.action() == Action.SPIT && target != null) {
                mob.pose(mob.action(), mob.frame(), near ? Flight.HOVERING : Flight.GLIDING);
                if (near && mob.action() == Action.NONE) selectAttack(mob, target);
            }
            Action action = mob.action();
            if (action == Action.NONE || action == Action.SPIT || action == Action.FLAP) {
                if (mob.flight() == Flight.HOVERING) hover(mob, target);
                else glide(mob, target);
            }
            if (overWater) vy = Math.max(vy, 0.4);
        }
        request(agent, Walker.MOVE, Move.launch(vx, vy, vz, yaw));
        return Status.RUNNING;
    }

    private static boolean valid(EntityNaga mob, EntityLivingBase target) {
        return target != null && target.isEntityAlive()
            && !(target instanceof EntityNaga)
            && (!(target instanceof EntityPlayer) || !((EntityPlayer) target).capabilities.disableDamage)
            && mob.getDistanceSqToEntity(target) < 1600
            && mob.insideHome(target);
    }

    private static EntityLivingBase target(EntityNaga mob) {
        EntityLivingBase revenge = mob.getAITarget();
        if (valid(mob, revenge)) return revenge;
        EntityLivingBase current = mob.getAttackTarget();
        if (valid(mob, current) && (mob.action() != Action.NONE || mob.canEntityBeSeen(current))) return current;
        EntityLivingBase closest = null;
        double distance = 1600;
        for (EntityPlayer player : mob.worldObj.playerEntities) {
            double d = mob.getDistanceSqToEntity(player);
            if (d < distance && valid(mob, player) && !player.isInvisible() && mob.canEntityBeSeen(player)) {
                closest = player;
                distance = d;
            }
        }
        return closest;
    }

    private void advance(EntityNaga mob, EntityLivingBase target) {
        Action a = mob.action();
        if (a == Action.NONE) return;
        int tick = mob.frame() + 1;
        Flight mode = mob.flight();
        if (a == Action.HURT_TO_FALL && tick == 17) mode = Flight.FALLING;
        if (a == Action.GET_UP && tick == 26) mode = Flight.HOVERING;
        if (tick >= a.duration) {
            mob.pose(Action.NONE, 0, mode);
            return;
        }
        mob.pose(a, tick, mode);
        switch (a) {
            case FLAP -> {
                if (tick >= 4 && tick <= 9) vy += 0.1;
            }
            case GET_UP -> {
                if (tick == 13) mob.sound("flap1", 2, 1);
                if (tick == 15) vy += 1.6;
            }
            case SPIT -> {
                if (tick < 9) vy += 0.015;
                if (tick == 30) mob.spit(target);
                if (tick == 33) mob.spitBurst();
            }
            case SWOOP -> swoop(mob, target, tick);
        }
    }

    private void selectAttack(EntityNaga mob, EntityLivingBase target) {
        if (mob.swoopDelay == 0 && mob.posY > target.posY
            && mob.getRNG()
                .nextInt(80) == 0)
            mob.start(Action.SWOOP);
        else if (mob.spitDelay == 0 && mob.getRNG()
            .nextInt(80) == 0) mob.start(Action.SPIT);
        else for (Object projectile : mob.worldObj
            .getEntitiesWithinAABB(IProjectile.class, mob.boundingBox.expand(30, 30, 30))) {
                Entity incoming = (Entity) projectile;
                if (incoming.ticksExisted <= 1 || incoming.getDistanceSqToEntity(mob) > 900) continue;
                Vec3 v = Vec3.createVectorHelper(incoming.motionX, incoming.motionY, incoming.motionZ);
                Vec3 d = Vec3
                    .createVectorHelper(mob.posX - incoming.posX, mob.posY - incoming.posY, mob.posZ - incoming.posZ);
                if (v.lengthVector() < 0.1 || v.normalize()
                    .dotProduct(d.normalize()) <= 0.96) continue;
                Vec3 side = v.crossProduct(Vec3.createVectorHelper(0, 1, 0))
                    .normalize();
                double sign = side.dotProduct(d) >= 0 ? 1.2 : -1.2;
                vx += sign * side.xCoord;
                vz += sign * side.zCoord;
                mob.start(Action.DODGE);
                break;
            }
    }

    private void aim(EntityNaga mob, EntityLivingBase target) {
        if (target == null) return;
        double x = target.posX - mob.posX, z = target.posZ - mob.posZ;
        yaw = Angles.approach(yaw, Angles.yawToward(x, z), 100);
        mob.rotationPitch = (float) Math.toDegrees(
            Math.atan2(mob.posY + mob.getEyeHeight() - target.posY - target.getEyeHeight(), Math.hypot(x, z)));
    }

    private void swoop(EntityNaga mob, EntityLivingBase target, int tick) {
        if (tick < 15) aim(mob, target);
        if (tick == 7) mob.sound("grunt3", 2, 1);
        if (tick == 22) mob.swoopSound();
        if (tick >= 44) return;
        double forward = 0, lateral = 0;
        vy = 0;
        if (tick <= 15) {
            double t = (tick - 1) / 15.0;
            double wave = Math.sin(t * 2 * Math.PI);
            forward = 1.9 * t * wave;
            vy = -forward;
            lateral = 0.8 * wave;
        } else if (tick >= 23) {
            if (tick == 23) {
                mob.reach = target == null ? 1
                    : (float) Math.min(1.8, Math.hypot(mob.posX - target.posX, mob.posZ - target.posZ) * 0.1);
                mob.depth = target == null ? 1 : (float) Math.min(2, Math.abs(mob.posY - target.posY) * 0.09);
            }
            double t = (tick - 23) / 21.0;
            forward = 1.4 * mob.reach * (1 - Math.exp(2 * (t - 1)));
            vy = -1.5 * mob.depth * Math.cos(t * Math.PI) * (1 - Math.exp(7 * (t - 1)));
            for (EntityLivingBase victim : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(4, 4, 4))) {
                if (victim instanceof EntityNaga || !victim.isEntityAlive() || mob.getDistanceSqToEntity(victim) > 16)
                    continue;
                victim.attackEntityFrom(net.minecraft.util.DamageSource.causeMobDamage(mob), 4);
            }
        }
        double r = Math.toRadians(yaw);
        vx = -Math.sin(r) * forward - Math.cos(r) * lateral;
        vz = Math.cos(r) * forward - Math.sin(r) * lateral;
    }

    private void hover(EntityNaga mob, EntityLivingBase target) {
        if (target == null) return;
        aim(mob, target);
        if (destination == null || mob.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) < 1
            || target.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) > 400
            || target.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) < 25
            || mob.isCollidedHorizontally) {
            double r = mob.getRNG()
                .nextDouble() * 2
                * Math.PI;
            destination = Vec3.createVectorHelper(
                target.posX + 16 * Math.cos(r),
                target.posY + 8
                    + mob.getRNG()
                        .nextFloat() * 5,
                target.posZ + 16 * Math.sin(r));
        }
        if (--change > 0) return;
        change = 2 + mob.getRNG()
            .nextInt(5);
        Vec3 travel = Vec3.createVectorHelper(
            destination.xCoord - mob.posX,
            destination.yCoord - mob.posY,
            destination.zCoord - mob.posZ);
        Vec3 dir = travel.normalize();
        int steps = MathHelper.ceiling_double_int(travel.lengthVector());
        for (int i = 1; i < steps; i++) {
            if (!clear(mob, dir.xCoord * i, dir.yCoord * i, dir.zCoord * i)) {
                destination = null;
                return;
            }
        }
        vx += dir.xCoord * 0.1;
        vy += dir.yCoord * 0.1;
        vz += dir.zCoord * 0.1;
    }

    private boolean clear(EntityNaga mob, double x, double y, double z) {
        return mob.worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox.getOffsetBoundingBox(x, y, z))
            .isEmpty();
    }

    private void glide(EntityNaga mob, EntityLivingBase target) {
        if (target != null) destination = Vec3.createVectorHelper(target.posX, target.posY + 8, target.posZ);
        else if (destination == null || mob.isCollidedHorizontally
            || mob.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) < 16) {
                if (mob.isCollidedHorizontally) yaw += 180;
                for (int i = 0; i < 10; i++) {
                    double a = Math.toRadians(yaw) + Math.PI * (mob.getRNG()
                        .nextDouble() - .5);
                    double x = -Math.sin(a) * 24, z = Math.cos(a) * 24;
                    int top = mob.worldObj
                        .getHeightValue(MathHelper.floor_double(mob.posX + x), MathHelper.floor_double(mob.posZ + z));
                    double y = top + 6
                        + mob.getRNG()
                            .nextInt(9);
                    if (!clear(mob, x, y - mob.posY, z) || mob.worldObj.rayTraceBlocks(
                        Vec3.createVectorHelper(mob.posX, mob.posY, mob.posZ),
                        Vec3.createVectorHelper(mob.posX + x, y, mob.posZ + z)) != null) continue;
                    destination = Vec3.createVectorHelper(mob.posX + x, y, mob.posZ + z);
                    break;
                }
            }
        if (destination == null) return;
        double x = destination.xCoord - mob.posX, y = destination.yCoord - mob.posY, z = destination.zCoord - mob.posZ;
        double horizontal = Math.max(0.001, Math.hypot(x, z));
        double reduction = 1 - 0.7 * Math.abs(y) / horizontal;
        x *= reduction;
        z *= reduction;
        double h = Math.max(0.001, Math.hypot(x, z)), length = Math.max(0.001, Math.hypot(h, y));
        float before = yaw;
        yaw = Angles.approach(yaw, Angles.yawToward(x, z), 4);
        float turn = MathHelper.wrapAngleTo180_float(yaw - before);
        mob.bank(mob.bank() + MathHelper.clamp_float((turn - mob.bank()) * 0.1F, -0.5F, 0.5F));
        float desired = (float) Math.toDegrees(Math.atan2(y, h));
        mob.rotationPitch = Angles.approach(mob.rotationPitch, desired, 8);
        double r = Math.toRadians(yaw), pitch = Math.toRadians(mob.rotationPitch);
        double fx = -Math.sin(r), fz = Math.cos(r);
        vx += (fx * Math.abs(x) / length - vx) * 0.1;
        vz += (fz * Math.abs(z) / length - vz) * 0.1;
        vy += (Math.sin(Math.toRadians(desired)) * Math.abs(y) / length - vy) * 0.1;
        if (pitch > 0 && mob.action() == Action.NONE) mob.start(Action.FLAP);
    }
}
