package industries.angelic.mobrewindmm.common.wrought;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.bobmowzie.mowziesmobs.server.item.ItemWroughtAxe;

import industries.angelic.mobrewindmm.config.WroughtConfig;

/** A tracked axe use or one of its visual ground fragments. Neither persists nor changes terrain. */
public final class AxeAttack extends Entity {

    private EntityPlayer owner;
    private double originX, originY, originZ;
    private float bearing;
    private static final String COOLDOWN = "MobRewindMMAxeUntil";

    public AxeAttack(World w) {
        super(w);
        noClip = true;
        setSize(.1F, .1F);
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0);
    }

    public int user() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public int data() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public boolean vertical() {
        return data() == 1;
    }

    public static boolean busy(EntityPlayer player) {
        long left = player.getEntityData()
            .getLong(COOLDOWN) - player.worldObj.getTotalWorldTime();
        return left > 0 && left <= 30;
    }

    static void melee(EntityPlayer player) {
        // 0.9 attacks per second with the modern half-tick readiness check.
        player.getEntityData()
            .setLong("MobRewindMMAxeReady", player.worldObj.getTotalWorldTime() + 22);
    }

    public static void use(EntityPlayer user, ItemStack stack) {
        if (user.worldObj.isRemote || user.getHeldItem() != stack || busy(user)) return;
        long remaining = user.getEntityData()
            .getLong("MobRewindMMAxeReady") - user.worldObj.getTotalWorldTime();
        if (remaining > 0 && remaining <= 22) return;
        AxeAttack a = new AxeAttack(user.worldObj);
        a.owner = user;
        a.dataWatcher.updateObject(20, user.getEntityId());
        a.dataWatcher.updateObject(21, user.onGround && user.isSneaking() ? 1 : 0);
        a.setPosition(user.posX, user.posY, user.posZ);
        if (!user.worldObj.spawnEntityInWorld(a)) return;
        user.getEntityData()
            .setLong(COOLDOWN, user.worldObj.getTotalWorldTime() + 30);
        if (WroughtConfig.breakableAxe) stack.damageItem(2, user);
    }

    static void debris(World world, int x, int y, int z, float speed) {
        Block block = world.getBlock(x, y, z);
        if (!block.isNormalCube() || block.hasTileEntity(world.getBlockMetadata(x, y, z))
            || world.getBlock(x, y + 1, z)
                .isNormalCube())
            return;
        AxeAttack a = new AxeAttack(world);
        a.dataWatcher.updateObject(21, Block.getIdFromBlock(block) << 4 | world.getBlockMetadata(x, y, z));
        a.setPosition(x + .5, y + 1, z + .5);
        a.motionY = speed;
        world.spawnEntityInWorld(a);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        if (user() == 0) {
            setPosition(posX, posY + motionY, posZ);
            motionY -= .08;
            if (ticksExisted > 18 || motionY < -.6) setDead();
            return;
        }
        if (owner == null || !owner.isEntityAlive()
            || owner.worldObj != worldObj
            || owner.getHeldItem() == null
            || !(owner.getHeldItem()
                .getItem() instanceof ItemWroughtAxe)) {
            setDead();
            return;
        }
        setPosition(owner.posX, owner.posY, owner.posZ);
        if (ticksExisted == 7) Wrought.sound(owner, "whoosh", .7F, 1.1F);
        if (!vertical() && ticksExisted == 11) {
            if (Impact.strike(owner, 4, 160, 7, 1.2F)) Wrought.sound(owner, "axe_hit", .3F, .5F);
        }
        if (vertical()) {
            if (ticksExisted == 14) {
                Impact.strike(owner, 4.5F, 40, 9, .8F);
                originX = posX;
                originY = owner.boundingBox.minY;
                originZ = posZ;
                bearing = owner.rotationYaw;
                Wrought.sound(owner, "slam", .3F, .5F);
                owner.worldObj.playSoundEffect(posX, posY, posZ, "random.explode", 2, .95F);
            }
            if (ticksExisted >= 16 && ticksExisted <= 25)
                Impact.wave(owner, originX, originY, originZ, bearing, ticksExisted - 15, false);
        }
        if (ticksExisted >= (vertical() ? 30 : 31)) setDead();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        setDead();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
