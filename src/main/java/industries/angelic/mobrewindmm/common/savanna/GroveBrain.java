package industries.angelic.mobrewindmm.common.savanna;

import static industries.angelic.mobrewindmm.common.savanna.Umvuthana.Act.*;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Look;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Walker;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana.Act;

final class GroveBrain extends Task<Umvuthana> {

    static Behavior<Umvuthana> behavior(boolean fullDetail) {
        Behavior.Builder<Umvuthana> builder = Behavior.builder(Nodes.<Umvuthana>action("grove", GroveBrain::new))
            .walk(WalkProfile.NATURAL.withTurnRate(30));
        return (fullDetail ? builder.fullDetail() : builder).build();
    }

    private int approach, wander;
    private float heading;
    private Umvuthana leader;
    private EntityLivingBase healTarget;

    private GroveBrain(String path) {
        super(path);
    }

    static float yaw(Umvuthana u, EntityLivingBase target) {
        return (float) Math.toDegrees(Math.atan2(u.posX - target.posX, target.posZ - u.posZ));
    }

    private static boolean valid(Umvuthana u, EntityLivingBase t) {
        return t != null && t != u
            && t.isEntityAlive()
            && t.worldObj == u.worldObj
            && u.worldObj.getEntityByID(t.getEntityId()) == t
            && !(t instanceof EntityPlayer p && p.capabilities.disableDamage)
            && !(t instanceof Umvuthana other && u.pet() == other.pet())
            && !t.getUniqueID()
                .equals(u.owner)
            && u.getDistanceSqToEntity(t) < 1600;
    }

    private EntityLivingBase acquire(Umvuthana u, EntityPlayer owner, long thought) {
        if (u.crane()) return null;
        if (u.attacker != null) {
            EntityPlayer p = u.worldObj.func_152378_a(u.attacker);
            u.attacker = null;
            if (valid(u, p)) return p;
        }
        if (leader != null && valid(u, leader.getAttackTarget())) return leader.getAttackTarget();
        if (valid(u, u.getAttackTarget())) return u.getAttackTarget();
        if (u.pet()) {
            if (owner == null) return null;
            if (valid(u, owner.getAITarget())) return owner.getAITarget();
            return valid(u, owner.getLastAttacker()) ? owner.getLastAttacker() : null;
        }
        if (leader != null || thought % 5 != 1) return null;
        EntityLivingBase best = null;
        double distance = u.boss() ? 32 * 32 : 16 * 16;
        for (EntityPlayer p : u.worldObj.getEntitiesWithinAABB(EntityPlayer.class, u.boundingBox.expand(32, 16, 32))) {
            double d = u.getDistanceSqToEntity(p);
            if (d < distance && valid(u, p) && !Masks.disguised(p) && u.canEntityBeSeen(p)) {
                distance = d;
                best = p;
            }
        }
        if (best == null && u instanceof Umvuthana.Raptor) {
            for (EntityAnimal a : u.worldObj
                .getEntitiesWithinAABB(EntityAnimal.class, u.boundingBox.expand(16, 8, 16))) {
                double d = u.getDistanceSqToEntity(a);
                if (d < distance && valid(u, a) && u.canEntityBeSeen(a)) {
                    distance = d;
                    best = a;
                }
            }
        }
        return best;
    }

    @Override
    protected Status onTick(Agent<Umvuthana> agent) {
        Umvuthana u = agent.host();
        if (!u.isEntityAlive()) return Status.RUNNING;
        if (u.delay > 0) u.delay--;
        if (u.turnDelay > 0) u.turnDelay--;
        if (u.blockDelay > 0) u.blockDelay--;
        if (leader != null && (!leader.isEntityAlive() || u.worldObj.getEntityByID(leader.getEntityId()) != leader)) {
            if (leader.getHealth() <= 0) u.leader = null;
            leader = null;
        }
        if (u.leader != null && leader == null && agent.currentTick() % 10 == 1) leader = u.getLeader();
        EntityPlayer owner = u.owner == null ? null : u.worldObj.func_152378_a(u.owner);
        if (u.pet() && u.owner != null
            && u.ticksExisted > 30
            && (owner == null || !owner.isEntityAlive())
            && u.action() != RETRACT) u.begin(RETRACT);
        if (u.customer != null) {
            if (u.customer.openContainer instanceof GroveTrade deal && deal.trader == u
                && deal.canInteractWith(u.customer)) {
                request(
                    agent,
                    Walker.LOOK,
                    Look.at(u.customer.posX, u.customer.posY + u.customer.getEyeHeight(), u.customer.posZ));
                request(agent, Walker.MOVE, Move.face(u instanceof Umvuthi c ? c.facing : yaw(u, u.customer)));
                return Status.RUNNING;
            }
            u.customer = null;
        }
        EntityLivingBase t = acquire(u, owner, agent.currentTick());
        if (t != u.getAttackTarget()) {
            u.setAttackTarget(t);
            approach = 0;
            if (t != null && u.action() == IDLE) u.begin(u.boss() ? ROAR : ALERT);
        }
        if (u instanceof Umvuthi chief) {
            if (chief.heal > 0) chief.heal--;
            if (t != null) chief.heal = 75;
            if (chief.laser > 0 && u.action() != NOVA) chief.laser--;
            if (chief.nova > 0 && u.action() != BEAM) chief.nova--;
            if (chief.summon > 0) chief.summon--;
        }
        if (u.crane()) {
            if (u.pet()) healTarget = owner;
            else if (leader != null) healTarget = leader;
            else if (healTarget == null || !healTarget.isEntityAlive() || u.ticksExisted % 20 == 1) {
                healTarget = null;
                for (Umvuthi boss : u.worldObj.getEntitiesWithinAABB(Umvuthi.class, u.boundingBox.expand(40, 40, 40)))
                    if (boss.isEntityAlive()
                        && (healTarget == null || u.getDistanceSqToEntity(boss) < u.getDistanceSqToEntity(healTarget)))
                        healTarget = boss;
            }
            t = healTarget;
        }
        if (t != null) request(agent, Walker.LOOK, Look.at(t.posX, t.posY + t.getEyeHeight(), t.posZ));
        Move move;
        if (u.action() != IDLE && u.action() != HEAL) move = act(u, t);
        else if (u instanceof Umvuthi chief) {
            chief.choose(t);
            move = Move.face(chief.facing);
        } else if (u.crane()) move = heal(u, t);
        else if (t != null) move = hunt(u, t);
        else move = follow(u, owner != null ? owner : leader);
        request(agent, Walker.MOVE, move);
        return Status.RUNNING;
    }

