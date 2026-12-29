package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "naga", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class NagaConfig {

    @Config.Comment("Spawn weight on rocky shores. Zero disables built-in Naga spawns.")
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int spawnWeight = 20;

    @Config.LangKey("mobrewindmm.config.naga.spawnFloors")
    @Config.Comment("Floors for natural Naga spawns. One modid:block, modid:block:meta, *:deepslate or ore:stone per line. Keep @default to include grass, stone and natural mod rocks.")
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] spawnFloors = { "@default" };

    @Config.Comment("Minimum drop to nearby ground or water before the five block lift. Zero allows flat shores.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0)
    public static int minimumDrop = 5;

    @Config.Comment("Poison Resistance ID when Mob Rewind does not supply the effect. Match on client and server. Use 1 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(28)
    @Config.RequiresMcRestart
    public static int poisonResistancePotionId = 28;

    @Config.LangKey("mobrewindmm.config.naga.needsDarkness")
    @Config.Comment("Require darkness for built-in Naga spawns. Disable to allow daylight and block light. Open sky is still required.")
    @Config.DefaultBoolean(true)
    public static boolean needsDarkness = true;

    private NagaConfig() {}
}
