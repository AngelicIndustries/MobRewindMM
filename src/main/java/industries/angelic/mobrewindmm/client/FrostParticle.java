package industries.angelic.mobrewindmm.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;

import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw.Action;

public final class FrostParticle extends EntityFX {

    private enum Kind {
        FLAKE,
        SWIRL,
        GROW,
        SHRINK,
        CONSTANT,
        RING,
        PULSE
    }

    private static final List<FrostParticle> VISIBLE = new ArrayList<>();
    private static final Comparator<FrostParticle> FAR_FIRST = Comparator.comparingDouble((FrostParticle p) -> p.depth)
        .reversed();
    private static final IIcon[] SNOW = new IIcon[8];
    private static IIcon mist, ring;
    private final Kind kind;
    private final float size, opacity;
    private double yaw, pitch, phase, spread, depth;

    public static void register(TextureMap atlas) {
        for (int i = 0; i < SNOW.length; i++) SNOW[i] = atlas.registerIcon("mobrewindmm:frost_snowflake_" + i);
        mist = atlas.registerIcon("mobrewindmm:frost_cloud_soft");
        ring = atlas.registerIcon("mobrewindmm:frost_ring");
    }

    private FrostParticle(Entity e, Kind type, Vec3 origin, Vec3 speed, int duration, float radius, float shade,
        float alpha) {
        super(e.worldObj, origin.xCoord, origin.yCoord, origin.zCoord);
        kind = type;
        particleMaxAge = duration;
        size = radius;
        opacity = alpha;
        particleRed = particleGreen = shade;
        particleBlue = 1;
        noClip = true;
        switch (type) {
            case FLAKE, SWIRL -> {
                particleIcon = SNOW[rand.nextInt(SNOW.length)];
                phase = rand.nextInt(120) * 0.2;
                spread = rand.nextFloat();
            }
            case RING, PULSE -> particleIcon = ring;
            default -> {
                particleIcon = mist;
                speed = scale(speed, 0.5);
            }
        }
        motionX = speed.xCoord;
        motionY = speed.yCoord;
        motionZ = speed.zCoord;
        Minecraft.getMinecraft().effectRenderer.addEffect(this);
    }

