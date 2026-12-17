package industries.angelic.mobrewindmm.common;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.stats.Achievement;
import net.minecraftforge.common.AchievementPage;

import industries.angelic.mobrewindmm.common.item.MMItems;

public final class MMAchievements {

    private static final Achievement GROTTOL = new Achievement(
        "achievement.mobrewindmm.grottol",
        "mobrewindmm.grottol",
        0,
        0,
        Items.iron_pickaxe,
        null);
    private static final Achievement FORTUNE = new Achievement(
        "achievement.mobrewindmm.fortune",
        "mobrewindmm.fortune",
        2,
        -1,
        Items.diamond,
        GROTTOL);
    private static final Achievement SILK = new Achievement(
        "achievement.mobrewindmm.silk",
        "mobrewindmm.silk",
        2,
        1,
        MMItems.CAPTURED_GROTTOL,
        GROTTOL);

    public static final Achievement NAGA = new Achievement(
        "achievement.mobrewindmm.naga",
        "mobrewindmm.naga",
        0,
        3,
        MMItems.NAGA_FANG,
        null);

    private MMAchievements() {}

    public static void register() {
        GROTTOL.registerStat();
        NAGA.registerStat();
        FORTUNE.registerStat();
        SILK.registerStat();
        AchievementPage.registerAchievementPage(new AchievementPage("Mob Rewind: MM", GROTTOL, FORTUNE, SILK, NAGA));
    }

    public static void mine(EntityPlayer player, boolean fortune) {
        player.triggerAchievement(GROTTOL);
        if (fortune) player.triggerAchievement(FORTUNE);
    }

    public static void capture(EntityPlayer player) {
        player.triggerAchievement(GROTTOL);
        player.triggerAchievement(SILK);
    }
}
