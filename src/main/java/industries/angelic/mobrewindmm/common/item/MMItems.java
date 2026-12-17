package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewind.common.item.ItemMobSpawnEgg;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;

public final class MMItems {

    public static final ItemFood LUMINOUS_JELLY = new ItemFood(1, 0.1F, false) {

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
            lines.add(StatCollector.translateToLocal("item.mobrewindmm.glowing_jelly.tip"));
        }
    }.setPotionEffect(Potion.nightVision.id, 60, 0, 1.0F);
    public static final ItemMobSpawnEgg LANTERN_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "lantern",
        0x6DEA00,
        0x235A10,
        EntityLantern::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));

    private MMItems() {}

    public static void register() {
        LUMINOUS_JELLY.setTextureName(MobRewindMM.MODID + ":glowing_jelly");
        LUMINOUS_JELLY.setUnlocalizedName(MobRewindMM.MODID + ".glowing_jelly");
        LANTERN_EGG.setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_lantern");
        GameRegistry.registerItem(LUMINOUS_JELLY, "glowing_jelly");
        GameRegistry.registerItem(LANTERN_EGG, "spawn_egg_lantern");
        LANTERN_EGG.registerDispenserBehavior();
    }
}
