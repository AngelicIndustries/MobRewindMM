package industries.angelic.mobrewindmm;

import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewindmm.client.GrottolSparkle;
import industries.angelic.mobrewindmm.client.NagaEffects;
import industries.angelic.mobrewindmm.client.RenderGrottol;
import industries.angelic.mobrewindmm.client.RenderLantern;
import industries.angelic.mobrewindmm.client.RenderNaga;
import industries.angelic.mobrewindmm.client.RenderPoisonBall;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.entity.EntityPoisonBall;

public final class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        super.preInit();
        RenderingRegistry.registerEntityRenderingHandler(EntityLantern.class, new RenderLantern());
        RenderingRegistry.registerEntityRenderingHandler(EntityGrottol.class, new RenderGrottol());
        RenderingRegistry.registerEntityRenderingHandler(EntityNaga.class, new RenderNaga());
        RenderingRegistry.registerEntityRenderingHandler(EntityPoisonBall.class, new RenderPoisonBall());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 1) {
            GrottolSparkle.register(event.map);
            NagaEffects.register(event.map);
        }
    }
}
