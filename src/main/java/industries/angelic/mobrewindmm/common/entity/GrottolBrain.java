package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Angles;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.core.steer.ContextMap;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Walker;
import industries.angelic.behavioral.entity.act.Obstacles;

public final class GrottolBrain extends Task<EntityGrottol> {

    public static final Behavior<EntityGrottol> BEHAVIOR = Behavior
        .builder(Nodes.<EntityGrottol>action("escape", GrottolBrain::new))
        .walk(WalkProfile.NATURAL.withTurnRate(45))
        .fullDetail()
        .build();

    private static final Ground GROUND = Ground.walker()
        .sized(0.9F, 1.2F)
        .withRails(true)
        .withMaxDrop(2);
    private final ContextMap directions = new ContextMap(16);
    private EntityMinecart cart;
    private int blocked;
    private int stroll;
    private float heading;

    private GrottolBrain(String path) {
        super(path);
    }

    @Override
    protected Status onTick(Agent<EntityGrottol> agent) {
        EntityGrottol mob = agent.host();
        if (mob.ridingEntity != null) {
            cart = null;
            mob.fleeing = 0;
            mob.setAction(0);
        } else if (mob.action() > 0) {
            if (!mob.canDig()) mob.setAction(0);
            else {
                int left = mob.action() - 1;
                if ((EntityGrottol.DIG_TICKS - left) % 4 == 3) {
                    mob.playSound(
                        "dig.sand",
                        1,
                        0.8F + mob.getRNG()
                            .nextFloat() * 0.4F);
                    mob.worldObj.setEntityState(mob, EntityGrottol.DIG_DUST);
                }
                mob.setAction(left);
                if (left == 0) mob.setDead();
            }
        } else {
            EntityPlayer threat = threat(mob);
            if (threat == null) relax(agent);
            else escape(agent, threat);
        }
        return Status.RUNNING;
    }

    private static EntityPlayer threat(EntityGrottol mob) {
        EntityPlayer closest = null;
        double distance = 16 * 16;
        for (EntityPlayer player : mob.worldObj.playerEntities) {
            if (player.capabilities.disableDamage || !player.isEntityAlive()
                || player.isInvisible()
                || Math.abs(player.posY - mob.posY) > 4) continue;
            double d = mob.getDistanceSqToEntity(player);
            if (d < distance && mob.canEntityBeSeen(player)) {
                distance = d;
                closest = player;
            }
        }
        return closest;
    }

    private void escape(Agent<EntityGrottol> agent, EntityPlayer threat) {
        EntityGrottol mob = agent.host();
        mob.safeTicks = 0;
        mob.setAction(0);
        stroll = 0;
        if (mob.fleeing >= 2) {
            if (cart != null && (!usable(cart) || mob.getDistanceSqToEntity(cart) > 144)) cart = null;
            if (cart == null && (mob.fleeing == 2 || mob.ticksExisted % 5 == 0)) cart = nearestCart(mob);
        }
        if (cart != null && mob.getDistanceSqToEntity(cart) <= 1.45 * 1.45) {
            mob.mountEntity(cart);
            cart = null;
            blocked = 0;
            mob.fleeing = 0;
            return;
        }
        if ((mob.fleeing >= 55 || blocked >= 5) && mob.canDig()) {
            mob.setAction(EntityGrottol.DIG_TICKS);
            blocked = 0;
            cart = null;
            return;
        }
        mob.fleeing = Math.min(55, mob.fleeing + 1);
        float away = Angles.yawToward(mob.posX - threat.posX, mob.posZ - threat.posZ);
        float target = cart == null ? away : Angles.yawToward(cart.posX - mob.posX, cart.posZ - mob.posZ);
        float speed = cart != null || mob.getDistanceSqToEntity(threat) >= 49 ? 0.5F : 0.7F;
        if (steer(agent, target, speed)) blocked = 0;
        else blocked++;
    }

    private void relax(Agent<EntityGrottol> agent) {
        EntityGrottol mob = agent.host();
        blocked = 0;
        cart = null;
        if (mob.safeTicks < 50) mob.safeTicks++;
        if (mob.safeTicks == 50) mob.fleeing = 0;
        if (mob.action() < 0) {
            mob.setAction(mob.action() + 1);
            int frame = EntityGrottol.IDLE_TICKS + mob.action();
            if (frame == 28 || frame == 33) mob.playSound("dig.stone", 0.5F, 1.4F);
        } else if (stroll > 0) {
            --stroll;
            if (!steer(agent, heading, 0.3F)) stroll = 0;
        } else if (agent.random()
            .nextInt(180) == 0) mob.setAction(-EntityGrottol.IDLE_TICKS);
        else if (agent.random()
            .nextInt(120) == 0) {
                heading = agent.random()
                    .nextFloat() * 360;
                stroll = 15 + agent.random()
                    .nextInt(25);
            }
    }

    private boolean steer(Agent<EntityGrottol> agent, float yaw, float speed) {
        directions.clear();
        directions.addInterest(yaw, 1F, 110F);
        Obstacles.mark(directions, agent.host(), GROUND, 1.2);
        float chosen = directions.resolve(0.1F);
        if (Float.isNaN(chosen)) return false;
        request(agent, Walker.MOVE, Move.heading(chosen, speed));
        return true;
    }

    private static boolean usable(EntityMinecart cart) {
        return !cart.isDead && cart.getMinecartType() == 0
            && cart.riddenByEntity == null
            && GrottolRailTrip.rail(cart) >= 0;
    }

    private static EntityMinecart nearestCart(EntityGrottol mob) {
        EntityMinecart best = null;
        double nearest = Double.MAX_VALUE;
        for (EntityMinecart candidate : mob.worldObj
            .getEntitiesWithinAABB(EntityMinecart.class, mob.boundingBox.expand(8, 4, 8))) {
            double d = mob.getDistanceSqToEntity(candidate);
            if (d < nearest && usable(candidate) && mob.canEntityBeSeen(candidate)) {
                best = candidate;
                nearest = d;
            }
        }
        return best;
    }
}
