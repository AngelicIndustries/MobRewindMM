package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "lantern", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class LanternConfig {

    @Config.Comment("Natural Lantern spawn weight in dark forests. Set to 0 to disable natural spawning.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int spawnWeight = 5;

    @Config.Comment("Minimum height for natural Lantern spawns.")
    @Config.DefaultInt(60)
    @Config.RangeInt(min = 0, max = 255)
    public static int minimumY = 60;

    private LanternConfig() {}
}
