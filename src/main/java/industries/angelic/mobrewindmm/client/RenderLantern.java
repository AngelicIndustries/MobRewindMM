package industries.angelic.mobrewindmm.client;

import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.api.EyePassRenderer;
import com.gtnewhorizons.angelica.config.AngelicaConfig;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;

@Optional.Interface(iface = "com.gtnewhorizons.angelica.api.EyePassRenderer", modid = "angelica")
public final class RenderLantern extends RenderLiving implements EyePassRenderer {

    private static final boolean ANGELICA = Loader.isModLoaded("angelica");

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/entity/mmlantern.png");
    private static final ResourceLocation HALO = new ResourceLocation(MobRewindMM.MODID, "textures/particle/glow.png");

    public RenderLantern() {
        super(new LanternModel(false), 0.6F);
        if (ANGELICA) setRenderPassModel(new LanternModel(true));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase entity) {
        return 0;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        EntityLantern lantern = (EntityLantern) entity;
        super.doRender(entity, x, y, z, yaw, partial);
        if (!lantern.isInvisible() && lantern.deathTime <= 5 && !shadersActive()) {
            renderHalo(lantern, x, y, z, partial);
        }
    }

    private static boolean shadersActive() {
        return ANGELICA && hasShaderPack();
    }

    @Optional.Method(modid = "angelica")
    private static boolean hasShaderPack() {
        return AngelicaConfig.enableIris && IrisApi.getInstance()
            .isShaderPackInUse();
    }

    @Optional.Method(modid = "angelica")
    private static boolean shadowPass() {
        return IrisApi.getInstance()
            .isRenderingShadowPass();
    }

    // Angelica marks this render pass as ENTITY_EYES. A shader can apply its own bloom to the
    // emissive gel without receiving the camera-facing halo in its geometry or shadow buffers.
    @Override
    protected int shouldRenderPass(EntityLivingBase mob, int pass, float partial) {
        if (pass != 0 || mob.isInvisible() || mob.deathTime > 5 || !shadersActive() || shadowPass()) return -1;
        bindTexture(TEXTURE);
        return 1;
    }

    private void renderHalo(EntityLantern mob, double x, double y, double z, float partial) {
        // The 70-tick glow stays pinned to the mob. Start partway up the fade when tracking begins.
        float cycle = ((mob.ticksExisted + 17) % 70 + partial) / 35F;
        float opacity = 0.8F * (1 - Math.abs(cycle - 1));
        float radius = 2F;
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            // Draw behind the gel. Keep the depth test so foreground blocks occlude the light.
            GL11.glTranslated(x, y + mob.height * 0.8, z);
            GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            bindTexture(HALO);
            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            tess.setBrightness(0xF000F0);
            tess.setColorRGBA_F(0.8F, 0.95F, 0.35F, opacity);
            tess.setNormal(0, 0, 1);
            tess.addVertexWithUV(-radius, -radius, 0, 0, 1);
            tess.addVertexWithUV(radius, -radius, 0, 1, 1);
            tess.addVertexWithUV(radius, radius, 0, 1, 0);
            tess.addVertexWithUV(-radius, radius, 0, 0, 0);
            tess.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
