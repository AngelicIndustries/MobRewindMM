package industries.angelic.mobrewindmm.common.entity;

import static industries.angelic.mobrewindmm.common.entity.EntityElokosa.Action.*;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Look;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Walker;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa.Action;

public final class ElokosaBrain extends Task<EntityElokosa> {

    public static final Behavior<EntityElokosa> BEHAVIOR = Behavior
        .builder(Nodes.<EntityElokosa>action("pack", ElokosaBrain::new))
        .walk(WalkProfile.NATURAL.withTurnRate(25))
        .build();
    private int leapDelay, attacks, wanderTicks;
    private float wanderYaw;
    private double radius = 6.5;
    private EntityLivingBase threat;

    private ElokosaBrain(String path) {
        super(path);
    }

    @Override
    protected Status onTick(Agent<EntityElokosa> agent) {
        EntityElokosa e = agent.host();
        if (!e.isEntityAlive()) return Status.RUNNING;
        if (leapDelay > 0) leapDelay--;
        if (e.attackDelay > 0) e.attackDelay--;
        if (e.dodgeDelay > 0) e.dodgeDelay--;
        if (e.sitDelay > 0) e.sitDelay--;
        if (e.isOnLadder() && !support(e, e.face())) e.cling(ForgeDirection.DOWN);
        EntityElokosaHowler leader = e.leader();
        EntityLivingBase target = choose(e, leader);
        if (target != e.getAttackTarget()) e.setAttackTarget(target);
        if (target != null)
            request(agent, Walker.LOOK, Look.at(target.posX, target.posY + target.getEyeHeight(), target.posZ));
        boolean turning = e.action() == DUSK || e.action() == DAWN;
        if (!turning && !e.preventTransform && e.night() != e.wantsNight()) {
            if (e.changeDelay < 0) e.changeDelay = 5 + e.getRNG()
                .nextInt(5);
            else if (e.changeDelay > 0) e.changeDelay--;
            else if (e.action() == IDLE || e.action() == SIT || e.action() == SCRATCH) {
                e.start(e.night() ? DAWN : DUSK);
                e.changeDelay = -1;
            }
        } else e.changeDelay = -1;
        Move move = e.action() != IDLE ? act(e, target) : decide(e, target, leader, agent.currentTick());
        request(agent, Walker.MOVE, e.onWall() ? Move.face(e.wallYaw()) : move);
        return Status.RUNNING;
    }

    private static boolean eligible(EntityElokosa e, EntityLivingBase t) {
        return t != null && t.isEntityAlive()
            && t.worldObj == e.worldObj
            && !(t instanceof EntityElokosa)
            && !(t instanceof EntityPlayer p && p.capabilities.disableDamage)
            && e.getDistanceSqToEntity(t) <= 1024;
    }

    private static EntityLivingBase choose(EntityElokosa e, EntityElokosaHowler leader) {
        if (!e.night()) return null;
        if (leader != null) return eligible(e, leader.getAttackTarget()) ? leader.getAttackTarget() : null;
        if (eligible(e, e.getAttackTarget())) return e.getAttackTarget();
        return e.leaderId() == null ? e.worldObj.getClosestVulnerablePlayerToEntity(e, 32) : null;
    }

