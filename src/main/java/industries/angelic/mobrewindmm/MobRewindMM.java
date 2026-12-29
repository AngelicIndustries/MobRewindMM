package industries.angelic.mobrewindmm;

import java.util.Collections;
import java.util.function.Predicate;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.MissingModsException;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.versioning.VersionParser;

@Mod(
    modid = MobRewindMM.MODID,
    name = "Mob Rewind: MM",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "after:mobrewind;required-after:angellib@[1.0.4,);required-after:behavioral;required-after:salamander;"
        + "required-after:depensurer@[0.0.1,);required-after:gtnhlib;after:mowziesmobs;after:anextratouch;after:uraltezauber;after:pastfootsteps",
    customProperties = { @Mod.CustomProperty(k = "license", v = "LGPL-3.0-only"),
        @Mod.CustomProperty(k = "issueTrackerUrl", v = "https://github.com/AngelicIndustries/MobRewindMM/issues"),
        @Mod.CustomProperty(k = "iconFile", v = "assets/mobrewindmm/logo.png"),
        @Mod.CustomProperty(k = "backgroundFile", v = "assets/mobrewindmm/background.png") })
public final class MobRewindMM {

    public static final String MODID = "mobrewindmm";
    public static final String MODGROUP = "industries.angelic";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static MobRewindMM instance;

    @SidedProxy(
        clientSide = MODGROUP + "." + MODID + ".ClientProxy",
        serverSide = MODGROUP + "." + MODID + ".CommonProxy")
    public static CommonProxy proxy;

    public MobRewindMM() {
        // Forge compares snapshot hashes lexically. Test for the shared API instead.
        try {
            ClassLoader loader = MobRewindMM.class.getClassLoader();
            Class.forName("industries.angelic.behavioral.client.AnimationClock", false, loader);
            Class.forName("industries.angelic.behavioral.entity.SpawnBiomes", false, loader)
                .getConstructor(Predicate.class, String[].class);
            Class.forName("industries.angelic.behavioral.entity.PotionSlots", false, loader)
                .getMethod("forRegistry", String.class, int.class);
        } catch (ReflectiveOperationException e) {
            LOG.error("Mob Rewind: MM needs Behavioral 99a6d1b-snapshot or a compatible newer build.");
            throw new MissingModsException(
                Collections.singleton(VersionParser.parseVersionReference("behavioral@[99a6d1b-snapshot]")));
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit();
    }
}