    @Override
    public int getFXLayer() {
        return 2;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge >= particleMaxAge) {
            setDead();
            return;
        }
        particleAge++;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98;
        motionY *= 0.98;
        motionZ *= 0.98;
        if (kind == Kind.SWIRL) {
            double amplitude = spread * 4 * particleAge / particleMaxAge;
            double lateral = amplitude * Math.cos(phase), up = amplitude * Math.sin(phase);
            moveEntity(
                lateral * Math.cos(yaw) - up * Math.sin(pitch) * Math.sin(yaw),
                up * Math.cos(pitch),
                -lateral * Math.sin(yaw) - up * Math.sin(pitch) * Math.cos(yaw));
            phase += 0.2;
        }
        // Snow and rings advance their own clock in addition to the normal particle tick.
        if (particleIcon != mist) particleAge++;
    }

    @Override
    public void renderParticle(Tessellator batch, float partial, float x, float y, float z, float xUp, float zUp) {
        // Project the interpolated center onto the normal of the camera-facing quad.
        // Keep vanilla ticking and visibility checks, but draw after water has filled the depth buffer.
        double dx = prevPosX + (posX - prevPosX) * partial - interpPosX;
        double dy = prevPosY + (posY - prevPosY) * partial - interpPosY;
        double dz = prevPosZ + (posZ - prevPosZ) * partial - interpPosZ;
        depth = (dz * x - dx * z) * y + dy * (z * xUp - x * zUp);
        VISIBLE.add(this);
    }

    private void draw(Tessellator batch, float partial) {
        batch.setBrightness(getBrightnessForRender(partial));
        float t = Math.min(1, (particleAge + partial) / particleMaxAge);
        float fade = (float) Math.pow(2000, -t);
        if (particleIcon == ring) {
            particleAlpha = opacity * 0.95F * (1 - t) + 0.05F;
            particleScale = size * (kind == Kind.PULSE ? 1 - t - fade : t);
            float sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw), sp = (float) Math.sin(pitch);
            super.renderParticle(batch, partial, cy, (float) Math.cos(pitch), -sy, -sy * sp, -cy * sp);
            return;
        }
        if (particleIcon == mist) {
            particleAlpha = Math.max(0.01F, 0.2F * (1 - (float) Math.exp(5 * (t - 1)) - fade));
            particleScale = size * 0.5F
                * (kind == Kind.SHRINK ? 1.3F - 0.7F * t : kind == Kind.GROW ? 0.3F + 0.7F * t : 1);
        } else particleAlpha = Math.max(0.01F, 1 - (float) Math.exp(10 * (t - 1)) - fade);
        super.renderParticle(
            batch,
            partial,
            ActiveRenderInfo.rotationX,
            ActiveRenderInfo.rotationXZ,
            ActiveRenderInfo.rotationZ,
            ActiveRenderInfo.rotationYZ,
            ActiveRenderInfo.rotationXY);
    }

    static void drawBatch(float partial) {
        if (VISIBLE.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            VISIBLE.sort(FAR_FIRST);
            mc.entityRenderer.enableLightmap(partial);
            mc.getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glAlphaFunc(GL11.GL_GREATER, 1F / 255);
            Tessellator batch = Tessellator.instance;
            batch.startDrawingQuads();
            for (FrostParticle fx : VISIBLE) fx.draw(batch, partial);
            batch.draw();
        } finally {
            VISIBLE.clear();
            mc.entityRenderer.disableLightmap(partial);
            GL11.glPopAttrib();
        }
    }

    private static Vec3 pos(Entity e) {
        return Vec3.createVectorHelper(e.posX, e.posY, e.posZ);
    }

    private static Vec3 scale(Vec3 v, double s) {
        return Vec3.createVectorHelper(v.xCoord * s, v.yCoord * s, v.zCoord * s);
    }

    private static Vec3 offset(Vec3 p, Vec3 v, double s) {
        return p.addVector(v.xCoord * s, v.yCoord * s, v.zCoord * s);
    }

    private static float random(Entity e) {
        return e.worldObj.rand.nextFloat();
    }

    private static double jitter(Entity e) {
        return random(e) * 2 - 1;
    }

    private static Vec3 noise(Entity e, double amount) {
        return Vec3.createVectorHelper(jitter(e) * amount, jitter(e) * amount, jitter(e) * amount);
    }

    private static Vec3 radial(Entity e, double r) {
        Vec3 p = Vec3.createVectorHelper(r, 0, 0);
        p.rotateAroundY(random(e) * 6.2831855F);
        p.rotateAroundX(random(e) * 6.2831855F);
        return p;
    }

    private static void ring(Entity e, Vec3 p, Vec3 v, double yaw, double pitch, int life, float size, boolean ball,
        boolean pulse) {
        FrostParticle fx = new FrostParticle(
            e,
            pulse ? Kind.PULSE : Kind.RING,
            p,
            v,
            life,
            size,
            ball ? 0.9F : 1,
            ball ? 0.4F : 1);
        fx.yaw = yaw;
        fx.pitch = pitch;
    }

    private static double divergence(Entity e, double axis) {
        return 0.56 * axis + 0.175 * jitter(e) * Math.sqrt(Math.max(0, 1 - axis * axis));
    }

    static void breath(Entity e) {
        double yaw = Math.toRadians(-e.rotationYaw), pitch = Math.toRadians(-e.rotationPitch);
        double x = Math.sin(yaw) * Math.cos(pitch), y = Math.sin(pitch), z = Math.cos(yaw) * Math.cos(pitch);
        Vec3 dir = Vec3.createVectorHelper(x, y, z), p = pos(e);
        if (e.ticksExisted % 8 == 0) ring(e, p, scale(dir, 0.5), yaw, -pitch, 40, 27.5F, false, false);
        for (int i = 0; i < 6; i++) {
            FrostParticle flake = new FrostParticle(e, Kind.SWIRL, p, scale(dir, 0.56), 37, 1, 1, 1);
            flake.yaw = yaw;
            flake.pitch = pitch;
        }
        for (int i = 0; i < 5; i++) {
            Vec3 v = Vec3.createVectorHelper(divergence(e, x), divergence(e, y), divergence(e, z));
            new FrostParticle(e, Kind.GROW, p, v, 40, 10 + 20 * random(e), 0.75F + random(e) * 0.15F, 1);
        }
    }

    static void ball(Entity e) {
        Vec3 p = pos(e), v = Vec3.createVectorHelper(e.motionX, e.motionY, e.motionZ);
        for (int i = 0; i < 5; i++) {
            Vec3 drift = noise(e, 0.02);
            if (i == 4) new FrostParticle(e, Kind.SHRINK, p, drift, 40, 10 + 20 * random(e), 1, 1);
            else new FrostParticle(
                e,
                Kind.SHRINK,
                offset(p, drift, 1),
                drift,
                20,
                20 + 40 * random(e),
                0.75F + random(e) * 0.15F,
                1);
            Vec3 flake = noise(e, 0.1);
            new FrostParticle(e, Kind.FLAKE, offset(offset(p, v, 1), flake, -20), flake, 40, 1, 1, 1);
        }
        boolean launch = e.ticksExisted == 1;
        if (launch || e.ticksExisted % 3 == 0) {
            double yaw = Math.atan2(e.motionX, e.motionZ),
                pitch = Math.PI - Math.atan2(e.motionY, Math.hypot(e.motionX, e.motionZ));
            ring(e, launch ? p : offset(p, v, 1.5), scale(v, 0), yaw, pitch, launch ? 20 : 40, 32, true, !launch);
        }
    }

    static void shatter(Entity e) {
        for (int i = 0; i < 18; i++) {
            Vec3 v = radial(e, 0.3 * random(e));
            if (i < 8) new FrostParticle(
                e,
                Kind.GROW,
                offset(pos(e), v, 1),
                v,
                40,
                10 + 20 * random(e),
                0.75F + random(e) * 0.15F,
                1);
            else new FrostParticle(e, Kind.FLAKE, offset(pos(e), v, 1), v, 40, 1, 1, 1);
        }
    }

    private static void trail(EntityFrostmaw e, Vec3 from, Vec3 to, boolean right) {
        if (from == null || to == null) return;
        double length = from.distanceTo(to);
        if (length > 16) return;
        int steps = (int) (length * (right ? 2 : 2.5));
        Vec3 motion = Vec3.createVectorHelper(e.motionX, e.motionY, e.motionZ);
        for (int i = 0; i < steps; i++) {
            Vec3 point = offset(from, from.subtract(to), (double) i / steps);
            for (int j = 0; j < 6; j++) {
                Vec3 p = offset(point, noise(e, 0.5), 1);
                if (j < 4) new FrostParticle(e, Kind.FLAKE, p, motion.addVector(0, -0.01, 0), 40, 1, 1, 1);
                else new FrostParticle(e, Kind.SHRINK, p, motion, 40, 10 + 10 * random(e), 0.8F + random(e) * 0.1F, 1);
            }
        }
    }

    public static void boss(EntityFrostmaw e) {
        int t = e.frame();
        Action a = e.action();
        if (a == Action.SLAM && t == 87) {
            double angle = Math.toRadians(e.rotationYaw);
            Vec3 hit = pos(e).addVector(-4 * Math.sin(angle), 0.2, 4 * Math.cos(angle));
            ring(e, hit, Vec3.createVectorHelper(0, 0, 0), 0, Math.PI / 2, 17, 60, false, false);
        }
        if (e.crystal()) {
            int roar = t - (a == Action.ACTIVATE ? 42 : a == Action.ACTIVATE_NO_CRYSTAL ? 24 : 0);
            if (t % 12 == 0
                && (a == Action.ROAR && t >= 8 && t < 65 || a == Action.ACTIVATE && roar >= 9 && roar < 66)) {
                for (int i = 0; i < 30; i++) {
                    double angle = i * Math.PI * 2 / 15, speed = i < 15 ? 0.9 : 0.65;
                    Vec3 v = Vec3.createVectorHelper(speed * Math.cos(angle), 0, speed * Math.sin(angle));
                    new FrostParticle(e, Kind.GROW, pos(e).addVector(0, 1, 0), v, 22, i < 15 ? 40 : 35, 0.75F, 1);
                }
            }
            if (a == Action.ICE_BALL && t < 12 && e.mouth != null) {
                for (int i = 0; i < 14; i++) {
                    Vec3 v = radial(e, 3.5), p = offset(e.mouth, v, 1);
                    if (i < 6) new FrostParticle(
                        e,
                        Kind.CONSTANT,
                        p,
                        scale(v, -0.1),
                        30,
                        5 + random(e) * 15,
                        0.75F + random(e) * 0.15F,
                        1);
                    else new FrostParticle(e, Kind.FLAKE, p, scale(v, -0.07), 40, 1, 1, 1);
                }
            }
            boolean first = t > 8 && t < 14;
            if ((a == Action.SWIPE || a == Action.SWIPE_TWICE)
                && (first || a == Action.SWIPE_TWICE && t > 19 && t < 25)) {
                if (first == e.left()) trail(e, e.lastRight, e.rightHand, true);
                else trail(e, e.lastLeft, e.leftHand, false);
            }
        }
        e.lastRight = e.rightHand;
        e.lastLeft = e.leftHand;
    }
}
