package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.mobrewindmm.client.FrostEffects;
import industries.angelic.mobrewindmm.common.item.MMItems;

public final class EntityIceBreath extends Entity {

    private EntityLivingBase caster;
    private ItemStack held;

    public EntityIceBreath(World world) {
        super(world);
        setSize(0.1F, 0.1F);
        noClip = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, -1);
    }

    static Vec3 mouth(EntityLivingBase host, double forward, double height) {
        double yaw = Math.toRadians(host.rotationYaw);
        Vec3 look = host.getLookVec();
        return Vec3.createVectorHelper(
            host.posX - forward * Math.sin(yaw) + look.xCoord,
            host.posY + height + look.yCoord,
            host.posZ + forward * Math.cos(yaw) + look.zCoord);
    }

    public static void begin(EntityLivingBase host) {
        begin(host, 0);
    }

    static EntityIceBreath begin(EntityLivingBase host, int elapsed) {
        EntityIceBreath breath = new EntityIceBreath(host.worldObj);
        breath.ticksExisted = elapsed;
        breath.caster = host;
        breath.held = host.getHeldItem();
        breath.dataWatcher.updateObject(20, host.getEntityId());
        breath.follow();
        if (!host.worldObj.spawnEntityInWorld(breath)) return null;
        if (elapsed == 0) {
            if (host instanceof EntityFrostmaw boss) boss.cue("roar", 4, 1);
            breath.playSound("mobrewindmm:frostmaw.icebreathstart", 1, 0.6F);
        }
        return breath;
    }

    private void follow() {
        boolean boss = caster instanceof EntityFrostmaw;
        Vec3 p = boss ? mouth(caster, 2.3, 2.65)
            : Vec3.createVectorHelper(caster.posX, caster.posY + caster.getEyeHeight() - 0.5, caster.posZ);
        setPositionAndRotation(
            p.xCoord,
            p.yCoord,
            p.zCoord,
            boss ? caster.rotationYawHead : caster.rotationYaw,
            caster.rotationPitch + (boss ? 10 : 0));
    }

    private boolean valid() {
        if (caster == null || !caster.isEntityAlive()
            || caster.worldObj != worldObj
            || worldObj.getEntityByID(caster.getEntityId()) != caster
            || FrostEvents.frozen(caster)) return false;
        if (caster instanceof EntityFrostmaw) {
            EntityFrostmaw boss = (EntityFrostmaw) caster;
            return ticksExisted <= 65 && boss.crystal() && boss.action() == EntityFrostmaw.Action.ICE_BREATH;
        }
        return caster instanceof EntityPlayer && held != null
            && held.getItem() == MMItems.ICE_CRYSTAL
            && ((EntityPlayer) caster).isUsingItem()
            && caster.getHeldItem() == held;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            Entity host = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
            if (host instanceof EntityLivingBase) {
                caster = (EntityLivingBase) host;
                follow();
            }
            FrostEffects.breath(this);
            return;
        }
        if (!valid()) {
            setDead();
            return;
        }
        follow();
        if (ticksExisted <= 10) return;
        Vec3 origin = Vec3.createVectorHelper(posX, posY, posZ);
        for (EntityLivingBase victim : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(10, 10, 10))) {
            if (victim == caster) continue;
            double y = victim.posY + victim.height / 2;
            if (!covers(victim.posX, y, victim.posZ)
                && !(caster instanceof EntityFrostmaw && getDistanceSqToEntity(victim) <= 4)) continue;
            if (worldObj.rayTraceBlocks(origin, Vec3.createVectorHelper(victim.posX, y, victim.posZ)) == null)
                FrostEvents.chill(victim, 1, 0.23F);
        }
        // A player's breath isn't a mob's.
        if (caster instanceof EntityPlayer || worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) freezeWater(origin);
    }

    private boolean covers(double x, double y, double z) {
        double dx = x - posX, dy = y - posY, dz = z - posZ;
        if (dx * dx + dy * dy + dz * dz > 100) return false;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        return Math.abs(MathHelper.wrapAngleTo180_double(yaw - rotationYaw)) <= 22.5
            && Math.abs(pitch - rotationPitch) <= 22.5;
    }

    private void freezeWater(Vec3 origin) {
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY), bz = MathHelper.floor_double(posZ);
        int top = Math.min(worldObj.getHeight() - 2, by + 10);
        for (int x = bx - 10; x <= bx + 10; x++) for (int z = bz - 10; z <= bz + 10; z++) {
            double dx = x + 0.5 - posX, dz = z + 0.5 - posZ;
            if (dx * dx + dz * dz > 100
                || Math.abs(MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-dx, dz)) - rotationYaw)) > 22.5
                || !worldObj.blockExists(x, by, z)) continue;
            for (int y = Math.max(by - 10, 0); y <= top; y++) {
                net.minecraft.block.Block block = worldObj.getBlock(x, y, z);
                if ((block != Blocks.water && block != Blocks.flowing_water) || !worldObj.isAirBlock(x, y + 1, z)
                    || !covers(x + 0.5, y + 0.5, z + 0.5)) continue;
                if (worldObj.rayTraceBlocks(origin, Vec3.createVectorHelper(x + 0.5, y + 1, z + 0.5)) == null)
                    FrostEvents.ice(worldObj, x, y, z);
            }
        }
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
