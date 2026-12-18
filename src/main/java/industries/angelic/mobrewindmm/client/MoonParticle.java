package industries.angelic.mobrewindmm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;

import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa.Action;

public final class MoonParticle extends EntityFX {

    private static final IIcon[] PHASES = new IIcon[5];
    private static IIcon ring, burst, glow, pixel;
    private final float size;
    private final boolean horizontal;

    public static void register(TextureMap atlas) {
        String[] names = { "full", "gibbous", "half", "crescent", "new" };
        for (int i = 0; i < names.length; i++) PHASES[i] = atlas.registerIcon("mobrewindmm:moon_" + names[i]);
        ring = atlas.registerIcon("mobrewindmm:ring_big");
        burst = atlas.registerIcon("mobrewindmm:burst_messy");
        glow = atlas.registerIcon("mobrewindmm:glow");
        pixel = atlas.registerIcon("mobrewindmm:naga_pixel");
    }

    private MoonParticle(EntityLivingBase e, IIcon icon, double x, double y, double z, float size, int ticks,
        boolean flat) {
        super(e.worldObj, x, y, z);
        this.size = size;
        horizontal = flat;
        particleIcon = icon;
        particleMaxAge = ticks;
        particleRed = icon == burst || icon == glow ? .7F : .85F;
        particleGreen = icon == burst || icon == glow ? .55F : .65F;
        particleBlue = 1;
        if (!flat && icon != pixel && icon != glow) particleRed = particleGreen = 1;
        motionX = motionY = motionZ = 0;
        noClip = true;
        Minecraft.getMinecraft().effectRenderer.addEffect(this);
    }

    @Override
    public int getFXLayer() {
        return 2;
    }

    @Override
    public int getBrightnessForRender(float partial) {
        return 0xf000f0;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (++particleAge >= particleMaxAge) {
            setDead();
            return;
        }
        if (particleIcon == pixel) {
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY = .9 * motionY + .003;
            motionZ *= .9;
        }
    }

    @Override
    public void renderParticle(Tessellator batch, float partial, float x, float y, float z, float ux, float uz) {
        float t = Math.min(1, (particleAge + partial) / particleMaxAge);
        float rise = (float) Math.pow(t, .6), root = (float) Math.sqrt(t);
        if (horizontal) {
            particleScale = size * .5F * rise;
            particleAlpha = 1 - root;
            super.renderParticle(batch, partial, 1, 0, 0, 0, 1);
            return;
        }
        if (particleIcon == pixel) {
            particleScale = size * .5F * (1 - t * t);
            particleAlpha = 1 - root;
        } else {
            particleScale = size * .5F * (1 + 7 * (1 - rise) * root);
            particleAlpha = Math.max(0, Math.min(1, Math.min((t - .05F) * 10, (1 - t) * 2)));
            if (particleIcon == glow) particleAlpha *= .3F;
        }
        super.renderParticle(batch, partial, x, y, z, ux, uz);
    }

    public static void cast(EntityPlayer player, int phase) {
        double x = player.posX, y = player.boundingBox.minY + player.height * .5, z = player.posZ;
        new MoonParticle(player, burst, x, y, z, 130, 20, true);
        new MoonParticle(player, ring, x, y, z, 100, 15, true);
        new MoonParticle(player, glow, x, y, z, 130, 20, true);
        Minecraft mc = Minecraft.getMinecraft();
        boolean first = player == mc.thePlayer && mc.gameSettings.thirdPersonView == 0;
        y = player.boundingBox.maxY + .65;
        if (first) {
            Vec3 look = player.getLookVec();
            double yaw = Math.toRadians(player.rotationYaw);
            x += look.xCoord - .76 * Math.cos(yaw);
            z += look.zCoord - .76 * Math.sin(yaw);
            y = player.posY + look.yCoord - .2;
        }
        new MoonParticle(player, PHASES[phase], x, y, z, first ? 4.3F : 5, 25, false);
        new MoonParticle(player, glow, x, y, z, first ? 3.44F : 4, 25, false);
        scatter(player, x, y, z, 60);
        for (EntityLivingBase e : player.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, player.boundingBox.expand(10, 10, 10))) {
            if (e != player && e.isEntityAlive() && e.getDistanceSqToEntity(player) <= 100)
                scatter(e, e.posX, e.boundingBox.minY + e.height * .5, e.posZ, 30);
        }
    }

    private static void scatter(EntityLivingBase e, double x, double y, double z, int count) {
        for (int i = 0; i < count; i++) {
            MoonParticle p = new MoonParticle(
                e,
                pixel,
                x,
                y,
                z,
                2,
                10 + e.getRNG()
                    .nextInt(10),
                false);
            double a = p.rand.nextDouble() * 2 * Math.PI, dy = p.rand.nextDouble() * 2 - 1;
            double velocity = count == 60 ? .15 + p.rand.nextDouble() * .4 : .05 + p.rand.nextDouble() * .1;
            double radial = Math.sqrt(1 - dy * dy) * velocity;
            p.motionY = velocity * dy;
            p.motionX = radial * Math.cos(a);
            p.motionZ = radial * Math.sin(a);
        }
    }

    public static void transform(EntityElokosa e) {
        int f = e.frame();
        if (e.action() == Action.DUSK && f > 6 && f < 14) scatter(e, e.posX, e.posY + .35, e.posZ, 18);
        else if (e.action() == Action.DAWN && f > 1 && f < 9) scatter(e, e.posX, e.posY + .8, e.posZ, 26);
        else if (e.night() && e.getRNG()
            .nextInt(15) == 0) scatter(
                e,
                e.posX,
                e.posY + e.getRNG()
                    .nextFloat() * e.height,
                e.posZ,
                1);
    }
}
