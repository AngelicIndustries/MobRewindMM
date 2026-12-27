package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.client.FrostParticle;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.config.FrostmawConfig;

public final class EntityFrostmaw extends EntityCreature implements IMob {

    public enum Action {

        NONE(0),
        ACTIVATE(118),
        ACTIVATE_NO_CRYSTAL(100),
        DEACTIVATE(25),
        SWIPE(28),
        SWIPE_TWICE(57),
        ICE_BREATH(92),
        ICE_BALL(50),
        SLAM(113),
        DODGE(15),
        LAND(14),
        ROAR(76),
        DIE(74);

        public final int duration;

        Action(int ticks) {
            duration = ticks;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private static final int STATE = 20, AWAKE = 1, CRYSTAL = 2, LEFT = 4, ALWAYS = 8;
    private static final int ENGAGED = 1 << 16;
    int idle, breathDelay, ballDelay, slamDelay, pressure;
    boolean followDodge, landing;
    float leap;
    double aimX, aimZ;
    private EntityItem rolled;
    private ItemStack reward;
    @SideOnly(Side.CLIENT)
    public float[] feet;
    @SideOnly(Side.CLIENT)
    public Vec3 mouth, leftHand, rightHand, lastLeft, lastRight;

    public EntityFrostmaw(World world) {
        super(world);
        setSize(4, 4);
        stepHeight = 1;
        experienceValue = 60;
        rotationYaw = rotationYawHead = renderYawOffset = rand.nextFloat() * 360;
        func_110163_bv();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATE, CRYSTAL);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(250);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(50);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(10);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public float getEyeHeight() {
        return height * 0.98F;
    }

    // Flags and action occupy the low byte, frame the next byte and combat status bit 16.
    private int state() {
        return dataWatcher.getWatchableObjectInt(STATE);
    }

    private void flag(int bit, boolean yes) {
        dataWatcher.updateObject(STATE, yes ? state() | bit : state() & ~bit);
    }

    public boolean awake() {
        return (state() & AWAKE) != 0;
    }

    public boolean engaged() {
        return awake() && (state() & ENGAGED) != 0;
    }

    public boolean crystal() {
        return (state() & CRYSTAL) != 0;
    }

    public boolean left() {
        return (state() & LEFT) != 0;
    }

    boolean always() {
        return (state() & ALWAYS) != 0;
    }

    public void setCrystal(boolean present) {
        flag(CRYSTAL, present);
    }

    public int frame() {
        return state() >>> 8 & 255;
    }

    public Action action() {
        return ACTIONS[state() >> 4 & 15];
    }

    void pose(Action a, int tick) {
        dataWatcher.updateObject(STATE, (state() & (15 | ENGAGED)) | a.ordinal() << 4 | tick << 8);
    }

    void cue(String name, float volume, float pitch) {
        playSound("mobrewindmm:frostmaw." + name, volume, pitch);
    }

    void start(Action action) {
        pose(action, 0);
        switch (action) {
            case ACTIVATE, ACTIVATE_NO_CRYSTAL -> {
                flag(AWAKE, true);
                cue("wakeup", 1, 1);
            }
            case DEACTIVATE -> flag(AWAKE, false);
            case SWIPE, SWIPE_TWICE -> flag(LEFT, rand.nextBoolean());
            case ICE_BALL -> {
                ballDelay = 200;
                cue("iceballcharge", 2, 0.9F);
            }
            case ICE_BREATH -> {
                breathDelay = 260;
                followDodge = false;
            }
            case SLAM -> slamDelay = 500;
            case DODGE -> {
                pressure = 0;
                breathDelay = 0;
                followDodge = crystal();
            }
        }
    }

    boolean peaceful() {
        return worldObj.difficultySetting == EnumDifficulty.PEACEFUL;
    }

    void wake(EntityLivingBase target) {
        if (peaceful() || !isEntityAlive()) return;
        if (target != null && !(target instanceof EntityFrostmaw)) setAttackTarget(target);
        if (!awake()) start(crystal() ? Action.ACTIVATE : Action.ACTIVATE_NO_CRYSTAL);
    }

    boolean steal(EntityPlayer thief) {
        if (worldObj.isRemote || !FrostmawConfig.stealableIceCrystal
            || !crystal()
            || awake()
            || ticksExisted <= 20
            || action() != Action.NONE
            || !isEntityAlive()
            || !thief.isEntityAlive()
            || !(thief.isInvisible() || thief.capabilities.isCreativeMode)
            || thief.inventory.getFirstEmptyStack() < 0) return false;
        double r = Math.toRadians(rotationYaw);
        double x = posX - 1.6 * Math.sin(r) - 1.8 * Math.cos(r), z = posZ + 1.6 * Math.cos(r) - 1.8 * Math.sin(r);
        if (thief.getDistanceSq(x, posY + 0.4, z) > 1.8 * 1.8) return false;
        if (!thief.inventory.addItemStackToInventory(new ItemStack(MMItems.ICE_CRYSTAL))) return false;
        setCrystal(false);
        thief.triggerAchievement(MMAchievements.THEFT);
        wake(null);
        return true;
    }

    @Override
    public void playLivingSound() {
        if (worldObj.isRemote || !awake() || action() != Action.NONE) return;
        if (rand.nextInt(4) == 0) start(Action.ROAR);
        else cue("living", 2, 0.8F + rand.nextFloat() * 0.3F);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || !isEntityAlive()) return false;
        boolean arrow = source.getSourceOfDamage() instanceof EntityArrow;
        if (!worldObj.isRemote && source == DamageSource.lava && action() == Action.NONE && awake())
            start(Action.DODGE);
        if (source.isFireDamage()) amount *= 1.25F;
        boolean hit = !arrow && super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && (arrow || hit)) {
            if (arrow) playSound("random.anvil_land", 0.4F, 2);
            else pressure += (int) amount;
            EntityLivingBase attacker = source.getEntity() instanceof EntityLivingBase
                ? (EntityLivingBase) source.getEntity()
                : null;
            if (attacker instanceof EntityPlayer && ((EntityPlayer) attacker).capabilities.disableDamage)
                attacker = null;
            wake(attacker);
        }
        return hit;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        renderYawOffset = rotationYaw;
        if (worldObj.isRemote) {
            FrostParticle.boss(this);
            return;
        }
        if (!isEntityAlive()) return;
        // A Frostmaw can stay awake for a minute after losing its target.
        flag(ENGAGED, getAttackTarget() != null);
        if (!awake() && ticksExisted % 118 == 1) cue("breath", 1.5F, 1.1F + rand.nextFloat() * 0.1F);
        if (awake() && ticksExisted % 16 == 5 && Math.hypot(posX - prevPosX, posZ - prevPosZ) > 0.05)
            cue("step", 3, 0.8F + rand.nextFloat() * 0.2F);
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (byPlayer && (crystal() || worldObj.isRaining()))
            rolled = dropItem(crystal() ? MMItems.ICE_CRYSTAL : MMItems.PETIOLE, 1);
    }

