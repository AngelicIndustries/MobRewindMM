package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

final class GrottolRailTrip {

    // S is a run of straight track, L/R are turns and U is a reversal.
    private static final String ROUTE = "SLSLRLLSLSLSLRLLSLSLSUSLSLSUSLSLSLRLLSLSLSUSLSLSUSLS";
    private final StringBuilder turns = new StringBuilder(ROUTE.length());
    private int x, z, dx, dz, ticks;
    private boolean started;

    static int rail(EntityMinecart cart) {
        World world = cart.worldObj;
        int x = MathHelper.floor_double(cart.posX), z = MathHelper.floor_double(cart.posZ);
        int y = MathHelper.floor_double(cart.posY);
        if (world.getBlock(x, y - 1, z) instanceof BlockRailBase) --y;
        Block track = world.getBlock(x, y, z);
        return track instanceof BlockRailBase ? ((BlockRailBase) track).getBasicRailMetadata(world, cart, x, y, z) : -1;
    }

    void tick(EntityGrottol mob, EntityMinecart cart) {
        int track = rail(cart);
        if (track < 0) {
            clear();
            if (cart.onGround) mob.mountEntity(null);
            return;
        }
        int cx = MathHelper.floor_double(cart.posX), cz = MathHelper.floor_double(cart.posZ);
        if ((mob.skin() & 2) == 0 && visit(cx, cz)) {
            mob.setSkin(mob.skin() | 2);
            mob.worldObj.setEntityState(mob, EntityGrottol.MUSIC);
        }
        // Apply horizontal drive only. The cart still owns slopes, rail speed limits and collisions.
        double speed = Math.sqrt(cart.motionX * cart.motionX + cart.motionZ * cart.motionZ);
        if (speed < 0.001) {
            if (ticks > 3 && cart.onGround) {
                mob.mountEntity(null);
                clear();
                return;
            }
            boolean eastWest = track == 1 || track == 2 || track == 3;
            double direction = track == 3 || track == 4 || track == 7 || track == 8 ? -1 : 1;
            cart.motionX = eastWest ? direction * 0.4 : 0;
            cart.motionZ = eastWest ? 0 : direction * 0.4;
        } else {
            cart.motionX *= 0.4 / speed;
            cart.motionZ *= 0.4 / speed;
        }
        ticks++;
    }

    boolean visit(int nextX, int nextZ) {
        int ax = nextX - x, az = nextZ - z;
        if (started && ax == 0 && az == 0) return false;
        x = nextX;
        z = nextZ;
        if (!started || Math.abs(ax) + Math.abs(az) != 1) {
            started = true;
            dx = dz = 0;
            turns.setLength(0);
            return false;
        }
        int cross = dx * az - dz * ax;
        int dot = dx * ax + dz * az;
        dx = ax;
        dz = az;
        if (cross == 0 && dot == 0) return false;
        char turn = cross > 0 ? 'R' : cross < 0 ? 'L' : dot < 0 ? 'U' : 'S';
        if (turn == 'S' && turns.length() > 0 && turns.charAt(turns.length() - 1) == 'S') return false;
        if (turns.length() == ROUTE.length()) turns.deleteCharAt(0);
        turns.append(turn);
        return ROUTE.contentEquals(turns);
    }

    void clear() {
        started = false;
        ticks = 0;
        turns.setLength(0);
    }

    void write(NBTTagCompound tag) {
        if (!started) return;
        tag.setIntArray("Rail", new int[] { x, z, dx, dz, ticks });
        tag.setString("Turns", turns.toString());
    }

    void read(NBTTagCompound tag) {
        clear();
        int[] rail = tag.getIntArray("Rail");
        String route = tag.getString("Turns");
        if (rail.length != 5 || route.length() > ROUTE.length()) return;
        started = true;
        x = rail[0];
        z = rail[1];
        dx = rail[2];
        dz = rail[3];
        ticks = rail[4];
        turns.append(route);
    }
}
