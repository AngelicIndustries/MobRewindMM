package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.event.ForgeEventFactory;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.SpawnRules;
import industries.angelic.mobrewindmm.client.NagaEffects;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.SpawnFloors;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.config.MobConfig;
import industries.angelic.mobrewindmm.config.NagaConfig;

public final class EntityNaga extends EntityCreature implements IMob {

    public enum Action {

        NONE(0),
        FLAP(25),
        DODGE(10),
        SPIT(50),
        SWOOP(54),
        HURT_TO_FALL(20),
        LAND(8),
        GET_UP(33),
        DIE_AIR(50),
        DIE_GROUND(50);

        public final int duration;

        Action(int duration) {
            this.duration = duration;
        }
    }

    public enum Flight {
        GLIDING,
        HOVERING,
        FALLING,
        FALLEN
    }

    private static final Action[] ACTIONS = Action.values();
    private static final Flight[] MODES = Flight.values();
    // One update carries the action, flight mode, frame and both wing timers.
    // A client joining mid-attack can render the current pose on its first tick.
    private static final int POSE = 20, BANK = 21;
    private static final byte SPIT_FX = 45, SWOOP_FX = 46;
    int spitDelay, swoopDelay, grounded;
    float reach, depth;
    private int hover, flap;
    private final NagaSpace space;
    private int leftFold, rightFold, previousLeft, previousRight;

    public float oldHover, oldFlap, oldBank;
    @SideOnly(Side.CLIENT)
    public Vec3 mouth;
    public double lastVX, lastVY, lastVZ;
    private boolean hasHome;
    private int homeX, homeY, homeZ;
    private boolean lifted;
    private int pendingFangs;

    public EntityNaga(World world) {
        super(world);
        setSize(3, 1);
        space = world != null && world.isRemote ? null : new NagaSpace();
        experienceValue = 10;
        ignoreFrustumCheck = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(POSE, 0);
        dataWatcher.addObject(BANK, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(12);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.poison.id && super.isPotionApplicable(effect);
    }

    public Action action() {
        return ACTIONS[dataWatcher.getWatchableObjectInt(POSE) & 15];
    }

    public int frame() {
        return dataWatcher.getWatchableObjectInt(POSE) >> 8 & 255;
    }

    public Flight flight() {
        return MODES[dataWatcher.getWatchableObjectInt(POSE) >> 4 & 3];
    }

    public float bank() {
        return dataWatcher.getWatchableObjectFloat(BANK);
    }

    void bank(float value) {
        dataWatcher.updateObject(BANK, value);
    }

    void pose(Action action, int tick, Flight flight) {
        dataWatcher.updateObject(
            POSE,
            action.ordinal() | flight.ordinal() << 4
                | tick << 8
                | hover << 16
                | flap << 20
                | leftFold << 24
                | rightFold << 28);
    }

    void start(Action action) {
        pose(action, 0, flight());
        switch (action) {
            case SPIT -> {
                spitDelay = 120;
                sound("acidcharge", 2, 1);
            }
            case SWOOP -> {
                swoopDelay = 90;
                sound("flap1", 2, 0.7F);
            }
            case LAND -> {
                grounded = 60;
                sound("land", 1.5F, 1);
            }
            case FLAP -> sound("flap1", 2, 0.85F + rand.nextFloat() * 0.2F);
        }
    }

    void sound(String cue, float volume, float pitch) {
        playSound("mobrewindmm:naga." + cue, volume, pitch);
    }

    void swoopSound() {
        sound("roar1", 3, 1);
        worldObj.setEntityState(this, SWOOP_FX);
    }

    void spit(EntityLivingBase target) {
        if (target == null || !target.isEntityAlive()) return;
        double yaw = Math.toRadians(rotationYaw), pitch = Math.toRadians(rotationPitch);
        double x = -Math.sin(yaw), z = Math.cos(yaw);
        double px = posX + x * (1 + Math.cos(pitch)), py = posY - 0.7 - Math.sin(pitch),
            pz = posZ + z * (1 + Math.cos(pitch));
        double distance = Math.hypot(target.posX - px, target.posZ - pz);
        double drop = py - target.posY;
        // Clamp a level or uphill shot before the square root.
        double speed = drop <= 0 ? 0.9 : Math.min(0.9, distance / Math.sqrt(2 * drop / EntityPoisonBall.GRAVITY));
        EntityPoisonBall ball = new EntityPoisonBall(worldObj);
        ball.launch(this, px, py, pz, x * speed, 0.1, z * speed);
        worldObj.spawnEntityInWorld(ball);
        sound("acidspit", 2, 1);
        sound("acidspithiss", 2, 1);
    }

    void spitBurst() {
        worldObj.setEntityState(this, SPIT_FX);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Action before = action();
        boolean open = before == Action.SPIT && frame() < 30 || before == Action.SWOOP && frame() < 25;
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && amount > 0 && !worldObj.isRemote && isEntityAlive() && open && flight() != Flight.FALLING)
            start(Action.HURT_TO_FALL);
        return hit;
    }

