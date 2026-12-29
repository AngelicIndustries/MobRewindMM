package industries.angelic.mobrewindmm.common.savanna;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.config.EntityLightConfig;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.SpawnRules;
import industries.angelic.mobrewindmm.common.DeathDrop;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.SpawnTerrain;
import industries.angelic.mobrewindmm.config.MobConfig;

public class Umvuthana extends EntityCreature implements GeoEntity, IMob {

    public static final class Raptor extends Umvuthana {

        public Raptor(World w) {
            super(w);
        }
    }

    public static final class Hunter extends Umvuthana {

        public Hunter(World w) {
            super(w);
        }
    }

    public static final class Crane extends Umvuthana {

        public Crane(World w) {
            super(w);
        }
    }

    public static final class Companion extends Umvuthana {

        public Companion(World w) {
            super(w);
        }
    }

    public static final class Healer extends Umvuthana {

        public Healer(World w) {
            super(w);
        }
    }

    public enum Act {

        IDLE("", 0),
        ALERT("alert", 15),
        LEFT("attack_slash_left", 22),
        RIGHT("attack_slash_right", 22),
        BLOCK("block", 10),
        COUNTER("block_counter", 18),
        HURT("hurt_right_neutral", 12),
        EMERGE("emerge", 21),
        RETRACT("retract", 11),
        HEAL("heal_loop", 0),
        TELEPORT("teleport_start", 27),
        BLESS("bless", 84),
        ROAR("roar", 70),
        STRIKE("sun_strike", 21),
        BEAM("solar_beam", 100),
        FLARE("flare", 30),
        NOVA("supernova", 100),
        GUARDS("spawn_strix", 51),
        CRANES("spawn_strix", 51),
        DRUM("belly_drum", 40),
        DIE("die", 70),
        DEATH("death", 115);

        public final String clip;
        public final int length;

        Act(String clip, int length) {
            this.clip = clip;
            this.length = length;
        }
    }

    private static final Act[] ACTIONS = Act.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final DeathDrop maskDrop = new DeathDrop();
    UUID owner, leader;
    /** The leader as last found. */
    private Umvuthana led;
    EntityPlayer customer;
    ItemStack stored;
    boolean consumed, initialized, ranged;
    int offer = -1, offerTime, delay, turnDelay, blockDelay;
    UUID attacker;

    public Umvuthana(World w) {
        super(w);
        setSize(boss() ? 2.5F : elite() ? .9F : .7F, boss() ? 3.5F : elite() ? 2 : 1.7F);
        stepHeight = 1;
        mask(crane() ? 5 : this instanceof Raptor ? 0 : 1 + rand.nextInt(4));
        experienceValue = pet() ? 0 : boss() ? 50 : 5;
        if (!(this instanceof Raptor || this instanceof Hunter)) func_110163_bv();
    }

    public boolean boss() {
        return this instanceof Umvuthi;
    }

    boolean pet() {
        return this instanceof Companion || this instanceof Healer;
    }

    boolean elite() {
        return this instanceof Raptor || crane();
    }

    boolean crane() {
        return this instanceof Crane || this instanceof Healer;
    }

