package industries.angelic.mobrewindmm;

import java.util.Collections;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.MissingModsException;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.versioning.ArtifactVersion;
import cpw.mods.fml.common.versioning.VersionParser;

@Mod(
    modid = MobRewindMM.MODID,
    name = "Mob Rewind: MM",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "after:mobrewind;required-after:angellib@[1.0.4,);required-after:behavioral;required-after:salamander;"
        + "required-after:depensurer@[0.0.1,);required-after:gtnhlib;after:mowziesmobs;after:anextratouch;after:uraltezauber;after:pastfootsteps")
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
        ModContainer behavioral = Loader.instance()
            .getIndexedModList()
            .get("behavioral");
        ArtifactVersion minimum = VersionParser.parseVersionReference("behavioral@[0.3.2,)");
        // FML orders hash snapshots by their hash. Tail first shipped in 0.3.2.
        String version = behavioral.getVersion();
        boolean compatible = version.matches("[0-9a-f]{7}-snapshot(?:[-+].*)?")
            ? MobRewindMM.class.getResource("/industries/angelic/behavioral/entity/body/Tail.class") != null
            : minimum.containsVersion(behavioral.getProcessedVersion());
        if (!compatible) {
            LOG.error("Mob Rewind: MM requires Behavioral 0.3.2 or a compatible later build. Found {}.", version);
            throw new MissingModsException(Collections.singleton(minimum));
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
