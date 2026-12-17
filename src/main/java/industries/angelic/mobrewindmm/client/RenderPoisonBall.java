package industries.angelic.mobrewindmm.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityPoisonBall;

public final class RenderPoisonBall extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/effects/poison_ball.png");
    private final ModelRig.Bone core, shell;

    public RenderPoisonBall() {
        ModelBase model = new ModelBase() {};
        model.textureHeight = model.textureWidth = 32;
        ModelRig rig = new ModelRig(model, ModelRig.Source.BALL);
        core = rig.bone("inner");
        shell = rig.bone("outer");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityPoisonBall ball = (EntityPoisonBall) entity;
        double dx = ball.lastVX + partial * (ball.motionX - ball.lastVX);
        double dy = ball.lastVY + partial * (ball.motionY - ball.lastVY);
        double dz = ball.lastVZ + partial * (ball.motionZ - ball.lastVZ);
        core.rotateAngleX = shell.rotateAngleX = (float) Math.atan2(Math.hypot(dx, dz), dy);
        bindEntityTexture(entity);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glColor4f(1, 1, 1, 1);
            core.render(0.0625F);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 0.6F);
            shell.render(0.0625F);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
