package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "spawning", configSubDirectory = MobRewindMM.MODID)
public final class SpawningConfig {

    @Config.Ignore
    private static final String HELP = " One biome name per line. Keep @default to add to the normal biomes or remove it to replace them.";

    @Config.Comment("Biomes for Lanterns." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] lanternBiomes = { "@default" };

    @Config.Comment("Biomes for Grottols." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] grottolBiomes = { "@default" };

    @Config.Comment("Biomes for Nagas." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] nagaBiomes = { "@default" };

    @Config.Comment("Biomes for Elokosa Howlers." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] elokosaBiomes = { "@default" };

    @Config.Comment("Biomes for Umvuthana patrols." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] patrolBiomes = { "@default" };

    @Config.Comment("Biomes for Umvuthana groves in new chunks." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] groveBiomes = { "@default" };

    @Config.Comment("Biomes for Frostmaw sites in new chunks." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] frostmawBiomes = { "@default" };

    private SpawningConfig() {}
}
