package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Angles;
import industries.angelic.behavioral.core.motion.Look;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Walker;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw.Action;
import industries.angelic.mobrewindmm.config.FrostmawConfig;

public final class FrostmawBrain extends Task<EntityFrostmaw> {

    public static final Behavior<EntityFrostmaw> BEHAVIOR = Behavior
        .builder(Nodes.<EntityFrostmaw>action("encounter", FrostmawBrain::new))
        .walk(WalkProfile.NATURAL.withTurnRate(7))
        .fullDetail()
        .build();
    private EntityIceBreath breath;
    private int walkTicks;
    private float walkYaw;

    private FrostmawBrain(String path) {
        super(path);
    }

    @Override
    protected Status onTick(Agent<EntityFrostmaw> agent) {
        EntityFrostmaw boss = agent.host();
        if (!boss.isEntityAlive()) return Status.RUNNING;
        if (boss.breathDelay > 0) boss.breathDelay--;
        if (boss.ballDelay > 0) boss.ballDelay--;
        if (boss.slamDelay > 0) boss.slamDelay--;
        if (boss.pressure > 0 && boss.ticksExisted % 7 == 0) boss.pressure--;
        EntityLivingBase target = target(boss);
        if (target != boss.getAttackTarget()) boss.setAttackTarget(target);
        if (boss.action() != Action.NONE) {
            if (boss.frame() + 1 >= boss.action().duration) boss.pose(Action.NONE, 0);
            else boss.pose(boss.action(), boss.frame() + 1);
        }
        if (!boss.awake()) {
            if (FrostmawConfig.healsOutOfBattle) boss.heal(0.3F);
            if (boss.action() == Action.NONE) {
                if (target != null && boss.getDistanceSqToEntity(target) <= 64) boss.wake(target);
                else if (boss.crystal()) for (EntityPlayer player : boss.worldObj.playerEntities) {
                    if (boss.steal(player)) break;
                }
            }
            request(agent, Walker.MOVE, Move.launch(0, boss.motionY, 0, boss.rotationYaw));
            return Status.RUNNING;
        }

        double distance = target == null ? Double.POSITIVE_INFINITY
            : boss.getDistanceToEntity(target) - target.width / 2;
        if (target != null) boss.idle = 0;
        else if (!boss.always() && (++boss.idle > 1200 || boss.peaceful()) && boss.action() == Action.NONE) {
            boss.idle = 0;
            boss.start(Action.DEACTIVATE);
            return Status.RUNNING;
        }
        if (!boss.onGround && boss.fallDistance > 0.2F) boss.landing = true;
        if (boss.onGround && boss.landing && boss.action() != Action.DODGE) {
            if (boss.action() == Action.NONE) boss.start(Action.LAND);
            boss.landing = false;
        }
        if (boss.action() == Action.NONE && target != null) choose(boss, target, distance);
        Action action = boss.action();
        int tick = boss.frame();
        boolean waking = action == Action.ACTIVATE || action == Action.ACTIVATE_NO_CRYSTAL;
        boolean roar = action == Action.ROAR || waking;
        if (roar) {
            int time = tick - (action == Action.ACTIVATE ? 42 : action == Action.ACTIVATE_NO_CRYSTAL ? 24 : 0);
            if (action == Action.ACTIVATE && tick == 18) boss.cue("attack", 1.5F, 1);
            if (time == 10) boss.cue("roar", 4, 1);
            if (time >= (waking ? 9 : 8) && time < (waking ? 66 : 65) && boss.crystal()) push(boss, true);
        }
        push(boss, false);
        Move motion = Move.face(boss.rotationYaw);
        if (target != null && !roar) {
            float facing = Angles.yawToward(target.posX - boss.posX, target.posZ - boss.posZ);
            boolean chase = distance > (action == Action.ICE_BREATH ? 7.5 : 5.5);
            motion = chase ? Move.toward(target.posX, target.posY, target.posZ, action == Action.SLAM ? 0.95F : 1)
                : Move.face(facing);
            request(agent, Walker.LOOK, Look.at(target.posX, target.posY + target.getEyeHeight(), target.posZ));
        } else if (action == Action.NONE) {
            if (walkTicks <= 0 && boss.getRNG()
                .nextInt(120) == 0) {
                walkTicks = 40;
                walkYaw = boss.getRNG()
                    .nextFloat() * 360;
            }
            if (walkTicks > 0) {
                walkTicks--;
                motion = Move.heading(walkYaw, 1);
            }
        }
        switch (action) {
            case SWIPE, SWIPE_TWICE -> {
                if (tick == 3 && boss.getRNG()
                    .nextInt(5) != 0) boss.cue(
                        "attack",
                        2,
                        0.9F + boss.getRNG()
                            .nextFloat() * 0.2F);
                if (tick == 6 || action == Action.SWIPE_TWICE && tick == 16)
                    boss.cue("whoosh", 2, tick == 6 ? 0.8F : 0.7F);
                if (tick == 9 || action == Action.SWIPE_TWICE && tick == 21) strike(boss, false);
            }
            case SLAM -> {
                if (tick == 82) {
                    boss.cue("living", 2, 1);
                    boss.cue("attack", 2, 1);
                    boss.cue("whoosh", 2, 0.7F);
                }
                if (tick == 87) {
                    strike(boss, true);
                }
            }
            case LAND -> {
                if (tick == 3) boss.cue("land", 3, 0.9F);
            }
            case ICE_BREATH -> {
                if (tick >= 13 && tick < 78
                    && boss.crystal()
                    && (breath == null || breath.isDead || boss.worldObj.getEntityByID(breath.getEntityId()) != breath))
                    breath = EntityIceBreath.begin(boss, tick - 13);
            }
            case ICE_BALL -> {
                if (tick == 32 && target != null) {
                    boss.aimX = target.posX;
                    boss.aimZ = target.posZ;
                }
                if (tick == 33) EntityIceBall.fire(boss, target);
            }
            case DODGE -> {
                float yaw = target == null ? boss.rotationYaw
                    : Angles.yawToward(target.posX - boss.posX, target.posZ - boss.posZ);
                motion = Move.face(yaw);
                if (tick == 2) boss.leap = yaw + 180
                    + boss.getRNG()
                        .nextFloat() * 150
                    - 75;
                if (tick == 6 && (boss.onGround || boss.isInWater() || boss.handleLavaMovement())) {
                    double angle = Math.toRadians(boss.leap);
                    motion = Move
                        .launch(boss.motionX - 1.7 * Math.sin(angle), 0.6, boss.motionZ + 1.7 * Math.cos(angle), yaw);
                }
            }
        }
        if (boss.isInWater() && action != Action.DODGE)
            motion = Move.launch(boss.motionX, 0.3, boss.motionZ, boss.rotationYaw);
        request(agent, Walker.MOVE, motion);
        return Status.RUNNING;
    }