    boolean resident() {
        return getClass() == Umvuthana.class && leader == null;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(boss() ? 150 : pet() ? 20 : this instanceof Raptor ? 10 : 8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(boss() ? 0 : .25);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(boss() ? 2 : pet() ? 7 : this instanceof Raptor ? 6 : 3);
        if (boss()) getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public float modelScale() {
        return boss() ? 1 : mask() == 0 || mask() == 5 ? .93F : .83F;
    }

    public int mask() {
        return dataWatcher.getWatchableObjectInt(21) & 7;
    }

    void mask(int type) {
        dataWatcher.updateObject(21, MathHelper.clamp_int(type, 0, 5));
    }

    @SideOnly(Side.CLIENT)
    private int smokeTick;

    @SideOnly(Side.CLIENT)
    public void sunSmoke(org.joml.Vector3f head, float partial) {
        if (smokeTick == ticksExisted) return;
        smokeTick = ticksExisted;
        if (rand.nextFloat() >= .3F) return;
        float yaw = prevRenderYawOffset
            + MathHelper.wrapAngleTo180_float(renderYawOffset - prevRenderYawOffset) * partial;
        head.rotateY((float) Math.toRadians(180 - yaw));
        int count = 1 + rand.nextInt(2);
        for (int i = 0; i < count; i++) {
            double angle = rand.nextDouble() * Math.PI * 2, r = rand.nextDouble() * .4;
            worldObj.spawnParticle(
                "smoke",
                posX + head.x + r * Math.cos(angle),
                posY + head.y + .1,
                posZ + head.z + r * Math.sin(angle),
                0,
                0,
                0);
        }
    }

    @SideOnly(Side.CLIENT)
    public boolean sunVisible() {
        if (isInvisible() || isDead) return false;
        int tick = frame();
        return switch (action()) {
            case DEATH -> tick < 85;
            case NOVA -> tick <= 5 || tick > 90;
            case DIE -> tick < 27;
            case RETRACT, EMERGE -> false;
            case TELEPORT -> tick < 7 || tick >= 14;
            default -> true;
        };
    }

    @Optional.Method(modid = "angelica")
    @SideOnly(Side.CLIENT)
    public int angelica$getLuminance() {
        if (!sunVisible() || !EntityLightConfig.isEntityTypeEnabled(getClass())) return 0;
        return boss() ? 15 : 9;
    }

    @Optional.Method(modid = "angelica")
    @SideOnly(Side.CLIENT)
    public int angelica$getLuminanceRGB() {
        return boss() ? BlockLightProvider.packRGB(15, 10, 3) : BlockLightProvider.packRGB(9, 6, 2);
    }

    public boolean hostile() {
        return (dataWatcher.getWatchableObjectInt(21) & 8) != 0;
    }

    // Vanilla only sends ongoing potion updates to the affected player.
    public boolean sunblock() {
        return (dataWatcher.getWatchableObjectInt(21) & 16) != 0;
    }

    public int healing() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    void healing(int id) {
        dataWatcher.updateObject(22, id);
    }

    public Act action() {
        return ACTIONS[dataWatcher.getWatchableObjectInt(20) & 255];
    }

    public int frame() {
        return dataWatcher.getWatchableObjectInt(20) >>> 8;
    }

    int advance() {
        int f = frame() + 1;
        dataWatcher.updateObject(20, (f << 8) | action().ordinal());
        return f;
    }

    void begin(Act a) {
        dataWatcher.updateObject(20, a.ordinal());
        if (a != Act.HEAL) healing(0);
        String cue = switch (a) {
            case EMERGE -> "emerge";
            case RETRACT -> "retract";
            case ALERT -> "alert";
            case LEFT, RIGHT -> ranged ? "blowdart" : "attack" + (1 + rand.nextInt(3));
            case COUNTER -> "attack_big";
            case BLESS -> "bless";
            case DRUM -> "belly";
            case ROAR -> "roar";
            case GUARDS, CRANES -> "burst";
            case FLARE -> "attack";
            case HEAL -> "healstart" + (1 + rand.nextInt(3));
            case TELEPORT -> "teleport" + (1 + rand.nextInt(3));
            default -> null;
        };
        if (cue != null && !worldObj.isRemote) playSound(sound(cue), boss() ? 2 : 1, 1);
    }

    private String sound(String key) {
        return "mobrewindmm:" + (boss() ? "umvuthi." : "umvuthana.") + key;
    }

    @Override
    protected String getLivingSound() {
        return sound(boss() ? "idle" : "idle" + (1 + rand.nextInt(8)));
    }

    @Override
    protected String getHurtSound() {
        return sound("hurt");
    }

    @Override
    protected String getDeathSound() {
        return sound("die");
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        if (!SpawnRules.allowsDimension(this, true)) return false;
        if (!(this instanceof Raptor) || !Savanna.patrols() || worldObj.difficultySetting == EnumDifficulty.PEACEFUL)
            return false;
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ),
            y = MathHelper.floor_double(boundingBox.minY);
        Block floor = worldObj.getBlock(x, y - 1, z);
        return (floor == Blocks.grass || floor == Blocks.sand) && SpawnTerrain.surface(worldObj, x, y, z)
            && (!MobConfig.recheckSpawnBiomes || Habitats.PATROL.test(worldObj.getBiomeGenForCoords(x, z)))
            && worldObj.villageCollectionObj.findNearestVillage(x, y, z, 0) == null
            && !Grove.nearby(worldObj, x, z)
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        initialize();
        return super.onSpawnWithEgg(data);
    }

    private void initialize() {
        if (initialized || worldObj.isRemote) return;
        initialized = true;
        if (this instanceof Umvuthi chief) chief.facing = rotationYaw;
        if (!(this instanceof Raptor)) return;
        int count = 4 + rand.nextInt(2);
        for (int i = 0; i < count; i++) {
            Hunter h = new Hunter(worldObj);
            h.leader = getUniqueID();
            h.ranged = rand.nextInt(3) == 0;
            double angle = i * 2 * Math.PI / (count - 1);
            h.setLocationAndAngles(posX + .1 * Math.cos(angle), posY, posZ + .1 * Math.sin(angle), rotationYaw, 0);
            worldObj.spawnEntityInWorld(h);
        }
    }

    @Override
    protected boolean canDespawn() {
        return this instanceof Raptor || this instanceof Hunter && getLeader() == null;
    }

    Umvuthana getLeader() {
        if (leader == null) return null;
        if (led != null && leader.equals(led.getUniqueID())
            && led.isEntityAlive()
            && worldObj.getEntityByID(led.getEntityId()) == led
            && led.boundingBox.intersectsWith(boundingBox.expand(48, 32, 48))) return led;
        for (Umvuthana u : worldObj.getEntitiesWithinAABB(Umvuthana.class, boundingBox.expand(48, 32, 48)))
            if (leader.equals(u.getUniqueID()) && u.isEntityAlive()) return led = u;
        return led = null;
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote) {
            if (!pet() && worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
                setDead();
                return;
            }
            initialize();
            if (resident() && customer == null && --offerTime <= 0) Trades.roll(this);
            dataWatcher
                .updateObject(21, mask() | (getAttackTarget() != null ? 8 : 0) | (Blessing.shielded(this) ? 16 : 0));
        }
        super.onUpdate();
    }

