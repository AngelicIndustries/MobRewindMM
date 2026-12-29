package industries.angelic.mobrewindmm.common.entity;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.util.ForgeDirection;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import industries.angelic.mobrewindmm.SpawnRules;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.SpawnTerrain;
import industries.angelic.mobrewindmm.common.item.MoonPaw;
import industries.angelic.mobrewindmm.config.ElokosaConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

public class EntityElokosa extends EntityCreature implements IMob, GeoEntity {

    public enum Action {

        IDLE("", 0),
        DUSK("transform_day_to_night", 55),
        DAWN("transform_night_to_day", 25),
        HURT("hurt", 12),
        SCREAM("scream", 56),
        SINGLE("attack_single", 26),
        COMBO("attack_combo", 39),
        ROAR("attack_combo_roar", 47),
        SCYTHE("attack_tail_scythe", 27),
        TAKEOFF("leap_start", 2),
        AIR("leap_air", 0),
        LAND("leap_end", 17),
        SLASH("leap_end_slash", 20),
        FLIP("backflip", 0),
        RECOVER("backflip_land", 10),
        SIT_DOWN("sit_start", 20),
        SIT("sit", 0),
        SCRATCH("sit_scratch", 80),
        RISE("sit_end", 20),
        DIE("death_start", 0),
        SPLAT("death_splat", 20);

        public final String clip;
        final int duration;

        Action(String clip, int duration) {
            this.clip = clip;
            this.duration = duration;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private static final int STATE = 20, NIGHT = 1 << 20;
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    public float prevRunBlend, runBlend;
    private boolean running;
    private UUID leaderId;
    private EntityElokosaHowler leader;
    private int nextSearch;
    boolean initialized, preventTransform, stalking = true;
    int stalk = 700, watch = 16, attackDelay, dodgeDelay, sitDelay = 100;
    int changeDelay = -1;
    double leapX, leapY, leapZ;
    boolean pounce;

    public EntityElokosa(World world) {
        super(world);
        experienceValue = howler() ? 8 : 7;
        setSize(.7F, .7F);
        stepHeight = 1;
    }

    public boolean howler() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATE, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(howler() ? 6 : 3);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.17);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(howler() ? 6 : 5);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected boolean canDespawn() {
        return day(worldObj) && leader() == null;
    }

    @Override
    public boolean isOnLadder() {
        return face() != ForgeDirection.DOWN;
    }

    @Override
    public boolean canBePushed() {
        return !isOnLadder() && super.canBePushed();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.JUNGLE);
    }

    public static boolean day(World w) {
        float angle = w.getCelestialAngle(0);
        return angle >= .7609 || angle < .23918849;
    }

    public int moon() {
        return worldObj.provider.getMoonPhase(worldObj.getWorldTime());
    }

