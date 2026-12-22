package industries.angelic.mobrewindmm;

import java.util.Collections;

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
        // Forge compares snapshot hashes lexically. Test for the shared API instead.
        if (MobRewindMM.class.getResource("/industries/angelic/behavioral/entity/PotionSlots.class") == null) {
            LOG.error("Mob Rewind: MM needs Behavioral 2ea3377-snapshot or a compatible newer build.");
            throw new MissingModsException(
                Collections.singleton(VersionParser.parseVersionReference("behavioral@[2ea3377-snapshot]")));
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
