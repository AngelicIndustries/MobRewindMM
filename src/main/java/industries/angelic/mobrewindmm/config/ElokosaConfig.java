package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "elokosa", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class ElokosaConfig {

    @Config.Comment("Daytime jungle pack spawn weight. Zero disables built-in packs.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int spawnWeight = 5;
    @Config.DefaultInt(600)
    @Config.RangeInt(min = 1)
    public static int effectDuration = 600;
    @Config.DefaultInt(1800)
    @Config.RangeInt(min = 0)
    public static int cooldown = 1800;
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 1, max = 32767)
    @Config.RequiresMcRestart
    public static int numberOfUses = 3;
    @Config.Comment("Use 1 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(113)
    @Config.RequiresMcRestart
    public static int fragilityPotionId = 113;
    @Config.Comment("Use 1 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(114)
    @Config.RequiresMcRestart
    public static int eclipsePotionId = 114;

    private ElokosaConfig() {}
}
