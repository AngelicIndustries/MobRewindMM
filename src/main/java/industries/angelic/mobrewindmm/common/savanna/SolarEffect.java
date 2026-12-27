package industries.angelic.mobrewindmm.common.savanna;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.mobrewindmm.config.CompatibilityConfig;

/** One tracked cast. Only the server selects hits and publishes the clipped beam endpoint. */
public final class SolarEffect extends Entity {

    public static final int STRIKE = 1, BEAM = 2, FLARE = 3, NOVA = 4, DART = 5;
    private EntityLivingBase caster;

    public SolarEffect(World w) {
        super(w);
        setSize(.25F, .25F);
        ignoreFrustumCheck = true;
        noClip = true;
    }

    private SolarEffect(EntityLivingBase user, int type) {
        this(user.worldObj);
        caster = user;
        dataWatcher.updateObject(20, type);
        dataWatcher.updateObject(21, user.getEntityId());
        setPosition(user.posX, user.boundingBox.minY + user.height * .55, user.posZ);
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, 0F);
        dataWatcher.addObject(24, 0F);
        dataWatcher.addObject(25, 0F);
    }

    public int kind() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public int age() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    public Vec3 end() {
        return Vec3.createVectorHelper(
            posX + dataWatcher.getWatchableObjectFloat(23),
            posY + dataWatcher.getWatchableObjectFloat(24),
            posZ + dataWatcher.getWatchableObjectFloat(25));
    }

    public Entity source() {
        return worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(21));
    }

    public static Vec3 eye(EntityLivingBase e) {
        return Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ);
    }

    static boolean strike(EntityLivingBase u, double x, double y, double z) {
        World w = u.worldObj;
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), by = MathHelper.floor_double(y);
        if (!w.blockExists(bx, by, bz)) return false;
        while (by > 0 && w.isAirBlock(bx, by - 1, bz)) by--;
        if (by <= 0 || !w.canBlockSeeTheSky(bx, by, bz)) return false;
        SolarEffect s = new SolarEffect(u, STRIKE);
        s.setPosition(bx + .5, by + .02, bz + .5);
        if (!w.spawnEntityInWorld(s)) return false;
        s.playSound("mobrewindmm:sunstrike", 1.5F, 1);
        return true;
    }

    static boolean cast(EntityLivingBase u, int type) {
        SolarEffect effect = new SolarEffect(u, type);
        if (!u.worldObj.spawnEntityInWorld(effect)) return false;
        effect.playSound(
            "mobrewindmm:" + (type == BEAM ? "laser" : type == NOVA ? "supernova.start" : "umvuthi.attack"),
            2,
            1);
        return true;
    }

    static void dart(EntityLivingBase u, EntityLivingBase t) {
        SolarEffect dart = new SolarEffect(u, DART);
        Vec3 v = dart.position()
            .subtract(Vec3.createVectorHelper(t.posX, t.posY + t.height * .5, t.posZ))
            .normalize();
        dart.motionX = v.xCoord * 1.5;
        dart.motionY = v.yCoord * 1.5;
        dart.motionZ = v.zCoord * 1.5;
        u.worldObj.spawnEntityInWorld(dart);
    }

    private Vec3 position() {
        return Vec3.createVectorHelper(posX, posY, posZ);
    }

    private boolean eligible(EntityLivingBase other) {
        if (other == caster || !other.isEntityAlive()
            || other instanceof EntityPlayer p && p.capabilities.disableDamage) return false;
        if (other instanceof Umvuthana u) {
            if (caster instanceof Umvuthana ally && u.pet() == ally.pet()) return false;
            if (caster.getUniqueID()
                .equals(u.owner)) return false;
        }
        if (caster instanceof Umvuthana u && other.getUniqueID()
            .equals(u.owner)) return false;
        return !(caster instanceof EntityPlayer player && other instanceof EntityPlayer target
            && !player.canAttackPlayer(target));
    }

    private void hurt(EntityLivingBase t, float damage, boolean burn) {
        DamageSource src = caster instanceof EntityPlayer player ? DamageSource.causePlayerDamage(player)
            : DamageSource.causeMobDamage(caster);
        // The elemental rejects non-fire hits before the beam can ignite it.
        if (kind() == BEAM && CompatibilityConfig.solarBeamQuicksilver
            && "ThaumicConcilium.QuicksilverElemental".equals(EntityList.getEntityString(t))) src.setFireDamage();
        if (t.attackEntityFrom(src, damage) && burn) t.setFire(5);
    }

    private void ray(boolean dart) {
        double length = caster instanceof Umvuthi ? 30 : 20;
        Vec3 dir = caster.getLookVec();
        if (!dart) {
            Vec3 origin = eye(caster);
            setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
        }
        Vec3 a = position(), b = dart ? a.addVector(motionX, motionY, motionZ)
            : a.addVector(dir.xCoord * length, dir.yCoord * length, dir.zCoord * length);
        // 1.7.10 moves the start vector during block tracing. Keep a intact for entity hits.
        MovingObjectPosition block = worldObj.rayTraceBlocks(position(), b);
        if (block != null) b = block.hitVec;
        double dx = b.xCoord - posX, dy = b.yCoord - posY, dz = b.zCoord - posZ;
        dataWatcher.updateObject(23, (float) dx);
        dataWatcher.updateObject(24, (float) dy);
        dataWatcher.updateObject(25, (float) dz);
        EntityLivingBase first = null;
        double nearest = Double.MAX_VALUE;
        for (EntityLivingBase t : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            boundingBox.addCoord(dx, dy, dz)
                .expand(1, 1, 1))) {
            if (!eligible(t)) continue;
            double width = dart ? .12 : .5;
            AxisAlignedBB box = t.boundingBox.expand(width, width, width);
            MovingObjectPosition hit = box.calculateIntercept(a, b);
            if (hit == null && !box.isVecInside(a)) continue;
            if (!dart) {
                if (age() > 20) hurt(t, t.isImmuneToFire() ? 1.5F : 2.5F, true);
            } else {
                double d = box.isVecInside(a) ? 0 : a.squareDistanceTo(hit.hitVec);
                if (d < nearest) {
                    first = t;
                    nearest = d;
                }
            }
        }
        if (dart) {
            if (first != null) {
                hurt(first, 2, false);
                first.addPotionEffect(new PotionEffect(Potion.poison.id, 100));
            }
            if (first != null || block != null || age() > 40) setDead();
            else {
                setPosition(b.xCoord, b.yCoord, b.zCoord);
                motionY -= .03;
            }
        }
    }

    private void area(double radius, boolean pull) {
        boolean strike = kind() == STRIKE, flare = kind() == FLARE;
        double tall = strike ? 32 : radius;
        for (EntityLivingBase t : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(radius, tall, radius))) {
            if (!eligible(t)) continue;
            double x = t.posX - posX, z = t.posZ - posZ, y = t.posY - posY;
            double d = Math.sqrt(x * x + z * z);
            if (strike ? (y < -.55 || d > radius) : getDistanceSqToEntity(t) > radius * radius) continue;
            if (pull || flare) {
                double force = (pull ? -.08 : caster instanceof Umvuthi ? 3 : 1.8) / Math.max(d, .1);
                t.addVelocity(x * force, pull ? .02 : .3, z * force);
                t.velocityChanged = true;
            }
            if (!pull) hurt(t, flare ? 2 : (strike ? 2 : 4) * (t.isImmuneToFire() ? 1 : 2), !flare);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        if (kind() == STRIKE && age() >= 41) {
            // Only the scorch remains. No more hits, tracking updates or dependency on the caster.
            if (ticksExisted >= 1243 || ticksExisted % 20 == 0 && !worldObj.canBlockSeeTheSky(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ))) setDead();
            return;
        }
        if (caster == null || caster.worldObj != worldObj
            || !caster.isEntityAlive()
            || worldObj.getEntityByID(caster.getEntityId()) != caster) {
            setDead();
            return;
        }
        int t = age() + 1;
        dataWatcher.updateObject(22, t);
        switch (kind()) {
            case STRIKE -> {
                if (t == 35) area(3, false);
            }
            case BEAM -> {
                ray(false);
                if (t > (caster instanceof Umvuthi ? 86 : 75)) setDead();
            }
            case DART -> ray(true);
            case NOVA -> {
                if (t == 30) playSound("mobrewindmm:supernova.blackhole", 2, 1.2F);
                if (t <= 44) {
                    setPosition(caster.posX, caster.posY + caster.height * .55, caster.posZ);
                    area(10.5, true);
                } else if (t <= 84) {
                    if (t == 45) playSound("mobrewindmm:supernova.end", 3, 1);
                    area(5 * Math.sqrt((t - 44) / 40D), false);
                } else setDead();
            }
            case FLARE -> {
                int start = caster instanceof Umvuthi ? 1 : 12;
                setPosition(caster.posX, caster.posY + caster.height * .5, caster.posZ);
                if (t == start) area(caster instanceof Umvuthi ? 4 : 3.2, false);
                if (t > start + 8) setDead();
            }
            default -> setDead();
        }
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound n) {
        return false;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {}
}
