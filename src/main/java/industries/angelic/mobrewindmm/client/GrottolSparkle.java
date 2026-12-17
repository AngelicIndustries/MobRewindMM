package industries.angelic.mobrewindmm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import industries.angelic.mobrewindmm.MobRewindMM;

public final class GrottolSparkle extends EntityFX {

    private static IIcon icon;

    public static void register(TextureMap atlas) {
        icon = atlas.registerIcon(MobRewindMM.MODID + ":grottol_sparkle");
    }

    public static void spawn(World world, double x, double y, double z) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new GrottolSparkle(world, x, y, z));
    }

    private GrottolSparkle(World world, double x, double y, double z) {
        super(world, x, y, z);
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
        particleMaxAge = 13;
        setParticleIcon(icon);
    }

    @Override
    public int getFXLayer() {
        return 2;
    }

    @Override
    public void renderParticle(Tessellator buffer, float partial, float x, float z, float yz, float xy, float xz) {
        float progress = Math.min(1, (particleAge + partial) / particleMaxAge);
        float pulse = 4 * progress * (1 - progress);
        particleScale = 4 * pulse;
        particleAlpha = Math.max(0.01F, pulse);
        super.renderParticle(buffer, partial, x, z, yz, xy, xz);
    }
}
