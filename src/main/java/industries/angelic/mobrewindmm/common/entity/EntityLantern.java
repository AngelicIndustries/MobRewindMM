package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.config.EntityLightConfig;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.SpawnRules;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.SpawnTerrain;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.config.LanternConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

public final class EntityLantern extends EntityAmbientCreature {

    public static final int PUFF_TICKS = 28;
    public static final int IMPULSE_TICK = 7;
    private static final int PUFF_WATCHER = 20;
    private static final byte PUFF_PARTICLES = 42;

    public EntityLantern(World world) {
        super(world);
        setSize(1F, 1F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(PUFF_WATCHER, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int puffTick() {
        return dataWatcher.getWatchableObjectByte(PUFF_WATCHER);
    }

    void setPuffTick(int tick) {
        dataWatcher.updateObject(PUFF_WATCHER, (byte) tick);
    }

    void puff() {
        playSound("mobrewindmm:lantern.puff", 0.6F, 1F + rand.nextFloat() * 0.2F);
        worldObj.setEntityState(this, PUFF_PARTICLES);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("PuffTick", (byte) puffTick());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setPuffTick(MathHelper.clamp_int(tag.getByte("PuffTick"), 0, PUFF_TICKS));
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        // The client has already interpolated its tracked position. There is no walking gait.
        prevLimbSwingAmount = limbSwingAmount = 0;
        fallDistance = 0;
        if (worldObj.isRemote) return;
        double drag = isInWater() ? 0.8 : handleLavaMovement() ? 0.5 : 0.91;
        moveEntity(motionX, motionY, motionZ);
        motionX *= drag;
        motionY *= drag;
        motionZ *= drag;
    }

    @Override
    protected void updateFallState(double distance, boolean grounded) {
        fallDistance = 0;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    public static boolean habitat(BiomeGenBase biome) {
        if (biome == null || BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)) return false;
        return biome == BiomeGenBase.roofedForest || biome.biomeID == BiomeGenBase.roofedForest.biomeID + 128
            || (BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                && BiomeDictionary.isBiomeOfType(biome, Type.MAGICAL));
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        if (LanternConfig.spawnWeight <= 0 || !SpawnRules.allowsDimension(this, worldObj.provider.dimensionId == 0))
            return false;
        int y = MathHelper.floor_double(boundingBox.minY);
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        if (MobConfig.recheckSpawnBiomes && !Habitats.LANTERN.test(worldObj.getBiomeGenForCoords(x, z))) return false;
        Block below = worldObj.getBlock(x, y - 1, z);
        if (below != Blocks.grass && !below.isLeaves(worldObj, x, y - 1, z) && !below.isWood(worldObj, x, y - 1, z))
            return false;
        return SpawnTerrain.surface(worldObj, x, y, z) && worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z) == 0
            && worldObj.getBlockLightValue(x, y, z) <= rand.nextInt(8)
            && super.getCanSpawnHere();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int count = rand.nextInt(3);
        if (looting > 0) count += Math.round(rand.nextFloat() * looting);
        if (count > 0) dropItem(MMItems.LUMINOUS_JELLY, count);
    }

    @Override
    protected void onDeathUpdate() {
        ++deathTime;
        if (worldObj.isRemote && deathTime == 1) particles(true);
        if (!worldObj.isRemote && deathTime == 2)
            playSound("mobrewindmm:lantern.pop", 1F, 0.8F + rand.nextFloat() * 0.4F);
        if (deathTime >= 25) setDead();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == PUFF_PARTICLES) particles(false);
        else super.handleHealthUpdate(status);
    }

    @SideOnly(Side.CLIENT)
    private void particles(boolean burst) {
        for (int i = 0; i < (burst ? 24 : 8); i++) {
            double angle = 2 * Math.PI * rand.nextDouble();
            double r = burst ? 0.48 : 0.22;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double y = posY + (burst ? rand.nextDouble() : -0.1);
            worldObj.spawnParticle("reddust", posX + r * dx, y, posZ + r * dz, 0.64, 0.97, 0.29);
            worldObj.spawnParticle(
                "fireworksSpark",
                posX + r * dx,
                y,
                posZ + r * dz,
                dx * r * 0.2,
                burst ? 0.15 * (rand.nextFloat() - 0.5) : -0.09,
                dz * r * 0.2);
        }
    }

    // Angelica adds IDynamicLightSource to Entity on the client. These virtual overrides let its
    // tracker handle motion, removal and chunk updates. Supernova consumes the RGB channels via Angelica.
    @Optional.Method(modid = "angelica")
    @SideOnly(Side.CLIENT)
    public int angelica$getLuminance() {
        return isEntityAlive() && !isInvisible() && EntityLightConfig.isEntityTypeEnabled(EntityLantern.class) ? 12 : 0;
    }

    @Optional.Method(modid = "angelica")
    @SideOnly(Side.CLIENT)
    public int angelica$getLuminanceRGB() {
        return BlockLightProvider.packRGB(5, 12, 2);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partialTicks) {
        return 0xF000F0;
    }

    @Override
    public float getBrightness(float partialTicks) {
        return 1.0F;
    }
}