    private Move decide(EntityElokosa e, EntityLivingBase target, EntityElokosaHowler leader, long thought) {
        if (target != null) return hunt(e, target);
        e.watch = 16;
        if (++e.stalk >= 300) e.stalking = true;
        e.stalk = Math.min(700, e.stalk);
        if (!e.night()) {
            if (!eligible(e, threat)) threat = null;
            if ((thought + e.getEntityId()) % 4 == 1) {
                threat = null;
                double nearest = 19 * 19;
                for (EntityLivingBase other : e.worldObj
                    .getEntitiesWithinAABB(EntityLivingBase.class, e.boundingBox.expand(19, 7, 19))) {
                    if (!eligible(e, other) || other.getEntityAttribute(SharedMonsterAttributes.attackDamage) == null
                        || other.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                            .getAttributeValue() <= 0)
                        continue;
                    double d = e.getDistanceSqToEntity(other);
                    if (d < nearest && e.canEntityBeSeen(other)) {
                        nearest = d;
                        threat = other;
                    }
                }
            }
            if (threat != null) {
                if (leapDelay <= 0 && canopy(e, threat, true)) return stop(e);
                if (!e.isOnLadder())
                    return Move.heading(yaw(e, threat) + 180, e.getDistanceSqToEntity(threat) < 144 ? 2.8F : 2F);
            }
        }
        if (e.isOnLadder()) {
            if (leapDelay == 0 && e.getRNG()
                .nextInt(40) == 0) e.cling(ForgeDirection.DOWN);
            return stop(e);
        }
        if (leader != null && e.getDistanceSqToEntity(leader) > 144)
            return Move.toward(leader.posX, leader.posY, leader.posZ, 1.5F);
        if (leapDelay == 0 && e.getRNG()
            .nextInt(80) == 0 && canopy(e, null, false)) return stop(e);
        if (!e.night() && e.sitDelay == 0
            && e.onGround
            && e.getRNG()
                .nextInt(40) == 0) {
            e.start(SIT_DOWN);
            return stop(e);
        }
        if (--wanderTicks <= 0) {
            wanderTicks = 40 + e.getRNG()
                .nextInt(80);
            wanderYaw = e.getRNG()
                .nextFloat() * 360;
        }
        return wanderTicks > 40 ? Move.heading(wanderYaw, 1) : stop(e);
    }

    private Move hunt(EntityElokosa e, EntityLivingBase t) {
        double dist = e.getDistanceToEntity(t);
        float bearing = yaw(e, t);
        if (e.stalking) {
            Vec3 toward = Vec3
                .createVectorHelper(
                    e.posX - t.posX,
                    e.posY + e.getEyeHeight() - t.posY - t.getEyeHeight(),
                    e.posZ - t.posZ)
                .normalize();
            boolean sees = t.getLookVec()
                .dotProduct(toward) > .9 && t.canEntityBeSeen(e);
            e.watch = sees ? Math.max(0, e.watch - 1) : Math.min(16, e.watch + 1);
            if (--e.stalk <= 0 || e.watch == 0 || t instanceof EntityLiving l && l.getAttackTarget() == e) {
                e.stalking = false;
                e.stalk = 0;
                e.start(SCREAM);
                e.playSound(
                    e.cue("night_scream_long"),
                    3,
                    .95F + e.getRNG()
                        .nextFloat() * .1F);
                for (EntityElokosa friend : e.worldObj
                    .getEntitiesWithinAABB(EntityElokosa.class, e.boundingBox.expand(45, 45, 45))) {
                    if (friend.getAttackTarget() == t) friend.stalk = Math.min(6, friend.stalk);
                }
                return Move.face(bearing);
            }
            if (leapDelay == 0 && e.stalk > 30 && (dist > 12 || e.posY < t.posY + 6) && canopy(e, t, false))
                return stop(e);
            if (e.isOnLadder()) return stop(e);
            return dist > 12 ? Move.toward(t.posX, t.posY, t.posZ, 1.4F) : Move.face(bearing);
        }
        if ((e.onGround || e.isOnLadder()) && leapDelay == 0
            && (dist > 5 || e.isOnLadder())
            && dist < 18
            && e.canEntityBeSeen(t)) {
            if (aim(e, t.posX, t.posY, t.posZ, true)) return Move.face(bearing);
            leapDelay = 5;
        }
        if (e.isOnLadder()) {
            e.cling(ForgeDirection.DOWN);
            return stop(e);
        }
        if (attacks == 0 && e.attackDelay == 0
            && (dist < 4 || e.getRNG()
                .nextInt(50) == 0))
            attacks = 1 + e.getRNG()
                .nextInt(3);
        if (attacks > 0) {
            if (dist <= 3.75 && e.canEntityBeSeen(t)) {
                e.start(
                    e.getRNG()
                        .nextBoolean() ? SINGLE
                            : e.getRNG()
                                .nextInt(4) == 0 ? ROAR : COMBO);
                if (--attacks == 0) {
                    e.attackDelay = 100 + e.getRNG()
                        .nextInt(81);
                    radius = 6.3 + e.getRNG()
                        .nextFloat() * 3.7;
                }
                return Move.face(bearing);
            }
            return Move.toward(t.posX, t.posY, t.posZ, 2);
        }
        if (e.onGround && dist <= 4.5 && e.dodgeDelay == 0) {
            e.start(FLIP);
            e.dodgeDelay = 100 + e.getRNG()
                .nextInt(81);
            double a = Math.toRadians(bearing);
            return Move.launch(Math.sin(a) * .8, .5, -Math.cos(a) * .8, bearing);
        }
        double arc = Math.atan2(e.posZ - t.posZ, e.posX - t.posX) + ((e.getEntityId() & 1) == 0 ? .45 : -.45);
        return Move.toward(t.posX + radius * Math.cos(arc), t.posY, t.posZ + radius * Math.sin(arc), 1.5F);
    }

