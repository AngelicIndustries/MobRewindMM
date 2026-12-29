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

    @Config.LangKey("mobrewindmm.config.savanna.groveSpacing")
    @Config.Comment("Spacing in chunks between potential grove sites in new terrain.")
    @Config.DefaultInt(25)
    @Config.RangeInt(min = 5, max = 4096)
    public static int groveSpacing = 25;

    @Config.LangKey("mobrewindmm.config.savanna.groveSeparation")
    @Config.Comment("Chunks left between grove candidates. Capped at groveSpacing minus one to keep one candidate per region.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 4, max = 4095)
    public static int groveSeparation = 8;

    @Config.LangKey("mobrewindmm.config.savanna.groveTryAllRotations")
    @Config.Comment("Try all four throne directions before rejecting a grove. The seeded direction wins ties.")
    @Config.DefaultBoolean(true)
    public static boolean groveTryAllRotations = true;

    @Config.LangKey("mobrewindmm.config.savanna.groveTerrainAdaptation")
    @Config.Comment("Allow small changes to the firepit and throne elevation and surrounding natural ground.")
    @Config.DefaultBoolean(true)
    public static boolean groveTerrainAdaptation = true;

    @Config.LangKey("mobrewindmm.config.savanna.groveMaxCut")
    @Config.Comment("Maximum number of surface blocks to remove per column. Zero disables cutting.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 4)
    public static int groveMaxCut = 2;

    @Config.LangKey("mobrewindmm.config.savanna.groveMaxFill")
    @Config.Comment("Maximum number of blocks to add per column. Zero disables filling.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 4)
    public static int groveMaxFill = 2;

    @Config.LangKey("mobrewindmm.config.savanna.groveMaxVerticalAdjustment")
    @Config.Comment("Maximum distance in blocks to raise or lower the firepit and throne from their original heights.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 4)
    public static int groveMaxVerticalAdjustment = 2;

    @Config.LangKey("mobrewindmm.config.savanna.groveTerrainBlendRadius")
    @Config.Comment("Distance in blocks to taper changes into nearby terrain. Zero disables blending.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 6)
    public static int groveTerrainBlendRadius = 3;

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