    @Override
    public boolean interact(EntityPlayer p) {
        if (!isEntityAlive()) return false;
        if (pet()) {
            if (!p.getUniqueID()
                .equals(owner)) return false;
            if (!worldObj.isRemote && action() != Act.RETRACT) begin(Act.RETRACT);
            return true;
        }
        if (!Masks.disguised(p) || getAttackTarget() != null || !resident() && !boss()) return false;
        if (!worldObj.isRemote) {
            GroveTrade.open(this, p);
        }
        return true;
    }

    void recall() {
        if (owner != null && Masks.Roster.get(worldObj)
            .retire(this) && stored != null && consumed) {
            ItemStack returned = stored;
            stored = null;
            EntityPlayer player = worldObj.func_152378_a(owner);
            if (player == null || !player.isEntityAlive() || !player.inventory.addItemStackToInventory(returned))
                entityDropItem(returned, 0);
        }
        setDead();
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float damage) {
        if (action() == Act.RETRACT) return false;
        EntityLivingBase enemy = src.getEntity() instanceof EntityLivingBase living ? living : null;
        if (enemy != null && owner != null && owner.equals(enemy.getUniqueID())) return false;
        if (!worldObj.isRemote && enemy != null && isEntityAlive()) {
            if (this instanceof Raptor && !src.isUnblockable()
                && blockDelay == 0
                && (action() == Act.IDLE || action() == Act.BLOCK || action() == Act.ALERT)
                && getLookVec().dotProduct(
                    net.minecraft.util.Vec3.createVectorHelper(enemy.posX - posX, 0, enemy.posZ - posZ)) > 0) {
                setAttackTarget(enemy);
                if (action() != Act.BLOCK) begin(Act.BLOCK);
                return false;
            }
        }
        boolean hit = super.attackEntityFrom(src, damage);
        if (hit && !worldObj.isRemote && isEntityAlive()) {
            if (!boss() && action() == Act.IDLE) begin(Act.HURT);
            if (enemy != null && !(enemy instanceof Umvuthana u && u.pet() == pet())) {
                setAttackTarget(enemy);
                if (!pet()) for (Umvuthana ally : worldObj
                    .getEntitiesWithinAABB(Umvuthana.class, boundingBox.expand(32, 16, 32)))
                    if (!ally.pet() && !ally.crane() && ally.isEntityAlive()) ally.setAttackTarget(enemy);
            }
        }
        return hit;
    }

