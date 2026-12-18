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
    public static final MMSpawnEgg LANTERN_EGG = new MMSpawnEgg("lantern", 0x6DEA00, 0x235A10, EntityLantern::new);

    public static final MMSpawnEgg GROTTOL_EGG = new MMSpawnEgg("grottol", 0x777777, 0xBCE0FF, EntityGrottol::new);
    public static final ItemCapturedGrottol CAPTURED_GROTTOL = new ItemCapturedGrottol();

    public static final NagaFang NAGA_FANG = new NagaFang();
    public static final NagaDagger NAGA_DAGGER = new NagaDagger();
    public static final MMSpawnEgg NAGA_EGG = new MMSpawnEgg("naga", 0x415643, 0xCCB86A, EntityNaga::new);

    public static final MMSpawnEgg ELOKOSA_EGG = new MMSpawnEgg("elokosa", 1315350, 12666664, EntityElokosa::new);
    public static final MMSpawnEgg HOWLER_EGG = new MMSpawnEgg(
        "elokosa_howler",
        1315350,
        6051049,
        EntityElokosaHowler::new);
    public static final MMSpawnEgg FROSTMAW_EGG = new MMSpawnEgg("frostmaw", 0xf7faff, 0xafcdff, EntityFrostmaw::new);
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
        ELOKOSA_EGG.register();
        HOWLER_EGG.register();
        FROSTMAW_EGG.register();
        GameRegistry.registerItem(ICE_CRYSTAL, "ice_crystal");
        GameRegistry.registerItem(PETIOLE, "music_disc_petiole");
        NAGA_EGG.register();
        GameRegistry.registerItem(NAGA_FANG, "naga_fang");
        GameRegistry.registerItem(NAGA_DAGGER, "naga_fang_dagger");
        MinecraftForge.EVENT_BUS.register(NAGA_DAGGER);
        MinecraftForge.EVENT_BUS.register(NAGA_FANG);
        LUMINOUS_JELLY.setTextureName(MobRewindMM.MODID + ":glowing_jelly");
        LUMINOUS_JELLY.setUnlocalizedName(MobRewindMM.MODID + ".glowing_jelly");
        GameRegistry.registerItem(LUMINOUS_JELLY, "glowing_jelly");
        LANTERN_EGG.register();
        GROTTOL_EGG.register();
        GameRegistry.registerItem(CAPTURED_GROTTOL, "captured_grottol");
        GameRegistry.addSmelting(CAPTURED_GROTTOL, new ItemStack(Items.diamond), 1F);
    }
}