    private static EntityLivingBase target(EntityFrostmaw boss) {
        if (boss.peaceful()) return null;
        EntityLivingBase current = boss.getAttackTarget();
        if (current != null && current.isEntityAlive()
            && boss.getDistanceSqToEntity(current) < 2500
            && (!(current instanceof EntityPlayer) || !((EntityPlayer) current).capabilities.disableDamage)
            && (boss.awake() || !current.isInvisible())) return current;
        EntityLivingBase nearest = null;
        double range = 2500;
        for (EntityPlayer player : boss.worldObj.playerEntities) {
            double d = boss.getDistanceSqToEntity(player);
            if (d >= range || !player.isEntityAlive()
                || player.capabilities.disableDamage
                || player.isInvisible()
                || !boss.canEntityBeSeen(player)) continue;
            range = d;
            nearest = player;
        }
        return nearest;
    }

    private static void choose(EntityFrostmaw mob, EntityLivingBase target, double d) {
        if (d < 4 && mob.pressure >= 16 && !FrostEvents.frozen(target)) mob.start(Action.DODGE);
        else if (d <= 8.5 && mob.slamDelay == 0
            && mob.getHealth() < mob.getMaxHealth() * 0.6F
            && mob.getRNG()
                .nextInt(4) == 0)
            mob.start(Action.SLAM);
        else if (d <= 6.5 && !mob.followDodge) mob.start(
            mob.getRNG()
                .nextInt(4) == 0 ? Action.SWIPE_TWICE : Action.SWIPE);
        else if (mob.crystal() && (mob.onGround || mob.isInWater())) {
            if (d <= 13.5 && mob.breathDelay == 0) mob.start(Action.ICE_BREATH);
            else if (d >= 14.5 && mob.ballDelay == 0) mob.start(Action.ICE_BALL);
        }
    }

    private static void push(EntityFrostmaw mob, boolean roar) {
        double radius = roar ? 10 : 3.8;
        for (EntityLivingBase victim : mob.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(radius, roar ? 3 : radius, radius))) {
            if (victim == mob || mob.getDistanceSqToEntity(victim) > radius * radius) continue;
            double dx = victim.posX - mob.posX, dz = victim.posZ - mob.posZ, d = Math.hypot(dx, dz);
            if (d < 0.0001) continue;
            double offset = mob.getDistanceToEntity(victim) - 4;
            double force = roar ? 1 / Math.max(1, offset * offset) : 0.1;
            if (!roar && (victim.motionX * dx + victim.motionZ * dz) / d >= force) continue;
            victim.addVelocity(force * dx / d, 0, force * dz / d);
            victim.velocityChanged = true;
        }
    }

    private static void strike(EntityFrostmaw mob, boolean slam) {
        double angle = Math.toRadians(mob.rotationYaw);
        double x = mob.posX - (slam ? 4 * Math.sin(angle) : 0), z = mob.posZ + (slam ? 4 * Math.cos(angle) : 0);
        // Keep the impact distinct from ordinary landings and the death sound.
        if (slam) mob.worldObj.playSoundEffect(x, mob.posY, z, "mobrewindmm:frostmaw.slam", 3, 1);
        for (EntityLivingBase victim : mob.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(7, 6, 7))) {
            if (victim == mob || !victim.isEntityAlive()) continue;
            if (slam) {
                if (victim.getDistanceSq(x, mob.posY, z) > 9) continue;
            } else {
                float bearing = Angles.yawToward(victim.posX - x, victim.posZ - z);
                if (mob.getDistanceSqToEntity(victim) > 6.5 * 6.5
                    || Math.abs(MathHelper.wrapAngleTo180_float(mob.rotationYaw - bearing)) > 67.5F) continue;
            }
            boolean blocked = victim instanceof EntityPlayer && ((EntityPlayer) victim).isBlocking();
            float damage = (float) mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage)
                .getAttributeValue();
            if (victim.attackEntityFrom(DamageSource.causeMobDamage(mob), slam ? 4 * damage : damage)) {
                if (mob.action() == Action.SWIPE) victim.addVelocity(victim.motionX, 0, victim.motionZ);
                if (blocked && slam) victim.getHeldItem()
                    .damageItem(400, victim);
                if (blocked && mob.frame() == 21) ((EntityPlayer) victim).stopUsingItem();
            }
        }
    }
}
