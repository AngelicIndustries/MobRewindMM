package industries.angelic.mobrewindmm.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.client.NagaEffects;

public final class EntityPoisonBall extends Entity {

    static final double GRAVITY = 0.05;
    private EntityLivingBase caster;
    private UUID owner;
    public double lastVX, lastVY, lastVZ;

    public EntityPoisonBall(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    void launch(EntityLivingBase source, double x, double y, double z, double dx, double dy, double dz) {
        caster = source;
        owner = source.getUniqueID();
        setPosition(x, y, z);
        lastVX = motionX = dx;
        lastVY = motionY = dy;
        lastVZ = motionZ = dz;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (owner != null) {
            tag.setLong("CasterHi", owner.getMostSignificantBits());
            tag.setLong("CasterLo", owner.getLeastSignificantBits());
        }
        tag.setInteger("Life", ticksExisted);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        if (tag.hasKey("CasterHi")) owner = new UUID(tag.getLong("CasterHi"), tag.getLong("CasterLo"));
        ticksExisted = tag.getInteger("Life");
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        lastVX = motionX;
        lastVY = motionY;
        lastVZ = motionZ;
        motionY -= GRAVITY;
        moveEntity(motionX, motionY, motionZ);
        rotationYaw = (float) -Math.toDegrees(Math.atan2(motionX, motionZ));
        if (worldObj.isRemote) {
            NagaEffects.trail(this);
            return;
        }
        if (caster == null && owner != null) {
            for (EntityLivingBase entity : worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(64, 64, 64)))
                if (entity.getUniqueID()
                    .equals(owner)) {
                        caster = entity;
                        break;
                    }
        }
        poison(1, 1);
        if (isCollided || !worldObj.getCollidingBoundingBoxes(this, boundingBox.expand(0.1, 0.1, 0.1))
            .isEmpty()) {
            worldObj.setEntityState(this, (byte) 69);
            playSound("mobrewindmm:naga.acidhit", 1, 1);
            poison(2, 0);
            setDead();
        } else if (ticksExisted > 50) setDead();
    }

    private void poison(int range, int level) {
        for (EntityLivingBase victim : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(range, range, range))) {
            if (victim instanceof EntityNaga || victim.getUniqueID()
                .equals(owner) || getDistanceSqToEntity(victim) > range * range) continue;
            if (victim.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, caster), 3))
                victim.addPotionEffect(new PotionEffect(Potion.poison.id, 80, level));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == 69) NagaEffects.impact(this);
        else super.handleHealthUpdate(status);
    }
}
