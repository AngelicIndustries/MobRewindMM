package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "wroughtnaut", configSubDirectory = MobRewindMM.MODID)
public final class WroughtConfig {

    @Config.Comment("Show the health bar for the nearest visible active Wroughtnaut.")
    @Config.DefaultBoolean(true)
    public static boolean bossBar = true;
    @Config.Comment("Play the Wroughtnaut theme during the encounter.")
    @Config.DefaultBoolean(true)
    public static boolean music = true;
    @Config.Comment("Recover 0.3 health per tick while inactive.")
    @Config.DefaultBoolean(true)
    public static boolean healsOutOfBattle = true;
    @Config.Comment("Restore health when a player respawns within 40 blocks.")
    @Config.DefaultBoolean(true)
    public static boolean resetHealthWhenRespawn = true;
    @Config.Comment("Consume two durability on an axe hit or special attack.")
    @Config.DefaultBoolean(false)
    public static boolean breakableAxe;
    @Config.Comment("Use iron helmet durability for the Wrought Helm.")
    @Config.DefaultBoolean(false)
    public static boolean breakableHelm;
}
