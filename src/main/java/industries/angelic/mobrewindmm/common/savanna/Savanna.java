package industries.angelic.mobrewindmm.common.savanna;

import java.util.function.Function;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewind.common.item.ItemMobSpawnEgg;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.config.MMConfig;

public final class Savanna {

    private Savanna() {}

    public static void register() {
        species("umvuthana", 10, Umvuthana.class, Umvuthana::new, 12214046, 3813167);
        species("umvuthana_raptor", 11, Umvuthana.Raptor.class, Umvuthana.Raptor::new, 12214046, 16184049);
        species("umvuthana_crane", 12, Umvuthana.Crane.class, Umvuthana.Crane::new, 12214046, 16637046);
        species("umvuthi", 13, Umvuthi.class, Umvuthi::new, 16184049, 12214046);
        species("umvuthana_follower_raptor", 14, Umvuthana.Hunter.class, null, 0, 0);
        species("umvuthana_follower_player", 15, Umvuthana.Companion.class, null, 0, 0);
        species("umvuthana_crane_player", 16, Umvuthana.Healer.class, null, 0, 0);
        EntityRegistry.registerModEntity(SolarEffect.class, "solar_effect", 17, MobRewindMM.instance, 128, 1, false);
        Masks.register();
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE
            .registerGuiHandler(MobRewindMM.instance, new GroveTrade.Handler());
        Blessing blessing = new Blessing();
        MinecraftForge.EVENT_BUS.register(blessing);
        FMLCommonHandler.instance()
            .bus()
            .register(blessing);
        GameRegistry.registerBlock(Grove.THATCH, "thatch_block");
        GameRegistry
            .addRecipe(new ItemStack(Grove.THATCH), "WWW", "WWW", "WWW", 'W', new ItemStack(Blocks.tallgrass, 1, 1));
        Grove grove = new Grove();
        GameRegistry.registerWorldGenerator(grove, 0);
        FMLCommonHandler.instance()
            .bus()
            .register(grove);
    }

    private static <T extends Umvuthana> void species(String name, int id, Class<T> type, Function<World, T> spawn,
        int shell, int spots) {
        EntityRegistry.registerModEntity(type, name, id, MobRewindMM.instance, 128, 1, true);
        Replacements.own("mobrewindmm." + name, type, GroveBrain.behavior());
        if (spawn == null) return;
        ItemMobSpawnEgg egg = new ItemMobSpawnEgg(
            MobRewindMM.MODID,
            name,
            shell,
            spots,
            spawn::apply,
            () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));
        egg.setUnlocalizedName("mobrewindmm.spawn_egg_" + name);
        GameRegistry.registerItem(egg, "spawn_egg_" + name);
        egg.registerDispenserBehavior();
    }

    static boolean patrols() {
        return MMConfig.patrolWeight > 0
            && ("ON".equalsIgnoreCase(MMConfig.patrols) || !"OFF".equalsIgnoreCase(MMConfig.patrols)
                && (MMConfig.disableBarakoa || !Loader.isModLoaded("mowziesmobs")));
    }

    static boolean savanna(BiomeGenBase biome) {
        return biome != null && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SAVANNA);
    }

    public static void postInit() {
        Masks.legacy();
        if (patrols()) for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) if (savanna(b))
            EntityRegistry.addSpawn(Umvuthana.Raptor.class, MMConfig.patrolWeight, 1, 1, EnumCreatureType.monster, b);
    }
}
