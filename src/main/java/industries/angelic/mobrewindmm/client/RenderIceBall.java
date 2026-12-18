package industries.angelic.mobrewindmm.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.mobrewindmm.MobRewindMM;

public final class RenderIceBall extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/effects/ice_ball.png");
    private final ModelRig.Bone core, shell, outer;

    public RenderIceBall() {
        ModelBase model = new ModelBase() {};
        model.textureHeight = 64;
        model.textureWidth = 128;
        ModelRig rig = new ModelRig(model, ModelRig.Source.ICE_BALL);
        core = rig.bone("core");
        shell = rig.bone("body1");
        outer = rig.bone("body2");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        float turn = 0.4F * (entity.ticksExisted + partial);
        core.rotateAngleZ = turn;
        shell.rotateAngleZ = -turn;
        outer.rotateAngleX = 0.7854F;
        outer.rotateAngleY = outer.rotateAngleZ = 0.7854F + turn;
        bindEntityTexture(entity);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT);
        try {
            GL11.glTranslated(x, y - 0.5, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glColor4f(1, 1, 1, 1);
            core.render(0.0625F);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 0.65F);
            shell.render(0.0625F);
            outer.render(0.0625F);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