    private Move act(EntityElokosa e, EntityLivingBase target) {
        Action a = e.action();
        int f = e.advance();
        float facing = target == null ? e.rotationYaw : yaw(e, target);
        switch (a) {
            case DUSK -> {
                if (f == 3) e.playSound(e.cue("day_transform"), 1, 1);
                if (f == 15) e.form(true);
                if (f == 16) e.playSound(
                    e.cue("night_scream"),
                    1.5F,
                    .7F + e.getRNG()
                        .nextFloat() * .1F);
            }
            case DAWN -> {
                if (f == 1) e.playSound(e.cue("night_transform"), 1, 1);
                if (f == 10) e.form(false);
            }
            case TAKEOFF -> {
                if (f == 2) {
                    e.cling(ForgeDirection.DOWN);
                    e.start(AIR);
                    return Move
                        .launch(e.leapX, e.leapY, e.leapZ, (float) Math.toDegrees(Math.atan2(-e.leapX, e.leapZ)));
                }
            }
            case AIR, FLIP -> {
                if (f > 2) {
                    if (!e.onGround && !e.isInWater()) {
                        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                            if (dir != ForgeDirection.DOWN && support(e, dir)) {
                                e.cling(dir);
                                break;
                            }
                        }
                    }
                    if (e.isOnLadder() || e.onGround || e.isInWater() || f >= 60) {
                        e.start(
                            e.isOnLadder() ? LAND : a == FLIP ? RECOVER : e.pounce && target != null ? SLASH : LAND);
                        e.pounce = false;
                        if (e.action() == SLASH) e.playSound(e.cue("night_attack"), 1, 1);
                        return Move.launch(0, 0, 0, facing);
                    }
                }
                return Move.face(facing);
            }
            case SINGLE, COMBO, ROAR, SCYTHE, SLASH -> {
                boolean combo = a == COMBO || a == ROAR;
                if (a == SINGLE && f == 13 || combo && (f == 10 || f == 22) || a == SCYTHE && f == 3)
                    e.playSound(e.cue("night_attack"), 1, 1);
                if (a == SINGLE && f == 4 || a == ROAR && f == 35) e.playSound(e.cue("night_scream"), 1, 1);
                if (a == SINGLE && f == 16 || combo && (f == 12 || f == 22)
                    || a == SCYTHE && f == 11
                    || a == SLASH && f == 4) hit(e, target, a);
                if (combo && f == 28 && e.howler() && target != null && e.getDistanceSqToEntity(target) < 25)
                    e.start(SCYTHE);
            }
            case SIT -> {
                if (e.wantsNight() || e.worldObj.getClosestVulnerablePlayerToEntity(e, 19) != null || f > 200)
                    e.start(RISE);
                else if (e.getRNG()
                    .nextInt(120) == 0) e.start(SCRATCH);
            }
            default -> {}
        }
        if (a.duration > 0 && f >= a.duration && e.action() == a) {
            e.start(a == SIT_DOWN || a == SCRATCH ? SIT : IDLE);
            if (a == RISE) e.sitDelay = 100 + e.getRNG()
                .nextInt(781);
        }
        return Move.face(facing);
    }

    private static void hit(EntityElokosa e, EntityLivingBase t, Action a) {
        double range = a == SCYTHE || a == SLASH ? 3.5 : 3;
        if (!eligible(e, t) || e.getDistanceSqToEntity(t) > range * range || !e.canEntityBeSeen(t)) return;
        float damage = (float) e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .getAttributeValue();
        if (a == SCYTHE) damage *= 1.6F;
        if (a == SLASH) damage *= 1.5F;
        if (t.attackEntityFrom(DamageSource.causeMobDamage(e), damage)) {
            double strength = a == SCYTHE ? 1.5 : a == SLASH ? 1.3 : 1;
            double angle = Math.toRadians(yaw(e, t));
            t.addVelocity(-Math.sin(angle) * .4 * (strength - 1), 0, Math.cos(angle) * .4 * (strength - 1));
        }
    }

    private static float yaw(EntityElokosa e, EntityLivingBase t) {
        return (float) Math.toDegrees(Math.atan2(e.posX - t.posX, t.posZ - e.posZ));
    }

    private static Move stop(EntityElokosa e) {
        return Move.face(e.rotationYaw);
    }

    private static boolean support(EntityElokosa e, ForgeDirection d) {
        AxisAlignedBB b = e.boundingBox;
        int x = MathHelper.floor_double(e.posX + d.offsetX * (e.width / 2 + .12));
        int y = MathHelper.floor_double(d == ForgeDirection.UP ? b.maxY + .12 : b.minY + .35);
        int z = MathHelper.floor_double(e.posZ + d.offsetZ * (e.width / 2 + .12));
        Block block = e.worldObj.getBlock(x, y, z);
        return block.isWood(e.worldObj, x, y, z) || block.isLeaves(e.worldObj, x, y, z);
    }

    private boolean canopy(EntityElokosa e, EntityLivingBase target, boolean flee) {
        leapDelay = 10;
        if (!e.onGround && !e.isOnLadder()) return false;
        int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.posY),
            z = MathHelper.floor_double(e.posZ);
        double best = -Double.MAX_VALUE, tx = 0, ty = 0, tz = 0;
        for (int i = 0; i < 100; i++) {
            int bx = x + e.getRNG()
                .nextInt(19) - 9, bz = z
                    + e.getRNG()
                        .nextInt(19)
                    - 9;
            if (!e.worldObj.blockExists(bx, y, bz)) continue;
            for (int by = y + 8; by >= y - 3; by--) {
                Block b = e.worldObj.getBlock(bx, by, bz);
                if (!b.isLeaves(e.worldObj, bx, by, bz) && !b.isWood(e.worldObj, bx, by, bz)) continue;
                ForgeDirection side = ForgeDirection.VALID_DIRECTIONS[e.getRNG()
                    .nextInt(6)];
                double px = bx + .5 + side.offsetX * .85, pz = bz + .5 + side.offsetZ * .85;
                double py = by + (side == ForgeDirection.DOWN ? -.7 : side == ForgeDirection.UP ? 1 : 0);
                if (e.getDistanceSq(px, py, pz) < 6 || !clear(e, px, py, pz)) continue;
                double score = py - y
                    + e.getRNG()
                        .nextDouble();
                if (target != null) score += (flee ? 1 : -1) * Math.sqrt(target.getDistanceSq(px, py, pz));
                if (score > best) {
                    best = score;
                    tx = px;
                    ty = py;
                    tz = pz;
                }
                break;
            }
        }
        return best > -Double.MAX_VALUE && aim(e, tx, ty, tz, false);
    }

    private static boolean clear(EntityElokosa e, double x, double y, double z) {
        return e.worldObj
            .getCollidingBoundingBoxes(
                e,
                AxisAlignedBB.getBoundingBox(x - .349, y + .001, z - .349, x + .349, y + .699, z + .349))
            .isEmpty();
    }

    // Solve the discrete 1.7.10 flight equations including horizontal drag, then check the swept path.
    private boolean aim(EntityElokosa e, double x, double y, double z, boolean attack) {
        for (int ticks = 5; ticks <= 30; ticks++) {
            double horizontal = (1 - Math.pow(.91, ticks)) / .09, vertical = (1 - Math.pow(.98, ticks)) / .02;
            double vx = (x - e.posX) / horizontal, vz = (z - e.posZ) / horizontal,
                vy = (y - e.posY + .095 * .98 / .02 * (ticks - vertical)) / vertical;
            if (vx * vx + vz * vz + vy * vy > 1.47 * 1.47) continue;
            boolean open = true;
            for (int i = 1; i < ticks; i++) {
                double h = (1 - Math.pow(.91, i)) / .09, v = (1 - Math.pow(.98, i)) / .02;
                if (!clear(e, e.posX + vx * h, e.posY + vy * v - .095 * .98 / .02 * (i - v), e.posZ + vz * h)) {
                    open = false;
                    break;
                }
            }
            if (!open) continue;
            e.leapX = vx;
            e.leapY = vy;
            e.leapZ = vz;
            e.pounce = attack;
            leapDelay = 40;
            e.start(TAKEOFF);
            return true;
        }
        return false;
    }
}
