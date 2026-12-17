package industries.angelic.mobrewindmm;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.LanternFlight;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.compat.LegacyBarakoa;
import industries.angelic.mobrewindmm.config.LanternConfig;
import industries.angelic.mobrewindmm.config.MMConfig;

public class CommonProxy {

    public void preInit() {
        try {
            ConfigurationManager.registerConfig(MMConfig.class);
            ConfigurationManager.registerConfig(LanternConfig.class);
        } catch (ConfigException e) {
            throw new IllegalStateException("Cannot load Mob Rewind: MM configuration", e);
        }
        EntityRegistry.registerModEntity(EntityLantern.class, "lantern", 0, MobRewindMM.instance, 128, 1, true);
        Replacements.own(MobRewindMM.MODID + ".lantern", EntityLantern.class, LanternFlight.BEHAVIOR);
        MMItems.register();
    }

    public void postInit() {
        if (MMConfig.disableBarakoa && Loader.isModLoaded("mowziesmobs")) LegacyBarakoa.install();
        if (LanternConfig.spawnWeight > 0) {
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (EntityLantern.habitat(biome)) EntityRegistry
                    .addSpawn(EntityLantern.class, LanternConfig.spawnWeight, 2, 4, EnumCreatureType.ambient, biome);
            }
        }
    }
}
