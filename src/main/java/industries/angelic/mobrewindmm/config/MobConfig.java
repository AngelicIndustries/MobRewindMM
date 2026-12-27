package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "mobs", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class MobConfig {

    @Config.Comment("Check the biome again at spawn time. Disable when a spawner such as JAS selects biomes. Does not change spawn lists or structures.")
    @Config.DefaultBoolean(true)
    public static boolean recheckSpawnBiomes = true;

    @Config.Comment("Enable Lanterns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean lantern = true;

    @Config.Comment("Enable Grottols, including releases from captured Grottol items.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean grottol = true;

    @Config.Comment("Enable Nagas.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean naga = true;

    @Config.Comment("Enable Frostmaws and their snowy sites.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean frostmaw = true;

    @Config.Comment("Enable Elokosas and Howlers together.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean elokosa = true;

    @Config.Comment("Enable Umvuthi and all Umvuthana, including groves, patrols and mask followers. Legacy Barakoa use savanna.disableBarakoa.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean umvuthana = true;

    @Config.Comment("Enable the legacy Ferrous Wroughtnaut and its chamber.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean wroughtnaut = true;

    @Config.Comment("Enable legacy Foliaaths, including babies grown from seeds.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean foliaath = true;

    private MobConfig() {}
}
