package industries.angelic.mobrewindmm.common;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

/** Keep only our own surviving Forge drop until its death animation finishes. */
public final class DeathDrop {

    private EntityItem rolled;
    private ItemStack pending;

    public void track(EntityItem item) {
        rolled = item;
    }

    public void defer(LivingDropsEvent event) {
        if (rolled != null && event.drops.remove(rolled)) pending = rolled.getEntityItem();
        rolled = null;
    }

    public void write(NBTTagCompound tag, String key) {
        if (pending != null) tag.setTag(key, pending.writeToNBT(new NBTTagCompound()));
    }

    public void read(NBTTagCompound tag, String key) {
        rolled = null;
        pending = ItemStack.loadItemStackFromNBT(tag.getCompoundTag(key));
    }

    public boolean ready() {
        return pending != null;
    }

    /** Local coordinates in blocks, before the renderer's turn by 180 degrees minus body yaw. */
    public void release(EntityLivingBase mob, double x, double y, double z) {
        if (pending == null || mob.worldObj.isRemote) return;
        double yaw = Math.toRadians(mob.renderYawOffset);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        EntityItem item = new EntityItem(
            mob.worldObj,
            mob.posX - cos * x + sin * z,
            mob.posY + y,
            mob.posZ - sin * x - cos * z,
            pending);
        pending = null;
        // Vanilla's random toss would send the item away from the pose.
        item.motionX = item.motionY = item.motionZ = 0;
        item.delayBeforeCanPickup = 10;
        mob.worldObj.spawnEntityInWorld(item);
    }
}
