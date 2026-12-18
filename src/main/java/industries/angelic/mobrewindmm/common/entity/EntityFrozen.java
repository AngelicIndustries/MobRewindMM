package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import industries.angelic.mobrewindmm.config.FrostmawConfig;

/** A tracked, short-lived controller. Never change a player's capabilities or a mob's AI flags. */
public final class EntityFrozen extends Entity {

    private static final String KEY = "mobrewindmm.Frozen";
    private EntityLivingBase host;
    private float yaw, pitch;

    public EntityFrozen(World world) {
        super(world);
        setSize(0.1F, 0.1F);
        noClip = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, -1);
    }

    static EntityFrozen find(EntityLivingBase victim) {
        NBTTagCompound tag = victim.getEntityData();
        if (!tag.hasKey(KEY)) return null;
        Entity e = victim.worldObj.getEntityByID(tag.getInteger(KEY));
        if (e instanceof EntityFrozen && !e.isDead && ((EntityFrozen) e).host == victim) return (EntityFrozen) e;
        tag.removeTag(KEY);
        return null;
    }

    static void apply(EntityLivingBase victim) {
        EntityFrozen ice = new EntityFrozen(victim.worldObj);
        ice.setPosition(victim.posX, victim.posY, victim.posZ);
        ice.dataWatcher.updateObject(20, victim.getEntityId());
        if (victim.worldObj.spawnEntityInWorld(ice)) {
            ice.attach(victim);
            if (victim instanceof EntityPlayer) ((EntityPlayer) victim).clearItemInUse();
            victim.playSound("mobrewindmm:frostmaw.frozencrash", 1, 1);
        }
    }

    private void attach(EntityLivingBase victim) {
        host = victim;
        host.getEntityData()
            .setInteger(KEY, getEntityId());
        yaw = host.rotationYaw;
        pitch = host.rotationPitch;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote && host == null) {
            Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
            if (e instanceof EntityLivingBase) attach((EntityLivingBase) e);
            else return;
        }
        if (host == null || host.worldObj != worldObj
            || !host.isEntityAlive()
            || host.isBurning()
            || !worldObj.isRemote && ticksExisted >= FrostmawConfig.freezeDuration) {
            setDead();
            return;
        }
        host.motionX = host.motionZ = 0;
        host.motionY = Math.min(0, host.motionY);
        host.prevRotationYaw = host.rotationYaw = yaw;
        host.prevRotationYawHead = host.rotationYawHead = yaw;
        host.prevRotationPitch = host.rotationPitch = pitch;
        // The tracked controller's X/Z are rounded to 1/32 on clients. Snapping to those
        // coordinates also passes eye Y to a feet-Y teleport, adding yOffset on every correction.
        if (!worldObj.isRemote && !host.isRiding() && host.getDistanceSq(posX, host.posY, posZ) > 0.0001) {
            if (host instanceof EntityPlayer) host.setPositionAndUpdate(posX, host.posY, posZ);
            else host.setPosition(posX, host.posY, posZ);
        }
        setPosition(posX, host.boundingBox.minY, posZ);
        if (worldObj.isRemote) worldObj.spawnParticle(
            "snowshovel",
            posX + rand.nextGaussian() * host.width / 2,
            posY + rand.nextFloat() * host.height,
            posZ + rand.nextGaussian() * host.width / 2,
            0,
            0,
            0);
    }

    @Override
    public void setDead() {
        if (host != null && host.getEntityData()
            .getInteger(KEY) == getEntityId()) {
            host.getEntityData()
                .removeTag(KEY);
            if (!worldObj.isRemote) playSound("mobrewindmm:frostmaw.frozencrash", 1, 1.2F);
        }
        super.setDead();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        setDead();
    }
}
