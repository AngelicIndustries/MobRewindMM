package industries.angelic.mobrewindmm.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.client.FrostEffects;

public final class EntityIceBall extends Entity {

    private UUID owner;

    public EntityIceBall(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    @Override
    protected void entityInit() {}

    static void fire(EntityFrostmaw boss, EntityLivingBase target) {
        EntityIceBall ball = new EntityIceBall(boss.worldObj);
        ball.owner = boss.getUniqueID();
        Vec3 origin = EntityIceBreath.mouth(boss, 2, 1.9);
        ball.setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
        Vec3 dir = boss.getLookVec();
        if (target != null) {
            double lead = 0.95 * boss.getDistanceToEntity(target) / 1.6;
            double dx = target.posX - boss.aimX, dz = target.posZ - boss.aimZ;
            if (Math.hypot(dx, dz) > 4) lead = 0;
            dir = Vec3
                .createVectorHelper(
                    target.posX - ball.posX + lead * dx,
                    target.posY + target.height / 2 - ball.posY - 0.25,
                    target.posZ - ball.posZ + lead * dz)
                .normalize();
        }
        ball.motionX = dir.xCoord * 1.6;
        ball.motionY = dir.yCoord * 1.6;
        ball.motionZ = dir.zCoord * 1.6;
        boss.worldObj.spawnEntityInWorld(ball);
        boss.cue("iceballshoot", 2, 0.7F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        moveEntity(motionX, motionY, motionZ);
        rotationYaw = (float) -Math.toDegrees(Math.atan2(motionX, motionZ));
        if (worldObj.isRemote) {
            FrostEffects.ball(this);
            return;
        }
        for (EntityLivingBase victim : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(2, 2, 2))) {
            if (!victim.getUniqueID()
                .equals(owner) && getDistanceSqToEntity(victim) <= 4) FrostEvents.chill(victim, 3, 1);
        }
        if (isCollided || !worldObj.getCollidingBoundingBoxes(this, boundingBox.expand(0.15, 0.15, 0.15))
            .isEmpty()) {
            worldObj.setEntityState(this, (byte) 51);
            setDead();
        } else if (ticksExisted > 50) setDead();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte event) {
        if (event == 51) FrostEffects.shatter(this);
        else super.handleHealthUpdate(event);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (owner != null) {
            tag.setLong("Hi", owner.getMostSignificantBits());
            tag.setLong("Lo", owner.getLeastSignificantBits());
        }
        tag.setInteger("Life", ticksExisted);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        if (tag.hasKey("Hi")) owner = new UUID(tag.getLong("Hi"), tag.getLong("Lo"));
        ticksExisted = tag.getInteger("Life");
    }
}
