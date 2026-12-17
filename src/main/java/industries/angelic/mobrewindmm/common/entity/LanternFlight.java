package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.core.Agent;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.core.node.Status;
import industries.angelic.behavioral.core.node.Task;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.Walker;

public final class LanternFlight extends Task<EntityLantern> {

    public static final Behavior<EntityLantern> BEHAVIOR = Behavior
        .builder(Nodes.<EntityLantern>action("puff", LanternFlight::new))
        .motor(FlightMotor.of(FlightMotor.Profile.thrust(0.2F)))
        .build();

    private int clearance = -1;
    private double course;

    private LanternFlight(String path) {
        super(path);
    }

    @Override
    protected Status onTick(Agent<EntityLantern> agent) {
        EntityLantern mob = agent.host();
        if (clearance < 0) course = agent.random()
            .nextDouble() * 2
            * Math.PI;
        if (clearance < 0 || mob.ticksExisted % 5 == 0) clearance = groundDistance(mob);
        int tick = mob.puffTick();
        if (tick >= EntityLantern.PUFF_TICKS) tick = 0;
        if (mob.hurtTime > 0) tick = 0;
        else if (tick > 0 || clearance < 5
            || (clearance < 16 && agent.random()
                .nextInt(13) == 0))
            ++tick;
        mob.setPuffTick(tick);
        double x = mob.motionX, y = mob.motionY, z = mob.motionZ;
        if (clearance >= 2) y -= 0.0055;
        if (tick == EntityLantern.IMPULSE_TICK) {
            mob.puff();
            double lift = 0.2 + 0.2 / Math.max(1, clearance);
            boolean room = clear(mob, 0, 1, 0);
            if (room) y += lift;
            // A puff carries about two blocks sideways. Try alternate exits under overhangs.
            course += (agent.random()
                .nextDouble() - 0.5) * 1.8;
            for (int attempt = 0; attempt < 4; attempt++, course += Math.PI / 2) {
                double dx = Math.cos(course), dz = Math.sin(course);
                if (!clear(mob, dx, room ? lift * 5 : 0, dz) || !clear(mob, 2 * dx, room ? lift * 9 : 0, 2 * dz))
                    continue;
                x += dx * 0.2;
                z += dz * 0.2;
                break;
            }
        }
        request(agent, Walker.MOVE, Move.launch(x, y, z));
        return Status.RUNNING;
    }

    private static boolean clear(EntityLantern mob, double x, double y, double z) {
        return mob.worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox.getOffsetBoundingBox(x, y, z))
            .isEmpty();
    }

    private static int groundDistance(EntityLantern mob) {
        int x = MathHelper.floor_double(mob.posX), z = MathHelper.floor_double(mob.posZ);
        int y = MathHelper.floor_double(mob.boundingBox.minY);
        int air = 0;
        while (air < 16 && y > 0 && mob.worldObj.isAirBlock(x, --y, z)) ++air;
        return air;
    }
}
