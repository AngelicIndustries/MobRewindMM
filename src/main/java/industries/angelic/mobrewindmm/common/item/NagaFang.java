package industries.angelic.mobrewindmm.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.brewing.PotionBrewEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class NagaFang extends Item {

    // Keep the NBT effect distinct from Mob Rewind's metadata 8192 centipede recipe.
    // Vanilla uses the base potion's duration bits to decide whether redstone can brew.
    private static final int BASE = 8192 | 1024 | 13;
    private static final int LONG = 64;

    public NagaFang() {
        setUnlocalizedName("mobrewindmm.naga_fang");
        setTextureName("mobrewindmm:naga_fang");
        setCreativeTab(CreativeTabs.tabMaterials);
        // Use the existing pufferfish transformation for canBrew. A separate metadata path
        // would make NEI generate a second set of Water Breathing recipes before our event runs.
        setPotionEffect(PotionHelper.field_151423_m);
    }

    @SubscribeEvent
    public void brew(PotionBrewEvent.Pre event) {
        ItemStack ingredient = event.getItem(3);
        if (ingredient == null || ingredient.getItem() != this) return;
        boolean used = false;
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = event.getItem(i);
            if (bottle == null || bottle.getItem() != Items.potionitem
                || bottle.getItemDamage() != 16
                || bottle.hasTagCompound()) continue;
            event.setItem(i, bottle(BASE));
            used = true;
        }
        if (used && --ingredient.stackSize <= 0) event.setItem(3, null);
        event.setCanceled(true);
    }

    public static ItemStack potion(boolean extended, boolean splash) {
        int metadata = extended ? BASE | LONG : BASE;
        return bottle(splash ? PotionHelper.applyIngredient(metadata, PotionHelper.gunpowderEffect) : metadata);
    }

    private static ItemStack bottle(int metadata) {
        ItemStack result = new ItemStack(Items.potionitem, 1, metadata);
        PotionEffect resistance = PoisonResistance.create((metadata & LONG) == 0 ? 3600 : 9600);
        NBTTagList effects = new NBTTagList();
        effects.appendTag(resistance.writeCustomPotionEffectToNBT(new NBTTagCompound()));
        result.setTagInfo("CustomPotionEffects", effects);
        result.getTagCompound()
            .setBoolean("MMNaga", true);
        String name = ItemPotion.isSplash(metadata) ? "item.mobrewindmm.naga_splash.name"
            : "item.mobrewindmm.naga_potion.name";
        result.setStackDisplayName(StatCollector.translateToLocal(name));
        return result;
    }

    @SubscribeEvent
    public void finish(PotionBrewEvent.Post event) {
        for (int i = 0; i < 3; i++) {
            ItemStack stack = event.getItem(i);
            if (stack == null || stack.getItem() != Items.potionitem
                || !stack.hasTagCompound()
                || !stack.getTagCompound()
                    .getBoolean("MMNaga"))
                continue;
            int meta = stack.getItemDamage();
            int desired = (meta & LONG) == 0 ? 3600 : 9600;
            List<PotionEffect> effects = Items.potionitem.getEffects(stack);
            if (effects != null && effects.size() == 1
                && (effects.get(0)
                    .getDuration() != desired || ItemPotion.isSplash(meta)))
                event.setItem(i, bottle(meta));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.mobrewindmm.naga_fang.tip"));
    }
}
