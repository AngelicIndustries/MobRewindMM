package industries.angelic.mobrewindmm.common.wrought;

import static com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut.*;

import net.ilexiconn.llibrary.server.animation.Animation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;

import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Look;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Walker;

final class WroughtBrain extends Task<EntityWroughtnaut> {

    private int stomp, sinceChop;

    private WroughtBrain(String path) {
        super(path);
    }

    static Behavior<EntityWroughtnaut> behavior() {
        return Behavior.builder(Nodes.<EntityWroughtnaut>action("guard", WroughtBrain::new))
            .walk(WalkProfile.NATURAL.withTurnRate(30))
            .fullDetail()
            .build();
    }

    private static boolean hidden(EntityPlayer player) {
        return player.capabilities.disableDamage || player.isInvisible() || player.isPotionActive(Potion.invisibility);
    }

    private static EntityPlayer closest(EntityWroughtnaut boss) {
        EntityPlayer best = null;
        double distance = 16 * 16;
        for (EntityPlayer player : boss.worldObj.playerEntities) {
            if (!player.isEntityAlive() || hidden(player)) continue;
            double d = boss.getDistanceSqToEntity(player);
            if (d >= distance || player.isSneaking() && d >= 12.8 * 12.8 || !boss.canEntityBeSeen(player)) continue;
            best = player;
            distance = d;
        }
        return best;
    }

    @Override
    protected Status onTick(Agent<EntityWroughtnaut> agent) {
        EntityWroughtnaut boss = agent.host();
        if (!boss.isEntityAlive()) return Status.RUNNING;
        EntityLivingBase target = boss.getAttackTarget();
        if (target == null || !target.isEntityAlive()
            || target.worldObj != boss.worldObj
            || boss.getDistanceSqToEntity(target) > 256
            || target instanceof EntityPlayer p && hidden(p)) {
            target = closest(boss);
            boss.setAttackTarget(target);
        }
        request(agent, Walker.MOVE, select(agent, boss, target));
        return Status.RUNNING;
    }

    private Move select(Agent<EntityWroughtnaut> agent, EntityWroughtnaut b, EntityLivingBase t) {
        Animation act = b.getAnimation();
        int frame = b.getAnimationTick();
        Move still = Move.face(b.rotationYaw);
        Wrought.State state = (Wrought.State) b;
        // Finish the current animation, then retaliate even if the thief is invisible.
        int delay = state.mm$spinDelay();
        if (act == NO_ANIMATION && delay > 0) {
            state.mm$spinDelay(delay - 1);
            if (delay == 1) {
                b.swingDirection = b.getRNG()
                    .nextBoolean();
                Wrought.start(b, Wrought.THIRD);
            }
            return still;
        }
        if (t == null) {
            if (!b.isActive() || act != NO_ANIMATION) return still;
            double x = b.getRestPosX() + .5, z = b.getRestPosZ() + .5, y = b.getRestPosY();
            if (state.mm$alwaysActive()) {
                if (b.frame % 120 == 0) return Move.face(
                    b.rotationYaw + b.getRNG()
                        .nextInt(91) - 45);
                return still;
            }
            if (b.getDistanceSq(x, y, z) >= 36) {
                if (b.frame % 20 != 0 || b.getNavigator()
                    .getPathToXYZ(x, y, z) != null) return Move.toward(x, y, z, .2F);
                b.onSpawn();
            }
            b.setActive(false);
            Wrought.start(b, DEACTIVATE_ANIMATION);
            return still;
        }
        double dx = t.posX - b.posX, dz = t.posZ - b.posZ, dy = t.posY - b.posY, d = dx * dx + dz * dz;
        float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (!b.isActive()) {
            if (act == NO_ANIMATION && d <= 4.5 * 4.5) Wrought.wake(b);
            return still;
        }
        int lock = act == ATTACK_ANIMATION ? 23
            : act == Wrought.SECOND ? 7 : act == Wrought.THIRD ? 22 : act == VERTICAL_ATTACK_ANIMATION ? 21 : 0;
        if (act != NO_ANIMATION && frame >= lock) return still;
        request(agent, Walker.LOOK, Look.at(t.posX, t.posY + t.getEyeHeight(), t.posZ));
        if (act != NO_ANIMATION) return Move.face(bearing);
        boolean canStomp = stomp++ > 200 && d + dy * dy < 36;
        if (dy >= -1 && dy <= 3) {
            if (d + dy * dy < 12.25 && Math.abs(MathHelper.wrapAngleTo180_float(bearing - b.renderYawOffset)) < 90
                && (!canStomp || b.getRNG()
                    .nextFloat() < .667F)) {
                float fraction = b.getHealth() / b.getMaxHealth();
                boolean chop = sinceChop > 5 - 2 * fraction || b.getRNG()
                    .nextFloat() < .18F;
                sinceChop = chop ? 0 : sinceChop + 1;
                Wrought.start(b, chop ? VERTICAL_ATTACK_ANIMATION : ATTACK_ANIMATION);
                return Move.face(bearing);
            }
            if (canStomp) {
                stomp = 1;
                sinceChop++;
                Wrought.start(b, STOMP_ATTACK_ANIMATION);
                return still;
            }
        }
        return d < 4 ? Move.face(bearing) : Move.toward(t.posX, t.posY, t.posZ, .2F);
    }
}