    boolean wantsNight() {
        return !day(worldObj) && moon() != 4 && !MoonPaw.eclipsed(this);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        if (!SpawnRules.allowsDimension(this, true)) return false;
        if (!howler() || ElokosaConfig.spawnWeight <= 0) return false;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!day(worldObj) || worldObj.difficultySetting == EnumDifficulty.PEACEFUL
            || (MobConfig.recheckSpawnBiomes && !Habitats.ELOKOSA.test(worldObj.getBiomeGenForCoords(x, z)))
            || worldObj.villageCollectionObj.findNearestVillage(x, y, z, 0) != null
            || !super.getCanSpawnHere()) return false;
        Block floor = worldObj.getBlock(x, y - 1, z);
        if (floor != Blocks.grass && !floor.isLeaves(worldObj, x, y - 1, z) && !floor.isWood(worldObj, x, y - 1, z))
            return false;
        if (!SpawnTerrain.surface(worldObj, x, y, z)) return false;
        for (EntityLivingBase e : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(20, 10, 20))) {
            if (e != this && getDistanceSqToEntity(e) < 400
                && (e instanceof EntityElokosaHowler || e instanceof EntityAnimal || e instanceof EntityVillager))
                return false;
        }
        return true;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (!initialized) initialize();
        return super.onSpawnWithEgg(data);
    }

    private void initialize() {
        initialized = true;
        form(wantsNight());
        if (howler() && !worldObj.isRemote) {
            int spokes = 2 + rand.nextInt(2);
            // Both endpoints of the circle are occupied in 1.8.2.
            for (int i = 0; i <= spokes; i++) {
                double a = i * Math.PI * 2 / spokes;
                EntityElokosa member = new EntityElokosa(worldObj);
                member.setLocationAndAngles(posX + .1 * Math.cos(a), posY, posZ + .1 * Math.sin(a), rotationYaw, 0);
                member.leader = (EntityElokosaHowler) this;
                member.leaderId = getUniqueID();
                member.initialize();
                worldObj.spawnEntityInWorld(member);
            }
        }
    }

    public UUID leaderId() {
        return leaderId;
    }

    EntityElokosaHowler leader() {
        if (leaderId == null) return null;
        if (leader != null && (!leader.isEntityAlive() || worldObj.getEntityByID(leader.getEntityId()) != leader)) {
            if (leader.getHealth() <= 0) orphan();
            else if (leader.isDead) setDead();
            leader = null;
        }
        // Not ticksExisted % 10: a brain that thinks every other tick could miss it each time.
        if (leader == null && leaderId != null && ticksExisted >= nextSearch) {
            nextSearch = ticksExisted + 10;
            for (EntityElokosaHowler h : worldObj
                .getEntitiesWithinAABB(EntityElokosaHowler.class, boundingBox.expand(32, 32, 32))) {
                if (leaderId.equals(h.getUniqueID()) && h.isEntityAlive()
                    && worldObj.getEntityByID(h.getEntityId()) == h) {
                    leader = h;
                    break;
                }
            }
        }
        return leader;
    }

    private void orphan() {
        leaderId = null;
        leader = null;
        setAttackTarget(null);
    }

    @Override
    public void setDead() {
        if (howler() && initialized && !isDead && getHealth() > 0 && !worldObj.isRemote) {
            releasePack(true);
        }
        super.setDead();
    }

    @Override
    public void travelToDimension(int dimension) {
        // Leaving the world removes this body, which isn't a despawn: the pack stays behind and lives on.
        if (howler() && !worldObj.isRemote && !isDead) releasePack(false);
        super.travelToDimension(dimension);
    }

    private void releasePack(boolean despawning) {
        for (EntityElokosa e : worldObj.getEntitiesWithinAABB(EntityElokosa.class, boundingBox.expand(64, 64, 64))) {
            if (!getUniqueID().equals(e.leaderId)) continue;
            e.orphan();
            if (despawning) e.setDead();
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!worldObj.isRemote) {
            if (howler()) {
                releasePack(false);
                if (source.getEntity() instanceof EntityPlayer p) p.triggerAchievement(MMAchievements.HOWLER);
            }
            cling(ForgeDirection.DOWN);
            start(Action.DIE);
        }
    }

    public int frame() {
        return (dataWatcher.getWatchableObjectInt(STATE) >>> 6) & 2047;
    }

    public Action action() {
        return ACTIONS[dataWatcher.getWatchableObjectInt(STATE) & 63];
    }

    public boolean night() {
        return (dataWatcher.getWatchableObjectInt(STATE) & NIGHT) != 0;
    }

    public ForgeDirection face() {
        return ForgeDirection.getOrientation((dataWatcher.getWatchableObjectInt(STATE) >>> 17) & 7);
    }

    boolean onWall() {
        return face().offsetY == 0;
    }

    float wallYaw() {
        // The wall clips face away from the supporting block.
        ForgeDirection wall = face();
        return (float) Math.toDegrees(Math.atan2(wall.offsetX, -wall.offsetZ));
    }

    void cling(ForgeDirection dir) {
        state(action(), frame(), night(), dir);
    }

    void start(Action action) {
        state(action, 0, night(), face());
    }

    int advance() {
        int t = Math.min(2047, frame() + 1);
        state(action(), t, night(), face());
        return t;
    }

    private void state(Action action, int frame, boolean night, ForgeDirection dir) {
        dataWatcher
            .updateObject(STATE, action.ordinal() | (frame & 2047) << 6 | dir.ordinal() << 17 | (night ? NIGHT : 0));
    }

    void form(boolean night) {
        float fraction = getHealth() / getMaxHealth();
        state(action(), frame(), night, face());
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue((howler() ? 6 : 3) + (night ? 14 : 0));
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(night ? .2 : .17);
        setHealth(getMaxHealth() * fraction);
        resize();
        if (!night) {
            setAttackTarget(null);
            stalking = true;
            stalk = 700;
        }
    }

    private void resize() {
        boolean tall = night() && action() != Action.AIR && action() != Action.FLIP;
        float h = tall ? 1.6F : .7F;
        if (height == h) return;
        double x = posX, y = posY, z = posZ;
        if (face() == ForgeDirection.UP) y += height - h;
        setSize(tall ? .9F : .7F, h);
        setPosition(x, y, z);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isOnLadder()) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (action() == Action.AIR && !isInWater()) {
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionZ *= .91;
            motionY = (motionY - .095) * .98;
        } else super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote) {
            if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
                setDead();
                return;
            }
            if (!initialized) initialize();
        }
        resize();
        super.onUpdate();
        if (worldObj.isRemote) {
            industries.angelic.mobrewindmm.client.MoonParticle.transform(this);
            prevRunBlend = runBlend;
            running = limbSwingAmount > (night() ? .9F : .7F) * (running ? .777F : 1);
            runBlend = MathHelper.clamp_float(runBlend + (running ? .25F : -.25F), 0, 1);
        }
        if (isOnLadder()) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            if (worldObj.isRemote && onWall()) renderYawOffset = prevRenderYawOffset = wallYaw();
        }
    }

    @Override
    protected void onDeathUpdate() {
        if (!worldObj.isRemote) {
            if (action() != Action.DIE && action() != Action.SPLAT) start(Action.DIE);
            int t = advance();
            if (action() == Action.DIE && t >= 9 && (onGround || isInWater() || t >= 100)) {
                start(Action.SPLAT);
                playSound("mobrewindmm:frostmaw.land", 1, night() ? 1.2F : 1.6F);
            }
        }
        if (action() == Action.SPLAT && frame() >= 19) {
            deathTime = 19;
            super.onDeathUpdate();
        } else deathTime = 1;
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        MoonPaw paw = MoonPaw.drop(night(), moon());
        if (paw != null && rand.nextFloat() < .333F + .2F * looting) dropItem(paw, 1);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        boolean hurt = super.attackEntityFrom(source, damage);
        if (hurt && !worldObj.isRemote && isEntityAlive()) {
            if (action() == Action.IDLE || action() == Action.SIT) start(Action.HURT);
            if (source.getEntity() instanceof EntityLivingBase enemy && !(enemy instanceof EntityElokosa)) {
                for (EntityElokosa other : worldObj
                    .getEntitiesWithinAABB(EntityElokosa.class, boundingBox.expand(32, 16, 32))) {
                    if (other.night()) {
                        other.setAttackTarget(enemy);
                        other.stalk = 0;
                    }
                }
            }
        }
        return hurt;
    }

    String cue(String sound) {
        return "mobrewindmm:elokosa." + sound;
    }

    @Override
    protected String getLivingSound() {
        return cue(night() ? "night_idle" : "day_idle");
    }

    @Override
    protected String getHurtSound() {
        return cue(night() ? "night_hurt" : "day_hurt");
    }

    @Override
    protected String getDeathSound() {
        return cue(night() ? "night_death" : "day_death");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Initialized", initialized);
        n.setBoolean("Night", night());
        n.setBoolean("PreventTransform", preventTransform);
        n.setString("Action", action().name());
        n.setInteger("Frame", frame());
        n.setInteger("Cling", face().ordinal());
        if (leaderId != null) n.setString("Leader", leaderId.toString());
        n.setInteger("Stalk", stalk);
        n.setBoolean("Stalking", stalking);
        n.setInteger("Watch", watch);
        n.setInteger("AttackDelay", attackDelay);
        n.setInteger("DodgeDelay", dodgeDelay);
        n.setInteger("SitDelay", sitDelay);
        n.setDouble("LeapX", leapX);
        n.setDouble("LeapY", leapY);
        n.setDouble("LeapZ", leapZ);
        n.setBoolean("Pounce", pounce);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        initialized = n.getBoolean("Initialized") || n.hasKey("Night");
        preventTransform = n.getBoolean("PreventTransform");
        Action saved = Action.IDLE;
        try {
            saved = Action.valueOf(n.getString("Action"));
        } catch (IllegalArgumentException ignored) {}
        int f = n.getInteger("Cling");
        state(
            saved,
            n.getInteger("Frame"),
            n.getBoolean("Night"),
            ForgeDirection.getOrientation(f < 0 || f >= 6 ? 0 : f));
        resize();
        leader = null;
        leaderId = null;
        if (n.hasKey("Leader")) try {
            leaderId = UUID.fromString(n.getString("Leader"));
        } catch (IllegalArgumentException ignored) {}
        if (n.hasKey("Stalk")) {
            stalk = n.getInteger("Stalk");
            stalking = n.getBoolean("Stalking");
            watch = n.getInteger("Watch");
        }
        attackDelay = n.getInteger("AttackDelay");
        dodgeDelay = n.getInteger("DodgeDelay");
        sitDelay = n.getInteger("SitDelay");
        leapX = n.getDouble("LeapX");
        leapY = n.getDouble("LeapY");
        leapZ = n.getDouble("LeapZ");
        pounce = n.getBoolean("Pounce");
    }
}
