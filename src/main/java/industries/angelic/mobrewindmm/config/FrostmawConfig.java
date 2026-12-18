package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "frostmaw", configSubDirectory = MobRewindMM.MODID)
@Config.Sync
public final class FrostmawConfig {

    @Config.Comment("Generate sleeping Frostmaws in new snowy overworld chunks.")
    @Config.DefaultBoolean(true)
    public static boolean generate = true;

    @Config.Comment("Spacing of potential sites in chunks. Separation is eight chunks.")
    @Config.DefaultInt(25)
    @Config.RangeInt(min = 9, max = 4096)
    public static int spacing = 25;

    @Config.DefaultBoolean(true)
    public static boolean hasBossBar = true;
    @Config.DefaultBoolean(true)
    public static boolean healsOutOfBattle = true;
    @Config.DefaultBoolean(true)
    public static boolean stealableIceCrystal = true;
    @Config.Comment("Fully heal Frostmaws within 40 blocks of a respawning player.")
    @Config.DefaultBoolean(true)
    public static boolean resetHealthWhenRespawn = true;

    @Config.Comment("Break the crystal when exhausted and disable automatic charging.")
    @Config.DefaultBoolean(false)
    public static boolean breakable = false;
    @Config.DefaultInt(600)
    @Config.RangeInt(min = 6, max = 32767)
    public static int durability = 600;
    @Config.Comment("Duration of a full freeze in ticks.")
    @Config.DefaultInt(50)
    @Config.RangeInt(min = 1, max = 72000)
    public static int freezeDuration = 50;

    private FrostmawConfig() {}
}