    public void deferReward(LivingDropsEvent event) {
        if (rolled != null && event.drops.remove(rolled)) reward = rolled.getEntityItem();
        rolled = null;
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!worldObj.isRemote && getHealth() <= 0) {
            start(Action.DIE);
            if (cause.getEntity() instanceof EntityPlayer)
                ((EntityPlayer) cause.getEntity()).triggerAchievement(MMAchievements.FROSTMAW);
        }
    }

    @Override
    protected void onDeathUpdate() {
        if (worldObj.isRemote && deathTime == 0) deathTime = frame();
        if (++deathTime < Action.DIE.duration) {
            if (!worldObj.isRemote) {
                pose(Action.DIE, deathTime);
                if (deathTime == 5) cue("die", 2.5F, 1);
                if (deathTime == 53) cue("land", 2.5F, 1);
            }
            return;
        }
        if (!worldObj.isRemote && reward != null) {
            entityDropItem(reward, 0);
            reward = null;
        }
        deathTime = 19;
        super.onDeathUpdate();
        deathTime = Action.DIE.duration;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("active", awake());
        tag.setBoolean("has_crystal", crystal());
        tag.setBoolean("alwaysActive", always());
        tag.setBoolean("Left", left());
        tag.setString("Action", action().name());
        tag.setInteger("Frame", frame());
        tag.setInteger("Idle", idle);
        tag.setInteger("BreathDelay", breathDelay);
        tag.setInteger("BallDelay", ballDelay);
        tag.setInteger("SlamDelay", slamDelay);
        tag.setInteger("Pressure", pressure);
        tag.setBoolean("FollowDodge", followDodge);
        tag.setFloat("Leap", leap);
        tag.setDouble("AimX", aimX);
        tag.setDouble("AimZ", aimZ);
        if (reward != null) tag.setTag("Reward", reward.writeToNBT(new NBTTagCompound()));
        if (getHealth() <= 0) tag.setInteger("HitTimer", recentlyHit);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCrystal(!tag.hasKey("has_crystal") || tag.getBoolean("has_crystal"));
        flag(ALWAYS, tag.getBoolean("alwaysActive"));
        flag(AWAKE, always() || tag.getBoolean("active"));
        flag(LEFT, tag.getBoolean("Left"));
        Action a = Action.NONE;
        for (Action choice : ACTIONS) if (choice.name()
            .equals(tag.getString("Action"))) a = choice;
        pose(a, MathHelper.clamp_int(tag.getInteger("Frame"), 0, a.duration));
        idle = tag.getInteger("Idle");
        breathDelay = tag.getInteger("BreathDelay");
        ballDelay = tag.getInteger("BallDelay");
        slamDelay = tag.getInteger("SlamDelay");
        pressure = tag.getInteger("Pressure");
        followDodge = tag.getBoolean("FollowDodge");
        leap = tag.getFloat("Leap");
        aimX = tag.getDouble("AimX");
        aimZ = tag.getDouble("AimZ");
        if (getHealth() <= 0) {
            recentlyHit = tag.getInteger("HitTimer");
            reward = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Reward"));
        }
    }
}
