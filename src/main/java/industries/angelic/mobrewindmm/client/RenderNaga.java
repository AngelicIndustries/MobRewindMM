package industries.angelic.mobrewindmm.client;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import industries.angelic.mobrewindmm.MobRewindMM;

public final class RenderNaga extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(MobRewindMM.MODID, "textures/entity/naga.png");

    public RenderNaga() {
        super(new NagaModel(), 0);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase mob) {
        return 0;
    }
}
