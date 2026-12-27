package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "savanna", configSubDirectory = MobRewindMM.MODID)
public final class MMConfig {

    @Config.Comment("Disable legacy Barakoa hunters, elites, villagers and Barako, including eggs and summons. Saved mobs return when re-enabled. Leaves masks and modern mobs alone.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean disableBarakoa;

    @Config.DefaultBoolean(true)
    public static boolean groves = true;

    @Config.Comment("Extra biome names for groves in addition to SAVANNA. Does not change patrol spawn lists.")
    @Config.DefaultStringList({})
    public static String[] extraGroveBiomes = {};

    @Config.Comment("Modern patrols. AUTO avoids overlap with active legacy Barakoa. ON or OFF overrides this.")
    @Config.RequiresMcRestart
    @Config.DefaultString("AUTO")
    public static String patrols = "AUTO";

    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int patrolWeight = 5;
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 64)
    public static int goldBlocks = 7;
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 100)
    public static int followerLimit = 10;
    @Config.DefaultInt(60)
    @Config.RangeInt(min = 1, max = 1440)
    public static int blessingMinutes = 60;
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1440)
    public static int beamCost = 5;
    @Config.DefaultInt(60)
    @Config.RangeInt(min = 0, max = 1440)
    public static int novaCost = 60;

    @Config.Comment("Use 1 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(115)
    @Config.RequiresMcRestart
    public static int blessingPotionId = 115;
    @Config.Comment("Use 1 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(116)
    @Config.RequiresMcRestart
    public static int sunblockPotionId = 116;

    private MMConfig() {}
}