    private Move follow(Umvuthana u, EntityLivingBase master) {
        if (master != null) {
            if (u.getDistanceSqToEntity(master) > 25) return Move.toward(master.posX, master.posY, master.posZ, 1.4F);
            return Move.face(u.rotationYaw);
        }
        if (--wander <= 0) {
            wander = 80 + u.getRNG()
                .nextInt(100);
            heading = u.getRNG()
                .nextFloat() * 360;
        }
        if (u.hasHome() && !u.isWithinHomeDistanceCurrentPosition()) {
            net.minecraft.util.ChunkCoordinates home = u.getHomePosition();
            return Move.toward(home.posX, home.posY, home.posZ, 1);
        }
        return wander < 35 ? Move.heading(heading, .65F) : Move.face(u.rotationYaw);
    }

    private Move heal(Umvuthana u, EntityLivingBase t) {
        boolean active = t != null && t.isEntityAlive()
            && (t.getHealth() < t.getMaxHealth() || t instanceof Umvuthi chief && chief.getAttackTarget() != null
                || t.getAITarget() != null);
        if (!active || !u.canEntityBeSeen(t) || u.getDistanceSqToEntity(t) > 400) {
            if (u.action() == HEAL) u.begin(IDLE);
            return follow(u, t);
        }
        if (u.getDistanceSqToEntity(t) < 9 && u.delay == 0) {
            u.begin(TELEPORT);
            u.delay = 80;
        } else {
            if (u.action() != HEAL) u.begin(HEAL);
            if (u.advance() >= 6) {
                u.healing(t.getEntityId());
                Blessing.shield(t);
            }
        }
        return Move.face(yaw(u, t));
    }

    private Move hunt(Umvuthana u, EntityLivingBase t) {
        Umvuthana captain = leader != null ? leader : u;
        double d = u.getDistanceToEntity(t);
        if (approach <= 0 && u.delay == 0
            && captain.turnDelay == 0
            && (d <= 3 || u.getRNG()
                .nextInt(80) == 0)) {
            captain.turnDelay = 26;
            approach = 60;
        }
        if (approach > 0) {
            approach--;
            if (d <= (u.ranged ? 13 : 3) && u.canEntityBeSeen(t)) {
                u.begin(
                    u.getRNG()
                        .nextBoolean() ? LEFT : RIGHT);
                captain.turnDelay = 22;
                u.delay = u.pet() ? 38 : 80;
                approach = 0;
                return Move.face(yaw(u, t));
            }
            return Move.toward(t.posX, t.posY, t.posZ, 1.65F);
        }
        double angle = Math.atan2(u.posZ - t.posZ, u.posX - t.posX) + .48;
        double radius = u.ranged ? 10 : 6;
        return Move.toward(t.posX + Math.cos(angle) * radius, t.posY, t.posZ + Math.sin(angle) * radius, 1.1F);
    }

    private Move act(Umvuthana u, EntityLivingBase t) {
        Act a = u.action();
        int f = u.advance();
        float bearing = t == null ? u.rotationYaw : yaw(u, t);
        if (u instanceof Umvuthi chief) {
            chief.cast(a, f, t);
            bearing = chief.facing;
        } else if (a == RETRACT && f >= a.length) u.recall();
        else if (a == BLOCK && f >= a.length) {
            u.blockDelay = 25;
            if (t != null && u.getDistanceSqToEntity(t) <= 9) u.begin(COUNTER);
        } else if (a == TELEPORT && f == 12 && t != null) {
            for (int i = 0; i < 12; i++) {
                double theta = u.getRNG()
                    .nextDouble() * Math.PI
                    * 2;
                int x = MathHelper.floor_double(t.posX + Math.sin(theta) * 8),
                    z = MathHelper.floor_double(t.posZ + Math.cos(theta) * 8);
                if (!u.worldObj.blockExists(x, 64, z)) continue;
                int y = u.worldObj.getTopSolidOrLiquidBlock(x, z);
                if (Math.abs(y - t.posY) > 8 || !u.worldObj
                    .getCollidingBoundingBoxes(
                        u,
                        u.boundingBox.getOffsetBoundingBox(x + .5 - u.posX, y - u.posY, z + .5 - u.posZ))
                    .isEmpty()) continue;
                u.setPositionAndUpdate(x + .5, y, z + .5);
                break;
            }
        } else if (((a == LEFT || a == RIGHT) && f == 13 || a == COUNTER && f == 7) && valid(u, t)
            && u.canEntityBeSeen(t)) {
                if (u.ranged && a != COUNTER) SolarEffect.dart(u, t);
                else if (u.getDistanceSqToEntity(t) <= 9) t.attackEntityFrom(
                    DamageSource.causeMobDamage(u),
                    (a == COUNTER ? 3 : 1) * (float) u.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue());
            }
        if (u.action() == a && f >= a.length) u.begin(IDLE);
        return Move.face(bearing);
    }
}