    private void releasePack(boolean despawning) {
        for (Hunter h : worldObj.getEntitiesWithinAABB(Hunter.class, boundingBox.expand(64, 64, 64)))
            if (getUniqueID().equals(h.leader)) {
                h.leader = null;
                if (despawning) h.setDead();
            }
    }

    @Override
    public void travelToDimension(int dimension) {
        if (worldObj.isRemote || isDead) return;
        // Leaving the world removes this body, which is neither a despawn nor a recall.
        if (this instanceof Raptor) releasePack(false);
        super.travelToDimension(dimension);
        if (owner != null) Masks.Roster.get(worldObj)
            .add(this);
    }

    @Override
    public void setDead() {
        if (!isDead && !worldObj.isRemote) {
            if (owner != null) Masks.Roster.get(worldObj)
                .retire(this);
            if (this instanceof Raptor && initialized) releasePack(getHealth() > 0);
        }
        super.setDead();
    }

    @Override
    public void onDeath(DamageSource source) {
        try {
            super.onDeath(source);
        } finally {
            maskDrop.track(null);
        }
        if (!worldObj.isRemote) begin(boss() ? Act.DEATH : Act.DIE);
    }

    @Override
    protected void onDeathUpdate() {
        Act a = boss() ? Act.DEATH : Act.DIE;
        if (!worldObj.isRemote) {
            if (action() != a) begin(a);
            advance();
        }
        if (frame() >= a.length) {
            if (!worldObj.isRemote && maskDrop.ready()) MaskLanding.release(this, maskDrop);
            deathTime = 19;
            super.onDeathUpdate();
        } else {
            deathTime = 1;
            // The animation outlasts the time a player's hit counts for, and with it the experience.
            if (recentlyHit > 0) recentlyHit++;
        }
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (pet()) return;
        if (boss()) {
            if (player) maskDrop.track(dropItem(Masks.VISAGE, 1));
        } else if (rand.nextFloat() < .333F + .2F * looting) maskDrop.track(dropItem(Masks.ITEMS[mask()], 1));
        int amount = rand.nextInt(boss() ? 5 : 3) + Math.round(rand.nextFloat() * looting * (boss() ? 2 : 1));
        if (amount > 0) dropItem(Items.feather, amount);
    }

    static UUID uuid(NBTTagCompound n, String key) {
        try {
            return UUID.fromString(n.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        maskDrop.write(n, "MaskDrop");
        n.setInteger("Mask", mask());
        n.setBoolean("PackSpawned", initialized);
        n.setBoolean("Darts", ranged);
        n.setInteger("Offer", offer);
        n.setInteger("OfferTime", offerTime);
        n.setString("Action", action().name());
        n.setInteger("Frame", frame());
        if (owner != null) n.setString("Owner", owner.toString());
        if (leader != null) n.setString("Leader", leader.toString());
        if (stored != null) n.setTag("StoredMask", stored.writeToNBT(new NBTTagCompound()));
        n.setBoolean("Consumed", consumed);
        if (getAttackTarget() instanceof EntityPlayer target) n.setString(
            "Aggro",
            target.getUniqueID()
                .toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        maskDrop.read(n, "MaskDrop");
        if (n.hasKey("Mask")) mask(n.getInteger("Mask"));
        initialized = n.getBoolean("PackSpawned");
        ranged = n.getBoolean("Darts");
        offer = n.getInteger("Offer");
        offerTime = n.getInteger("OfferTime");
        leader = uuid(n, "Leader");
        owner = uuid(n, "Owner");
        attacker = uuid(n, "Aggro");
        if (n.hasKey("StoredMask")) stored = ItemStack.loadItemStackFromNBT(n.getCompoundTag("StoredMask"));
        consumed = n.getBoolean("Consumed");
        try {
            Act a = Act.valueOf(n.getString("Action"));
            dataWatcher.updateObject(20, (MathHelper.clamp_int(n.getInteger("Frame"), 0, 100000) << 8) | a.ordinal());
        } catch (IllegalArgumentException ignored) {}
    }
}