    @Override
    protected void fall(float distance) {
        if (flight() == Flight.FALLING) super.fall(distance);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) return;
        Flight mode = flight();
        if (mode != Flight.FALLING) fallDistance = 0;
        if (mode == Flight.GLIDING) glide();
        if (mode == Flight.GLIDING || mode == Flight.HOVERING) NagaSpace.move(this);
        else moveEntity(motionX, motionY, motionZ);
        if (mode == Flight.GLIDING) return;
        double drag = onGround ? 0.546 : 0.91;
        motionX *= drag;
        motionZ *= drag;
        motionY = mode == Flight.HOVERING ? motionY * drag : (motionY - 0.08) * 0.98;
    }

    // Lift and drag also apply while the AI is stopped, including the start of an air death.
    private void glide() {
        double r = Math.toRadians(rotationYaw), pitch = Math.toRadians(rotationPitch);
        double fx = -Math.sin(r), fz = Math.cos(r);
        double speed = Math.hypot(motionX, motionZ), lift = Math.cos(pitch) * Math.cos(pitch);
        motionY += 0.08 * (0.75 * lift - 1);
        double drop = Math.max(-motionY, 0) * 0.1 * lift;
        double climb = speed * Math.max(0, -Math.sin(pitch)) * 0.04;
        motionY = (motionY + drop + 3.2 * climb) * 0.98;
        motionX = (0.9 * (motionX + fx * (drop - climb)) + 0.1 * speed * fx) * 0.99;
        motionZ = (0.9 * (motionZ + fz * (drop - climb)) + 0.1 * speed * fz) * 0.99;
    }

    private static float ease(int ticks) {
        float s = MathHelper.sin(ticks * 0.15707964F);
        return s * s;
    }

    public float terrainFold(boolean right, float partial) {
        float from = ease(right ? previousRight : previousLeft);
        return from + partial * (ease(right ? rightFold : leftFold) - from);
    }

    public float hover() {
        return ease(hover);
    }

    public float flap() {
        return ease(flap);
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote && !hasHome) setHome();
        lastVX = motionX;
        lastVY = motionY;
        lastVZ = motionZ;
        oldHover = hover();
        oldFlap = flap();
        oldBank = bank();
        previousLeft = leftFold;
        previousRight = rightFold;
        super.onUpdate();
        if (worldObj.isRemote) {
            renderYawOffset = rotationYawHead = rotationYaw;
            int pose = dataWatcher.getWatchableObjectInt(POSE);
            hover = pose >> 16 & 15;
            flap = pose >> 20 & 15;
            leftFold = pose >>> 24 & 15;
            rightFold = pose >>> 28 & 15;
            if (ticksExisted == 1) {
                previousLeft = leftFold;
                previousRight = rightFold;
                oldHover = hover();
                oldFlap = flap();
            }
            if (action() == Action.SPIT && frame() <= 15) NagaEffects.charge(this);
            return;
        } else if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            setDead();
            return;
        }
        int blocked = space.check(this);
        leftFold = MathHelper.clamp_int(leftFold + ((blocked & 1) != 0 ? 3 : -1), 0, 10);
        rightFold = MathHelper.clamp_int(rightFold + ((blocked & 2) != 0 ? 3 : -1), 0, 10);
        boolean fold = flight() == Flight.FALLEN || flight() == Flight.FALLING
            || action() == Action.HURT_TO_FALL
            || action() == Action.GET_UP && frame() < 26
            || action() == Action.SWOOP && frame() < 43;
        if (flight() == Flight.GLIDING) {
            hover = Math.max(0, hover - 1);
            flap = Math.max(0, flap - 1);
        } else if (flight() == Flight.HOVERING) hover = Math.min(10, hover + 1);
        if (fold) hover = Math.min(10, hover + 1);
        flap = MathHelper.clamp_int(flap + (fold ? -1 : 1), 0, 10);
        pose(action(), frame(), flight());
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void handleHealthUpdate(byte status) {
        if (status == SPIT_FX) NagaEffects.burst(this);
        else if (status == SWOOP_FX) NagaEffects.swoop(this);
        else super.handleHealthUpdate(status);
    }

    @Override
    public void playLivingSound() {
        if (action() != Action.NONE) return;
        if (rand.nextInt(4) == 0) sound("roar", 5, 1);
        else sound("growl", 4, 1);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewindmm:naga.grunt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewindmm:naga.roar";
    }

    @Override
    protected float getSoundVolume() {
        return getHealth() <= 0 ? 3 : 2;
    }

    @Override
    protected float getSoundPitch() {
        return 1;
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!worldObj.isRemote && getHealth() <= 0) {
            start(flight() == Flight.FALLEN ? Action.DIE_GROUND : Action.DIE_AIR);
            if (source.getEntity() instanceof EntityPlayer)
                ((EntityPlayer) source.getEntity()).triggerAchievement(MMAchievements.NAGA);
        }
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        pendingFangs = rand.nextInt(2) + Math.round(looting * rand.nextFloat());
    }

    @Override
    protected void onDeathUpdate() {
        if (worldObj.isRemote && deathTime == 0) deathTime = frame();
        if (++deathTime < 50) {
            if (!worldObj.isRemote)
                pose(action(), deathTime, deathTime >= 15 && action() == Action.DIE_AIR ? Flight.FALLING : flight());
            return;
        }
        if (!worldObj.isRemote && pendingFangs > 0) {
            dropItem(MMItems.NAGA_FANG, pendingFangs);
            pendingFangs = 0;
        }
        deathTime = 19;
        super.onDeathUpdate();
        deathTime = 50;
    }

    @Override
    protected void despawnEntity() {
        if (isNoDespawnRequired()) {
            entityAge = 0;
            return;
        }
        if ((entityAge & 31) == 31) {
            Result rule = ForgeEventFactory.canEntityDespawn(this);
            if (rule == Result.ALLOW) {
                setDead();
                return;
            }
            if (rule == Result.DENY) {
                entityAge = 0;
                return;
            }
        }
        EntityPlayer player = worldObj.getClosestPlayerToEntity(this, -1);
        if (player == null) return;
        double distance = getDistanceSqToEntity(player);
        if (distance < 128 * 128) entityAge = 0;
        else if (canDespawn() && (distance > 256 * 256 || entityAge > 600 && rand.nextInt(800) == 0)) setDead();
    }

    public static boolean habitat(BiomeGenBase biome) {
        return biome != null && (biome == BiomeGenBase.stoneBeach
            || BiomeDictionary.isBiomeOfType(biome, Type.BEACH) && (BiomeDictionary.isBiomeOfType(biome, Type.HILLS)
                || BiomeDictionary.isBiomeOfType(biome, Type.MOUNTAIN)));
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        if (lifted) return super.getCanSpawnHere();
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (NagaConfig.spawnWeight <= 0 || !SpawnRules.allowsDimension(this, worldObj.provider.dimensionId == 0)
            || worldObj.difficultySetting == EnumDifficulty.PEACEFUL
            || y + 6 > worldObj.getHeight()
            || (MobConfig.recheckSpawnBiomes && !Habitats.NAGA.test(worldObj.getBiomeGenForCoords(x, z)))
            || !worldObj.canBlockSeeTheSky(x, y, z)
            || (NagaConfig.needsDarkness && !darkEnough(x, y, z))
            || worldObj.villageCollectionObj.findNearestVillage(x, y, z, 0) != null) return false;
        if (!SpawnFloors.NAGA.test(worldObj, x, y - 1, z)) return false;
        if (!cliff(x, y, z)) return false;
        setPosition(posX, posY + 5, posZ);
        lifted = super.getCanSpawnHere();
        if (!lifted) setPosition(posX, posY - 5, posZ);
        return lifted;
    }

    private boolean darkEnough(int x, int y, int z) {
        return worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z) == 0
            && worldObj.getBlockLightValue(x, y, z) <= rand.nextInt(8);
    }

    private boolean cliff(int x, int y, int z) {
        if (NagaConfig.minimumDrop == 0) return true;
        for (int dx = -12; dx <= 12; dx += 12) for (int dz = -12; dz <= 12; dz += 12) {
            if (dx == 0 && dz == 0 || !worldObj.blockExists(x + dx, y, z + dz)) continue;
            int top = worldObj.getHeightValue(x + dx, z + dz);
            if (top > 0 && y - top >= NagaConfig.minimumDrop) return true;
        }
        return false;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setHome();
        return super.onSpawnWithEgg(data);
    }

    private void setHome() {
        homeX = MathHelper.floor_double(posX);
        homeY = MathHelper.floor_double(posY);
        homeZ = MathHelper.floor_double(posZ);
        hasHome = true;
    }

    boolean insideHome(Entity entity) {
        if (!hasHome) setHome();
        return entity.getDistanceSq(homeX, homeY, homeZ) <= 2500;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("Action", action().name());
        tag.setString("Flight", flight().name());
        tag.setInteger("Frame", frame());
        tag.setInteger("Grounded", grounded);
        tag.setInteger("SpitDelay", spitDelay);
        tag.setInteger("SwoopDelay", swoopDelay);
        tag.setFloat("Reach", reach);
        tag.setFloat("Depth", depth);
        tag.setFloat("Bank", bank());
        tag.setInteger("Fangs", pendingFangs);
        tag.setInteger("Hover", hover);
        tag.setInteger("Flap", flap);
        if (hasHome) tag.setIntArray("Home", new int[] { homeX, homeY, homeZ });
        if (getHealth() <= 0) tag.setInteger("HitTimer", recentlyHit);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        Action a = Action.NONE;
        Flight f = Flight.GLIDING;
        for (Action candidate : ACTIONS) if (candidate.name()
            .equals(tag.getString("Action"))) a = candidate;
        for (Flight candidate : MODES) if (candidate.name()
            .equals(tag.getString("Flight"))) f = candidate;
        hover = MathHelper.clamp_int(tag.getInteger("Hover"), 0, 10);
        flap = MathHelper.clamp_int(tag.getInteger("Flap"), 0, 10);
        pose(a, MathHelper.clamp_int(tag.getInteger("Frame"), 0, a.duration), f);
        grounded = tag.getInteger("Grounded");
        spitDelay = tag.getInteger("SpitDelay");
        swoopDelay = tag.getInteger("SwoopDelay");
        reach = tag.getFloat("Reach");
        depth = tag.getFloat("Depth");
        bank(tag.getFloat("Bank"));
        pendingFangs = tag.getInteger("Fangs");
        int[] home = tag.getIntArray("Home");
        hasHome = home.length == 3;
        if (hasHome) {
            homeX = home[0];
            homeY = home[1];
            homeZ = home[2];
        }
        if (getHealth() <= 0) recentlyHit = tag.getInteger("HitTimer");
    }
}
