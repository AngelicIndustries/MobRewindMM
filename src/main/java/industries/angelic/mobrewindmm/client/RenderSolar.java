package industries.angelic.mobrewindmm.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.common.savanna.SolarEffect;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;

public final class RenderSolar extends Render {

    private static final FloatBuffer MATRIX = org.lwjgl.BufferUtils.createFloatBuffer(16);
    private static final ResourceLocation SUN = new ResourceLocation("mobrewindmm:textures/effects/sun_effect.png");
    static final ResourceLocation SPARK = new ResourceLocation("mobrewindmm:textures/particle/sun_no_glow.png");
    private static final ResourceLocation CHARGE = new ResourceLocation("mobrewindmm:textures/particle/sun_nova.png");
    private static final ResourceLocation[] NOVA = new ResourceLocation[16];
    private static final SunMesh SUN_MESH = new SunMesh();

    static {
        for (int i = 0; i < NOVA.length; i++)
            NOVA[i] = new ResourceLocation("mobrewindmm:textures/effects/super_nova_" + (i + 1) + ".png");
    }

    static float sparkSize(float wave) {
        return 1.2F + .085F * wave;
    }

    static void sun(float wave, float factor, float glow) {
        draw(SUN, 0, 0, 0, () -> {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            Tessellator t = Tessellator.instance;
            t.startDrawing(GL11.GL_TRIANGLES);
            SUN_MESH.emit(t, null, wave, factor);
            t.draw();
            faceCamera();
            halo(glow);
        });
    }

    // The particle lasts nine ticks, is renewed every ten, and alternates between
    // scale 9 and 10 (12.5 and 13.5 for Umvuthi) over twelve linear intervals. It is independent of the sprite pulse.
    static float glowSize(Umvuthana bird, float partial) {
        if (bird.action() == Umvuthana.Act.DIE && bird.frame() >= 20) return 0;
        int tick = (bird.ticksExisted + 9) % 10;
        float previous = glowRadius(tick - 2);
        return previous + partial * (glowRadius(tick - 1) - previous) + (bird.boss() ? .35F : 0);
    }

    private static float glowRadius(int tick) {
        float phase = Math.max(0, tick) * (12F / 9F) % 2;
        return 1F - .1F * Math.abs(phase - 1);
    }

    static void spark(float wave, float glow) {
        draw(SPARK, 0, 0, 0, () -> {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            double size = faceCamera() * sparkSize(wave);
            quad(size, -size, size, 0, 0, 1, 1);
            halo(glow);
        });
    }

    static float previewScale() {
        // HUD renderers can scale X and Y while leaving depth unscaled. Use the screen X row.
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        float x = MATRIX.get(0), y = MATRIX.get(4), z = MATRIX.get(8);
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private static double faceCamera() {
        FloatBuffer matrix = MATRIX;
        matrix.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix);
        double scale = Math
            .sqrt(matrix.get(0) * matrix.get(0) + matrix.get(1) * matrix.get(1) + matrix.get(2) * matrix.get(2));
        GL11.glLoadIdentity();
        GL11.glTranslatef(matrix.get(12), matrix.get(13), matrix.get(14));
        return scale;
    }

