package industries.angelic.mobrewindmm;

import cpw.mods.fml.client.registry.RenderingRegistry;
import industries.angelic.mobrewindmm.client.RenderLantern;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;

public final class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        super.preInit();
        RenderingRegistry.registerEntityRenderingHandler(EntityLantern.class, new RenderLantern());
    }
}
