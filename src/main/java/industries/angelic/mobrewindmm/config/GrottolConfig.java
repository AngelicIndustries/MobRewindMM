package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "grottol", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class GrottolConfig {

    @Config.Comment("Natural Grottol spawn weight in caves. Set to 0 to disable built-in spawning.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int spawnWeight = 2;

    @Config.LangKey("mobrewindmm.config.grottol.spawnFloors")
    @Config.Comment("Floors for natural Grottol spawns. One modid:block, modid:block:meta, *:deepslate or ore:stone per line. Keep @default to include stone, deepslate and natural mod rocks.")
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] spawnFloors = { "@default" };

    @Config.Comment("Minimum depth below the column surface for natural Grottol spawns.")
    @Config.DefaultInt(48)
    @Config.RangeInt(min = 0, max = 4096)
    public static int minimumDepth = 48;

    private GrottolConfig() {}
}