    private static void halo(float glow) {
        if (glow > 0) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(RenderLantern.HALO);
            // Let the particle silhouette carry the light. Keep the original
            // .1 / .4 texture cutoff when drawing the glow at full brightness.
            GL11.glColor4f(1, 1, .3F, 1);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GEQUAL, .25F);
            // Two alpha layers keep the square inner sprite from showing through the disc.
            quad(glow, -glow, glow, 0, 0, 1, 1);
            quad(glow, -glow, glow, 0, 0, 1, 1);
        }

    }

    private static void nova(double age) {
        double fraction = Math.min(1, age / 40);
        double extent = 2 * (3 * Math.sqrt(fraction) + .05 * Math.cos(age * 3));
        GL11.glColor4f(1, 1, 1, (float) (.4 * (1 - Math.pow(fraction, 4))));
        for (int i = 2; i <= 5; i++) {
            double size = extent * i / 5;
            for (int face = 0; face < 6; face++) {
                GL11.glPushMatrix();
                if (face < 4) GL11.glRotatef(90 * face, 0, 1, 0);
                else GL11.glRotatef(face == 4 ? 90 : -90, 1, 0, 0);
                GL11.glTranslated(0, 0, size);
                quad(size, -size, size, 0, 0, 1, 1);
                GL11.glPopMatrix();
            }
        }
    }

    private static final ResourceLocation DART = new ResourceLocation("mobrewindmm:textures/entity/dart.png");

    // RenderArrow only needs the arrow's orientation. Keep this pose out of the world.
    private static final class DartRenderer extends RenderArrow {

        private final EntityArrow pose = new EntityArrow(null);

        @Override
        protected ResourceLocation getEntityTexture(EntityArrow arrow) {
            return DART;
        }

        void render(SolarEffect e, double x, double y, double z, float partial) {
            Vec3 tip = e.end();
            double dx = tip.xCoord - e.posX, dy = tip.yCoord - e.posY, dz = tip.zCoord - e.posZ;
            pose.prevRotationYaw = pose.rotationYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
            pose.prevRotationPitch = pose.rotationPitch = (float) Math
                .toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            setRenderManager(RenderManager.instance);
            doRender(pose, x, y, z, 0, partial);
        }
    }

    private DartRenderer dart;
    private static final ResourceLocation STRIKE = new ResourceLocation("mobrewindmm:textures/effects/sunstrike.png");
    private static final ResourceLocation BEAM = new ResourceLocation("mobrewindmm:textures/effects/solar_beam.png");

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((SolarEffect) e).kind() == SolarEffect.STRIKE ? STRIKE : BEAM;
    }

    private static void draw(ResourceLocation texture, double x, double y, double z, Runnable pass) {
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(texture);
            GL11.glColor4f(1, 1, 1, 1);
            pass.run();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void quad(double w, double low, double high, double u, double v, double du, double dv) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(-w, low, 0, u, v + dv);
        t.addVertexWithUV(-w, high, 0, u, v);
        t.addVertexWithUV(w, high, 0, u + du, v);
        t.addVertexWithUV(w, low, 0, u + du, v + dv);
        t.draw();
    }

    private static void scorch(SolarEffect e) {
        int cx = (int) Math.floor(e.posX), cy = (int) Math.floor(e.posY), cz = (int) Math.floor(e.posZ);
        int variant = e.getEntityId();
        double du = ((variant & 1) == 0 ? 1 : -1) / (16 * 2.4);
        double dv = ((variant & 2) == 0 ? 1 : -1) / (2 * 2.4);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
            for (int y = cy - 1; y >= cy - 2; y--) {
                net.minecraft.util.AxisAlignedBB box = e.worldObj.getBlock(x, y, z)
                    .getCollisionBoundingBoxFromPool(e.worldObj, x, y, z);
                if (box == null) continue;
                double h = box.maxY - e.posY;
                if (h > .1) break;
                float light = e.worldObj.getLightBrightness(x, y + 1, z);
                t.setColorRGBA_F(
                    1,
                    1,
                    1,
                    (float) ((.6 + .2 * ((variant >> 2) & 255) / 255) * light * Math.max(0, 1 + h * .5)));
                for (int corner = 0; corner < 4; corner++) {
                    double dx = (corner < 2 ? box.minX : box.maxX) - e.posX;
                    double dz = (corner == 0 || corner == 3 ? box.minZ : box.maxZ) - e.posZ;
                    t.addVertexWithUV(dx, h + 1 / 64D, dz, .78125 + dx * du, .75 + dz * dv);
                }
                break;
            }
        }
        t.draw();
    }

    private void beamCap(double x, double y, double z, int frame) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
        quad(1.3, -1.3, 1.3, frame / 16D, 0, 1 / 16D, .5);
        GL11.glPopMatrix();
    }

    private static void beam(double dx, double dy, double dz, double width, int frame) {
        double h = Math.sqrt(dx * dx + dz * dz), len = Math.sqrt(h * h + dy * dy);
        GL11.glRotated(Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
        GL11.glRotated(Math.toDegrees(Math.atan2(h, dy)), 1, 0, 0);
        for (int i = 0; i < 2; i++) {
            quad(width, 0, len, 0, .5 + (frame + 1) / 32D, 20 / 256D, -1 / 32D);
            GL11.glRotatef(90, 0, 1, 0);
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SolarEffect e = (SolarEffect) entity;
        if (e.kind() == SolarEffect.DART) {
            if (dart == null) dart = new DartRenderer();
            dart.render(e, x, y, z, partial);
            return;
        }
        double ticks = AnimationClock.sample(e, "solar", e.age(), partial);
        ResourceLocation texture = e.kind() == SolarEffect.NOVA ? (ticks < 44 ? CHARGE : NOVA[((int) ticks - 44) & 15])
            : getEntityTexture(e);
        draw(texture, x, y, z, () -> {
            if (e.kind() == SolarEffect.STRIKE) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                if (ticks > 40) {
                    scorch(e);
                    return;
                }
                boolean charging = ticks < 35;
                double progress = charging ? ticks / 35 : Math.min(.999, (ticks - 35) / 8);
                GL11.glPushMatrix();
                GL11.glRotatef(90, 1, 0, 0);
                GL11.glColor4f(1, 1, 1, charging ? .7F * (float) Math.min(1, 2 * progress) : 1);
                quad(1.6, -1.6, 1.6, (int) (11 * progress) / 16D, charging ? 0 : .5, 1 / 16D, .5);
                GL11.glPopMatrix();
                GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
                double v = charging ? 0 : (int) (32 * progress) / 32D;
                quad(
                    charging ? 2 - 1.75 * progress : 1,
                    0,
                    e.worldObj.getHeight() - e.posY,
                    .875,
                    v + 1 / 32D,
                    .125,
                    -1 / 32D);
            } else if (e.kind() == SolarEffect.BEAM) {
                Vec3 v = e.end();
                if (ticks < 21) return;
                // Two opening ticks, then alternate the last two sprites.
                int frame = ticks < 23 ? (int) (2 * (ticks - 21)) : 4 + ((int) (2 * ticks) & 1);
                double dx = v.xCoord - e.posX, dy = v.yCoord - e.posY, dz = v.zCoord - e.posZ;
                boolean local = e.source() == Minecraft.getMinecraft().thePlayer
                    && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0;
                if (!local) beamCap(0, 0, 0, frame);
                beamCap(dx, dy, dz, frame);
                if (local) GL11.glTranslated(0, -.4, 0);
                beam(dx, dy, dz, 1, frame);
            } else {
                if (e.kind() == SolarEffect.NOVA && ticks >= 44) {
                    nova(ticks - 44);
                    return;
                }
                double size = e.kind() == SolarEffect.NOVA ? ticks / 30 : Math.min(4, ticks / 4);
                GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
                GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
                if (e.kind() == SolarEffect.NOVA) quad(size, -size, size, 0, 0, 1, 1);
                else quad(size, -size, size, 5 / 16D, 0, 1 / 16D, .5);
            }
        });
    }

    @SubscribeEvent
    public void heal(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.renderViewEntity == null) return;
        for (Object entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof Umvuthana e) || e.healing() == 0
                || e.getDistanceSqToEntity(mc.renderViewEntity) > 72 * 72) continue;
            Entity t = mc.theWorld.getEntityByID(e.healing());
            if (t == null) continue;
            draw(
                BEAM,
                e.posX - RenderManager.renderPosX,
                e.posY + 1.4 - RenderManager.renderPosY,
                e.posZ - RenderManager.renderPosZ,
                () -> beam(t.posX - e.posX, t.posY + t.height * .5 - e.posY - 1.4, t.posZ - e.posZ, .08, 5));
        }
    }
}
