package industries.angelic.mobrewindmm;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.entity.EntityPoisonBall;
import industries.angelic.mobrewindmm.common.entity.GrottolBrain;
import industries.angelic.mobrewindmm.common.entity.LanternFlight;
import industries.angelic.mobrewindmm.common.entity.NagaFlight;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.compat.LegacyBarakoa;
import industries.angelic.mobrewindmm.config.GrottolConfig;
import industries.angelic.mobrewindmm.config.LanternConfig;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.mobrewindmm.config.NagaConfig;

public class CommonProxy {

    public void preInit() {
        try {
            ConfigurationManager.registerConfig(MMConfig.class);
            ConfigurationManager.registerConfig(LanternConfig.class);
            ConfigurationManager.registerConfig(GrottolConfig.class);
            ConfigurationManager.registerConfig(NagaConfig.class);
        } catch (ConfigException e) {
            throw new IllegalStateException("Cannot load Mob Rewind: MM configuration", e);
        }
        EntityRegistry.registerModEntity(EntityLantern.class, "lantern", 0, MobRewindMM.instance, 128, 1, true);
        Replacements.own(MobRewindMM.MODID + ".lantern", EntityLantern.class, LanternFlight.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityGrottol.class, "grottol", 1, MobRewindMM.instance, 128, 1, true);
        Replacements.own(MobRewindMM.MODID + ".grottol", EntityGrottol.class, GrottolBrain.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityNaga.class, "naga", 2, MobRewindMM.instance, 208, 1, true);
        EntityRegistry.registerModEntity(EntityPoisonBall.class, "poison_ball", 3, MobRewindMM.instance, 128, 1, true);
        Replacements.own(MobRewindMM.MODID + ".naga", EntityNaga.class, NagaFlight.BEHAVIOR);
        MMItems.register();
        MMAchievements.register();
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void postInit() {
        MMItems.recipes();
        if (MMConfig.disableBarakoa && Loader.isModLoaded("mowziesmobs")) LegacyBarakoa.install();
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (NagaConfig.spawnWeight > 0 && EntityNaga.habitat(biome)) EntityRegistry
                .addSpawn(EntityNaga.class, NagaConfig.spawnWeight, 1, 2, EnumCreatureType.monster, biome);
            if (LanternConfig.spawnWeight > 0 && EntityLantern.habitat(biome)) EntityRegistry
                .addSpawn(EntityLantern.class, LanternConfig.spawnWeight, 2, 4, EnumCreatureType.ambient, biome);
            if (GrottolConfig.spawnWeight > 0 && EntityGrottol.habitat(biome)) EntityRegistry
                .addSpawn(EntityGrottol.class, GrottolConfig.spawnWeight, 1, 1, EnumCreatureType.monster, biome);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDrops(LivingDropsEvent event) {
        if (event.entityLiving instanceof EntityGrottol) ((EntityGrottol) event.entityLiving).deferDiamonds(event);
    }
}
