package industries.angelic.mobrewindmm.client;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import industries.angelic.mobrewindmm.MobRewindMM;

public final class RenderFrostmaw extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/entity/frostmaw.png");

    public RenderFrostmaw() {
        super(new FrostmawModel(), 3.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase mob) {
        return 0;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase mob, float partial) {
        super.renderEquippedItems(mob, partial);
        ((FrostmawModel) mainModel).crystals();
    }
}
