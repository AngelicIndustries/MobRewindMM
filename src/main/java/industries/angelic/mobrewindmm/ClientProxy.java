package industries.angelic.mobrewindmm;

import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewindmm.client.FrostEffects;
import industries.angelic.mobrewindmm.client.FrostParticle;
import industries.angelic.mobrewindmm.client.GrottolSparkle;
import industries.angelic.mobrewindmm.client.MoonParticle;
import industries.angelic.mobrewindmm.client.NagaEffects;
import industries.angelic.mobrewindmm.client.RenderElokosa;
import industries.angelic.mobrewindmm.client.RenderFrostmaw;
import industries.angelic.mobrewindmm.client.RenderGrottol;
import industries.angelic.mobrewindmm.client.RenderGrove;
import industries.angelic.mobrewindmm.client.RenderIceBall;
import industries.angelic.mobrewindmm.client.RenderLantern;
import industries.angelic.mobrewindmm.client.RenderNaga;
import industries.angelic.mobrewindmm.client.RenderPoisonBall;
import industries.angelic.mobrewindmm.client.WroughtClient;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityElokosaHowler;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.EntityFrozen;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityIceBall;
import industries.angelic.mobrewindmm.common.entity.EntityIceBreath;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.entity.EntityPoisonBall;
import industries.angelic.mobrewindmm.compat.AnExtraTouchShakes;
import industries.angelic.mobrewindmm.compat.ScorchedTracks;

public final class ClientProxy extends CommonProxy {

    @Override
    public void paw(int caster, int phase) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld != null
                && mc.theWorld.getEntityByID(caster) instanceof net.minecraft.entity.player.EntityPlayer p)
                MoonParticle.cast(p, phase);
        });
    }

    @Override
    public void preInit() {
        super.preInit();
        RenderGrove.register();
        if (Loader.isModLoaded("pastfootsteps")) ScorchedTracks.register();
        if (Loader.isModLoaded("anextratouch")) registerCamera();
        RenderElokosa pack = new RenderElokosa();
        RenderingRegistry.registerEntityRenderingHandler(EntityElokosa.class, pack);
        RenderingRegistry.registerEntityRenderingHandler(EntityElokosaHowler.class, pack);
        FrostEffects effects = new FrostEffects();
        MinecraftForge.EVENT_BUS.register(effects);
        FMLCommonHandler.instance()
            .bus()
            .register(effects);
        RenderingRegistry.registerEntityRenderingHandler(EntityFrostmaw.class, new RenderFrostmaw());
        RenderingRegistry.registerEntityRenderingHandler(EntityIceBall.class, new RenderIceBall());
        RenderingRegistry.registerEntityRenderingHandler(EntityIceBreath.class, effects);
        RenderingRegistry.registerEntityRenderingHandler(EntityFrozen.class, effects);
        RenderingRegistry.registerEntityRenderingHandler(EntityLantern.class, new RenderLantern());
        RenderingRegistry.registerEntityRenderingHandler(EntityGrottol.class, new RenderGrottol());
        RenderingRegistry.registerEntityRenderingHandler(EntityNaga.class, new RenderNaga());
        RenderingRegistry.registerEntityRenderingHandler(EntityPoisonBall.class, new RenderPoisonBall());
    }

    @Override
    public void postInit() {
        super.postInit();
        if (Loader.isModLoaded("mowziesmobs")) WroughtClient.register();
    }

    @Optional.Method(modid = "anextratouch")
    private static void registerCamera() {
        MinecraftForge.EVENT_BUS.register(new AnExtraTouchShakes());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 1) {
            GrottolSparkle.register(event.map);
            NagaEffects.register(event.map);
            FrostParticle.register(event.map);
            MoonParticle.register(event.map);
        }
    }
}
