package industries.angelic.mobrewindmm.client;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;

public final class RenderGrottol extends RenderLiving {

    private static final ResourceLocation[] SKINS = { skin(""), skin("_deepslate"), skin("_blackpink"),
        skin("_deepslate_blackpink") };

    private static ResourceLocation skin(String suffix) {
        return new ResourceLocation(MobRewindMM.MODID, "textures/entity/grottol" + suffix + ".png");
    }

    public RenderGrottol() {
        super(new GrottolModel(), 0.6F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SKINS[((EntityGrottol) entity).skin()];
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase mob) {
        return 0;
    }
}
