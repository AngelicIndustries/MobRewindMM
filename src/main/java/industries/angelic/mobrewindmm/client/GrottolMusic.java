package industries.angelic.mobrewindmm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.ResourceLocation;

import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;

public final class GrottolMusic extends MovingSound {

    private final EntityGrottol rider;

    private GrottolMusic(EntityGrottol rider) {
        super(new ResourceLocation(MobRewindMM.MODID, "grottol.music"));
        this.rider = rider;
        update();
    }

    public static void play(EntityGrottol rider) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new GrottolMusic(rider));
    }

    @Override
    public void update() {
        donePlaying = !rider.isEntityAlive() || !(rider.ridingEntity instanceof EntityMinecart)
            || Minecraft.getMinecraft().theWorld != rider.worldObj;
        xPosF = (float) rider.posX;
        yPosF = (float) rider.posY;
        zPosF = (float) rider.posZ;
    }
}
