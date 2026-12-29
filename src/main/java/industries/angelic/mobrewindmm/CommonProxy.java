package industries.angelic.mobrewindmm;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.behavioral.entity.MobLocomotion;
import industries.angelic.behavioral.entity.PotionSlots;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.mobrewindmm.common.ClawedLog;
import industries.angelic.mobrewindmm.common.DisabledMobs;
import industries.angelic.mobrewindmm.common.FrostmawSites;
import industries.angelic.mobrewindmm.common.Habitats;
import industries.angelic.mobrewindmm.common.MMAchievements;
import industries.angelic.mobrewindmm.common.PawUse;
import industries.angelic.mobrewindmm.common.entity.ElokosaBrain;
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
import industries.angelic.mobrewindmm.common.entity.FrostEvents;
import industries.angelic.mobrewindmm.common.entity.FrostmawBrain;
import industries.angelic.mobrewindmm.common.entity.GrottolBrain;
import industries.angelic.mobrewindmm.common.entity.LanternFlight;
import industries.angelic.mobrewindmm.common.entity.NagaFlight;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.common.item.MoonPaw;
import industries.angelic.mobrewindmm.common.item.PoisonResistance;
import industries.angelic.mobrewindmm.common.savanna.Savanna;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.common.wrought.Wrought;
import industries.angelic.mobrewindmm.config.CompatibilityConfig;
import industries.angelic.mobrewindmm.config.ElokosaConfig;
import industries.angelic.mobrewindmm.config.FrostmawConfig;
import industries.angelic.mobrewindmm.config.GrottolConfig;
import industries.angelic.mobrewindmm.config.LanternConfig;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.mobrewindmm.config.MobConfig;
import industries.angelic.mobrewindmm.config.NagaConfig;
import industries.angelic.mobrewindmm.config.SpawningConfig;
import industries.angelic.mobrewindmm.config.WroughtConfig;

public class CommonProxy {

    public void preInit() {
        try {
            ConfigurationManager.registerConfig(MobConfig.class);
            SpawningConfig.migrateGroveBiomes(ConfigurationManager.getConfig(MobConfig.class));
            ConfigurationManager.registerConfig(MMConfig.class);
            ConfigurationManager.registerConfig(WroughtConfig.class);
            ConfigurationManager.registerConfig(LanternConfig.class);
            ConfigurationManager.registerConfig(GrottolConfig.class);
            ConfigurationManager.registerConfig(NagaConfig.class);
            ConfigurationManager.registerConfig(FrostmawConfig.class);
            ConfigurationManager.registerConfig(ElokosaConfig.class);
            ConfigurationManager.registerConfig(CompatibilityConfig.class);
            ConfigurationManager.registerConfig(SpawningConfig.class);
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
        EntityRegistry.registerModEntity(EntityFrostmaw.class, "frostmaw", 4, MobRewindMM.instance, 160, 1, true);
        EntityRegistry.registerModEntity(EntityIceBall.class, "ice_ball", 5, MobRewindMM.instance, 128, 1, true);
        EntityRegistry.registerModEntity(EntityIceBreath.class, "ice_breath", 6, MobRewindMM.instance, 96, 1, false);
        EntityRegistry.registerModEntity(EntityFrozen.class, "frozen", 7, MobRewindMM.instance, 96, 1, false);
        Replacements.own(MobRewindMM.MODID + ".frostmaw", EntityFrostmaw.class, FrostmawBrain.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityElokosa.class, "elokosa", 8, MobRewindMM.instance, 128, 1, true);
        EntityRegistry
            .registerModEntity(EntityElokosaHowler.class, "elokosa_howler", 9, MobRewindMM.instance, 128, 1, true);
        Replacements.own(MobRewindMM.MODID + ".elokosa", EntityElokosa.class, ElokosaBrain.BEHAVIOR);
        Replacements.own(MobRewindMM.MODID + ".elokosa_howler", EntityElokosaHowler.class, ElokosaBrain.BEHAVIOR);
        MobLocomotion.protectPackage("industries.angelic.mobrewindmm.common");
        PotionSlots slots = PotionSlots.forRegistry("config/mobrewindmm/mobrewindmm.cfg", 128);
        if (!PoisonResistance.useSharedEffect())
            slots.add("naga.poisonResistancePotionId", NagaConfig.poisonResistancePotionId, 1, 127);
        slots.add("elokosa.fragilityPotionId", ElokosaConfig.fragilityPotionId, 1, 127)
            .add("elokosa.eclipsePotionId", ElokosaConfig.eclipsePotionId, 1, 127)
            .add("savanna.blessingPotionId", MMConfig.blessingPotionId, 1, 127)
            .add("savanna.sunblockPotionId", MMConfig.sunblockPotionId, 1, 127)
            .check();
        PoisonResistance.register();
        MoonPaw.register();
        PawUse.register();
        ClawedLog.register();
        FrostEvents frost = new FrostEvents();
        MinecraftForge.EVENT_BUS.register(frost);
        FMLCommonHandler.instance()
            .bus()
            .register(frost);
        if (MobConfig.frostmaw) GameRegistry.registerWorldGenerator(new FrostmawSites(), 0);
        MMItems.register();
        Savanna.register();
        if (Loader.isModLoaded("mowziesmobs")) Wrought.register();
        MMAchievements.register();
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void paw(int caster, int phase) {}

    public void postInit() {
        SpawnRules.load();
        MMItems.recipes();
        Savanna.postInit();
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (ElokosaConfig.spawnWeight > 0 && Habitats.ELOKOSA.test(biome)) SpawnRules
                .addSpawn(EntityElokosaHowler.class, ElokosaConfig.spawnWeight, 1, 1, EnumCreatureType.monster, biome);
            if (NagaConfig.spawnWeight > 0 && Habitats.NAGA.test(biome))
                SpawnRules.addSpawn(EntityNaga.class, NagaConfig.spawnWeight, 1, 2, EnumCreatureType.monster, biome);
            if (LanternConfig.spawnWeight > 0 && Habitats.LANTERN.test(biome)) SpawnRules
                .addSpawn(EntityLantern.class, LanternConfig.spawnWeight, 2, 4, EnumCreatureType.ambient, biome);
            if (GrottolConfig.spawnWeight > 0 && Habitats.GROTTOL.test(biome)) SpawnRules
                .addSpawn(EntityGrottol.class, GrottolConfig.spawnWeight, 1, 1, EnumCreatureType.monster, biome);
        }
        DisabledMobs.install();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDrops(LivingDropsEvent event) {
        if (event.entityLiving instanceof EntityGrottol grottol) grottol.mined.defer(event);
        if (event.entityLiving instanceof Umvuthana bird) bird.maskDrop.defer(event);
        if (event.entityLiving instanceof EntityFrostmaw) ((EntityFrostmaw) event.entityLiving).deferReward(event);
    }
}
