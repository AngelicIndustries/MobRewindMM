package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewind.common.item.ItemMobSpawnEgg;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityElokosaHowler;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;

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

    public static final ItemMobSpawnEgg GROTTOL_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "grottol",
        0x777777,
        0xBCE0FF,
        EntityGrottol::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));
    public static final ItemCapturedGrottol CAPTURED_GROTTOL = new ItemCapturedGrottol();

    public static final NagaFang NAGA_FANG = new NagaFang();
    public static final NagaDagger NAGA_DAGGER = new NagaDagger();
    public static final ItemMobSpawnEgg NAGA_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "naga",
        0x415643,
        0xCCB86A,
        EntityNaga::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));

    public static final ItemMobSpawnEgg ELOKOSA_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "elokosa",
        1315350,
        12666664,
        EntityElokosa::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));
    public static final ItemMobSpawnEgg HOWLER_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "elokosa_howler",
        1315350,
        6051049,
        EntityElokosaHowler::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));
    public static final ItemMobSpawnEgg FROSTMAW_EGG = new ItemMobSpawnEgg(
        MobRewindMM.MODID,
        "frostmaw",
        0xf7faff,
        0xafcdff,
        EntityFrostmaw::new,
        () -> DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182"));
    public static final IceCrystal ICE_CRYSTAL = new IceCrystal();
    public static final Item PETIOLE = new ItemRecord("mobrewindmm:petiole") {

        @Override
        public ResourceLocation getRecordResource(String name) {
            return new ResourceLocation(MobRewindMM.MODID, "records.petiole");
        }
    }.setUnlocalizedName("mobrewindmm.music_disc_petiole")
        .setTextureName("mobrewindmm:music_disc_petiole");

    public static void recipes() {
        GameRegistry.addRecipe(
            new ItemStack(NAGA_DAGGER),
            "F",
            "I",
            "S",
            'F',
            NAGA_FANG,
            'I',
            Items.iron_ingot,
            'S',
            Items.stick);
        Item dart = GameRegistry.findItem("mowziesmobs", "dart");
        if (dart != null && GameRegistry.findItem("mowziesmobs", "blowgun") != null) GameRegistry
            .addRecipe(new ItemStack(dart, 8), "F", "S", "E", 'F', NAGA_FANG, 'S', Items.stick, 'E', Items.feather);
    }

    private MMItems() {}

    public static void register() {
        ELOKOSA_EGG.setUnlocalizedName("mobrewindmm.spawn_egg_elokosa");
        HOWLER_EGG.setUnlocalizedName("mobrewindmm.spawn_egg_elokosa_howler");
        GameRegistry.registerItem(ELOKOSA_EGG, "spawn_egg_elokosa");
        GameRegistry.registerItem(HOWLER_EGG, "spawn_egg_elokosa_howler");
        ELOKOSA_EGG.registerDispenserBehavior();
        HOWLER_EGG.registerDispenserBehavior();
        FROSTMAW_EGG.setUnlocalizedName("mobrewindmm.spawn_egg_frostmaw");
        GameRegistry.registerItem(FROSTMAW_EGG, "spawn_egg_frostmaw");
        FROSTMAW_EGG.registerDispenserBehavior();
        GameRegistry.registerItem(ICE_CRYSTAL, "ice_crystal");
        GameRegistry.registerItem(PETIOLE, "music_disc_petiole");
        NAGA_EGG.setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_naga");
        GameRegistry.registerItem(NAGA_EGG, "spawn_egg_naga");
        NAGA_EGG.registerDispenserBehavior();
        GameRegistry.registerItem(NAGA_FANG, "naga_fang");
        GameRegistry.registerItem(NAGA_DAGGER, "naga_fang_dagger");
        MinecraftForge.EVENT_BUS.register(NAGA_DAGGER);
        MinecraftForge.EVENT_BUS.register(NAGA_FANG);
        LUMINOUS_JELLY.setTextureName(MobRewindMM.MODID + ":glowing_jelly");
        LUMINOUS_JELLY.setUnlocalizedName(MobRewindMM.MODID + ".glowing_jelly");
        LANTERN_EGG.setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_lantern");
        GameRegistry.registerItem(LUMINOUS_JELLY, "glowing_jelly");
        GameRegistry.registerItem(LANTERN_EGG, "spawn_egg_lantern");
        LANTERN_EGG.registerDispenserBehavior();
        GROTTOL_EGG.setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_grottol");
        GameRegistry.registerItem(GROTTOL_EGG, "spawn_egg_grottol");
        GROTTOL_EGG.registerDispenserBehavior();
        GameRegistry.registerItem(CAPTURED_GROTTOL, "captured_grottol");
        GameRegistry.addSmelting(CAPTURED_GROTTOL, new ItemStack(Items.diamond), 1F);
    }
}
