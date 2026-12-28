package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.ForgeHooks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.SpawnRules;
import industries.angelic.mobrewindmm.client.GrottolMusic;
import industries.angelic.mobrewindmm.client.GrottolSparkle;
import industries.angelic.mobrewindmm.common.DeathDrop;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.SpawnTerrain;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.config.GrottolConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

public final class EntityGrottol extends EntityCreature implements IMob {

    static final byte DIG_DUST = 44;
    static final byte MUSIC = 43;
    private static final int SKIN = 20;
    private static final int ACTION = 21;
    private static final int DEATH = 22;
    // The modern base entity removes the mob 20 ticks before the nominal animation length.
    public static final int DEATH_TICKS = 53;
    public static final int DIG_TICKS = 20;
    public static final int IDLE_TICKS = 47;
    private final GrottolRailTrip trip = new GrottolRailTrip();
    private int nextClink;
    private int diamonds;
    public final DeathDrop mined = new DeathDrop();
    private boolean capturing;
    int fleeing;
    int safeTicks;

    public EntityGrottol(World world) {
        super(world);
        setSize(0.9F, 1.2F);
        stepHeight = 1.15F;
        experienceValue = 15;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.7);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SKIN, (byte) 0);
        dataWatcher.addObject(ACTION, (byte) 0);
        dataWatcher.addObject(DEATH, (byte) 0);
    }

    public int skin() {
        return dataWatcher.getWatchableObjectByte(SKIN);
    }

    void setSkin(int skin) {
        dataWatcher.updateObject(SKIN, (byte) (skin & 3));
    }

    // Positive values count down a dig, negative values count up to the end of the idle display.
    public int action() {
        return dataWatcher.getWatchableObjectByte(ACTION);
    }

    void setAction(int ticks) {
        dataWatcher.updateObject(ACTION, (byte) ticks);
    }

    public void writeAppearance(NBTTagCompound tag) {
        tag.setBoolean("deepslate", (skin() & 1) != 0);
        tag.setBoolean("blackpink", (skin() & 2) != 0);
    }

    public void readAppearance(NBTTagCompound tag) {
        setSkin((tag.getBoolean("deepslate") ? 1 : 0) | (tag.getBoolean("blackpink") ? 2 : 0));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        writeAppearance(tag);
        tag.setByte("Action", (byte) action());
        tag.setInteger("Flee", fleeing);
        tag.setInteger("Safe", safeTicks);
        mined.write(tag, "MinedDrop");
        if (getHealth() <= 0) tag.setInteger("HitTimer", recentlyHit);
        trip.write(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        readAppearance(tag);
        setAction(MathHelper.clamp_int(tag.getByte("Action"), -IDLE_TICKS, DIG_TICKS));
        fleeing = MathHelper.clamp_int(tag.getInteger("Flee"), 0, 55);
        safeTicks = MathHelper.clamp_int(tag.getInteger("Safe"), 0, 50);
        mined.read(tag, "MinedDrop");
        if (getHealth() <= 0) {
            recentlyHit = MathHelper.clamp_int(tag.getInteger("HitTimer"), 0, 100);
            dataWatcher.updateObject(DEATH, (byte) deathTime);
        }
        trip.read(tag);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (SpawnTerrain.covered(worldObj, x, y, z, GrottolConfig.minimumDepth + 9)) setSkin(skin() | 1);
        return super.onSpawnWithEgg(data);
    }

    public static boolean habitat(BiomeGenBase biome) {
        return biome != null && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.MUSHROOM)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.END);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        if (GrottolConfig.spawnWeight == 0 || worldObj.provider.dimensionId != 0
            || worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return false;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (y < 1 || (MobConfig.recheckSpawnBiomes && !Habitats.GROTTOL.test(worldObj.getBiomeGenForCoords(x, z)))
            || worldObj.canBlockSeeTheSky(x, y, z)
            || worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z) > 0
            || worldObj.getBlockLightValue(x, y, z) > rand.nextInt(8)) return false;
        Block floor = worldObj.getBlock(x, y - 1, z);
        String name = Block.blockRegistry.getNameForObject(floor);
        if (floor != Blocks.stone && (name == null || !name.endsWith(":deepslate"))) return false;
        if (!SpawnTerrain.covered(worldObj, x, y, z, GrottolConfig.minimumDepth)) return false;
        for (EntityGrottol other : worldObj
            .getEntitiesWithinAABB(EntityGrottol.class, boundingBox.expand(20, 20, 20))) {
            if (other != this && other.isEntityAlive() && getDistanceSqToEntity(other) <= 400) return false;
        }
        return super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    boolean canDig() {
        if (ridingEntity != null || getLeashed()) return false;
        // A stationary mob can take several ticks to regain onGround after loading.
        if (!onGround && (action() <= 0 || motionY > 0
            || worldObj.getCollidingBoundingBoxes(this, boundingBox.getOffsetBoundingBox(0, -0.01, 0))
                .isEmpty()))
            return false;
        Block floor = ground();
        Material material = floor.getMaterial();
        return floor != Blocks.bedrock && floor != Blocks.obsidian
            && (material == Material.rock || material == Material.ground
                || material == Material.grass
                || material == Material.sand
                || material == Material.clay);
    }

    private Block ground() {
        return worldObj.getBlock(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY - 0.1),
            MathHelper.floor_double(posZ));
    }

    @Override
    protected boolean canDespawn() {
        return ridingEntity == null && !hasCustomNameTag();
    }

    @Override
    public boolean hitByEntity(Entity attacker) {
        if (attacker instanceof EntityPlayer && capture((EntityPlayer) attacker)) return true;
        return super.hitByEntity(attacker);
    }

    private boolean capture(EntityPlayer player) {
        if (capturing || !isEntityAlive()) return true;
        ItemStack tool = player.getHeldItem();
        if (tool == null || EnchantmentHelper.getEnchantmentLevel(Enchantment.silkTouch.effectId, tool) == 0)
            return false;
        if (worldObj.isRemote) return true;
        capturing = true;
        EntityItem item = new EntityItem(worldObj, posX, posY, posZ, MMItems.CAPTURED_GROTTOL.capture(this));
        item.delayBeforeCanPickup = 10;
        if (!worldObj.spawnEntityInWorld(item)) {
            capturing = false;
            return true;
        }
        playSound("dig.stone", 1F, 0.8F);
        worldObj.playAuxSFX(
            2001,
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY),
            MathHelper.floor_double(posZ),
            Block.getIdFromBlock(Blocks.diamond_ore));
        if (ridingEntity != null) mountEntity(null);
        setDead();
        MMAchievements.capture(player);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!isEntityAlive() || capturing || source.getEntity() instanceof EntityLiving) return false;
        if (!(source.getEntity() instanceof EntityPlayer) || source.canHarmInCreative())
            return super.attackEntityFrom(source, amount);
        EntityPlayer player = (EntityPlayer) source.getEntity();
        if (source.getSourceOfDamage() != player) return false;
        if (capture(player)) return false;
        if (!ForgeHooks.canHarvestBlock(Blocks.diamond_ore, player, 0)) {
            if (!worldObj.isRemote && ticksExisted >= nextClink) {
                playSound("random.anvil_land", 0.4F, 2F);
                nextClink = ticksExisted + 5;
            }
            return false;
        }
        diamonds = EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, player.getHeldItem()) > 0 ? 2
            : 1;
        try {
            boolean hit = super.attackEntityFrom(source, getHealth());
            if (hit && !worldObj.isRemote && getHealth() <= 0) MMAchievements.mine(player, diamonds == 2);
            return hit;
        } finally {
            diamonds = 0;
            mined.track(null);
        }
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (byPlayer && diamonds > 0) mined.track(dropItem(Items.diamond, diamonds));
    }

    @Override
    public void playSound(String name, float volume, float pitch) {
        if ("mobrewindmm:grottol.break".equals(name)) {
            if (!worldObj.isRemote) super.playSound(name, 1F, 1.3F);
        } else super.playSound(name, volume, pitch);
    }

    @Override
    protected String getDeathSound() {
        return "mobrewindmm:grottol.break";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!isEntityAlive()) return;
        if (worldObj.isRemote) {
            effects();
            return;
        }
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL && !isNoDespawnRequired() && !hasCustomNameTag()) {
            setDead();
            return;
        }
        if (ridingEntity instanceof EntityMinecart) trip.tick(this, (EntityMinecart) ridingEntity);
        else {
            trip.clear();
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            if (ticksExisted % 6 == 0 && dx * dx + dz * dz > 0.0025 && onGround)
                playSound("mobrewindmm:grottol.step", 1, 1.8F);
        }
    }

    @Override
    protected void onDeathUpdate() {
        if (worldObj.isRemote && deathTime == 0) deathTime = dataWatcher.getWatchableObjectByte(DEATH);
        if (++deathTime < DEATH_TICKS) {
            if (!worldObj.isRemote) dataWatcher.updateObject(DEATH, (byte) deathTime);
            return;
        }
        if (!worldObj.isRemote && mined.ready()) {
            // The resting body box is centered at (0, -.5, -1) around the pivot (0, 19, 0).
            // Its final flip is -3.5 radians on top of the ten-degree rest tilt.
            double tilt = -Math.toRadians(10) - 3.5;
            double y = 19 - .5 * Math.cos(tilt) + Math.sin(tilt);
            double z = -.5 * Math.sin(tilt) - Math.cos(tilt);
            mined.release(this, 0, 1.5078125 - y / 16, z / 16);
        }
        // Vanilla awards XP and removes the entity when its counter reaches 20.
        deathTime = 19;
        super.onDeathUpdate();
        deathTime = DEATH_TICKS;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == MUSIC) GrottolMusic.play(this);
        else if (status == DIG_DUST) dust();
        else super.handleHealthUpdate(status);
    }

    @SideOnly(Side.CLIENT)
    private void dust() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY - 0.1),
            z = MathHelper.floor_double(posZ);
        String particle = "blockcrack_" + Block.getIdFromBlock(ground()) + "_" + worldObj.getBlockMetadata(x, y, z);
        double angle = Math.toRadians(renderYawOffset);
        double frontX = posX - Math.sin(angle) * 0.5, frontZ = posZ + Math.cos(angle) * 0.5;
        for (int i = 0; i < 8; i++) worldObj.spawnParticle(
            particle,
            frontX + rand.nextGaussian() * 0.25,
            posY + 0.05 + rand.nextGaussian() * 0.025,
            frontZ + rand.nextGaussian() * 0.25,
            rand.nextGaussian() * 0.1,
            rand.nextGaussian() * 0.1,
            rand.nextGaussian() * 0.1);
    }

    @SideOnly(Side.CLIENT)
    private void effects() {
        if (rand.nextInt(15) != 0) return;
        double x = posX + rand.nextFloat() - 0.5;
        double y = posY + 0.5 + rand.nextFloat() * 0.6;
        double z = posZ + rand.nextFloat() - 0.5;
        if (ridingEntity instanceof EntityMinecart && (skin() & 2) != 0)
            worldObj.spawnParticle("note", x, y, z, rand.nextDouble() * 0.5, 0, 0);
        else GrottolSparkle.spawn(worldObj, x, y, z);
    }
}
