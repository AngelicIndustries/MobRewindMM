package industries.angelic.mobrewindmm.common.savanna;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public final class Umvuthi extends Umvuthana implements IBossDisplayData {

    private NBTTagCompound paid = new NBTTagCompound();
    float lost;
    int laser, nova, summon, heal;
    float facing;

    public Umvuthi(World world) {
        super(world);
        isImmuneToFire = true;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        motionX = motionZ = 0;
        super.moveEntityWithHeading(0, 0);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        renderYawOffset = prevRenderYawOffset = worldObj.isRemote ? rotationYaw : facing;
    }

    boolean paid(EntityPlayer p) {
        return paid.getBoolean(
            p.getUniqueID()
                .toString());
    }

    void bless(EntityPlayer p) {
        paid.setBoolean(
            p.getUniqueID()
                .toString(),
            true);
        Blessing.grant(p);
        begin(Act.BLESS);
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float damage) {
        if (src.getEntity() == this) return false;
        if (Blessing.shielded(this) && src != DamageSource.outOfWorld) {
            if (src.getEntity() != null) playSound("random.anvil_land", .4F, 2);
            return false;
        }
        float health = getHealth();
        if (!super.attackEntityFrom(src, damage)) return false;
        lost += Math.max(0, health - getHealth());
        heal = 75;
        if (action() == Act.BLESS || action() == Act.DRUM) begin(Act.IDLE);
        return true;
    }

    void choose(EntityLivingBase t) {
        if (lost >= 45 && worldObj.getEntitiesWithinAABB(Crane.class, boundingBox.expand(40, 40, 40))
            .size() < 3) {
            lost = 0;
            begin(Act.CRANES);
            return;
        }
        if (t == null) {
            if (heal <= 0) heal(.3F);
            if (rand.nextInt(400) == 0) begin(Act.DRUM);
            return;
        }
        double dist = getDistanceToEntity(t);
        float angle = Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(GroveBrain.yaw(this, t) - facing));
        boolean second = getHealth() <= getMaxHealth() * .6F, shield = Blessing.shielded(this);
        if (rollGuards(dist, shield)) {
            summon = 200;
            begin(Act.GUARDS);
        } else if (second && laser <= 0 && angle < 60 && dist < 30 && canEntityBeSeen(t)) {
            laser = 230;
            begin(Act.BEAM);
        } else if (second && !shield && nova <= 0 && dist <= 10.5) {
            nova = 230;
            begin(Act.NOVA);
        } else if (dist < 4 || dist <= 6 && (posX - t.posX) * t.motionX + (posZ - t.posZ) * t.motionZ > 0)
            begin(Act.FLARE);
        else if (delay <= 0) {
            delay = (int) (50 - 20 * Math.min(1, (1 - getHealth() / getMaxHealth()) / .6F));
            begin(Act.STRIKE);
        }
    }

    private boolean rollGuards(double dist, boolean shield) {
        return summon <= 0 && (dist > 5.5 || shield)
            && rand.nextInt(80) == 0
            && worldObj.getEntitiesWithinAABB(Umvuthana.class, boundingBox.expand(50, 50, 50))
                .size() < 5;
    }

    void cast(Act a, int f, EntityLivingBase target) {
        if (a == Act.STRIKE && f == 9 && target != null && canEntityBeSeen(target))
            SolarEffect.strike(this, target.posX + target.motionX * 35, target.posY, target.posZ + target.motionZ * 35);
        if (a == Act.BEAM && f == 4 && target != null) SolarEffect.cast(this, SolarEffect.BEAM);
        if (a == Act.FLARE && f == 12) SolarEffect.cast(this, SolarEffect.FLARE);
        if (a == Act.NOVA && f == 1) SolarEffect.cast(this, SolarEffect.NOVA);
        if ((a == Act.CRANES || a == Act.GUARDS) && f % 17 == 6) {
            Umvuthana ally = a == Act.CRANES ? new Crane(worldObj) : new Umvuthana(worldObj);
            double r = Math.toRadians(facing - 55 + 55 * (f / 17));
            ally.leader = getUniqueID();
            ally.setLocationAndAngles(posX - 1.6 * Math.sin(r), posY + 1.8, posZ + 1.6 * Math.cos(r), facing, 0);
            ally.motionX = -.68 * Math.sin(r);
            ally.motionY = .5;
            ally.motionZ = .68 * Math.cos(r);
            ally.begin(Act.EMERGE);
            if (!ally.crane()) ally.setAttackTarget(target);
            worldObj.spawnEntityInWorld(ally);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setTag("Paid", paid);
        n.setFloat("Lost", lost);
        n.setFloat("Facing", facing);
        n.setInteger("Laser", laser);
        n.setInteger("Nova", nova);
        n.setInteger("Summon", summon);
        n.setInteger("Heal", heal);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        paid = n.getCompoundTag("Paid");
        lost = n.getFloat("Lost");
        facing = n.getFloat("Facing");
        laser = n.getInteger("Laser");
        nova = n.getInteger("Nova");
        summon = n.getInteger("Summon");
        heal = n.getInteger("Heal");
    }
}
