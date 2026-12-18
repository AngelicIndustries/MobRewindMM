package industries.angelic.mobrewindmm.common.item;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.angellib.util.PotionUtil;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.config.NagaConfig;

public final class PoisonResistance extends Potion {

    private static final ResourceLocation ICON = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/mob_effect/poison_resist.png");
    private static Potion effect;

    private PoisonResistance(int id) {
        super(id, false, 0x66FF33);
        setPotionName("potion.mobrewindmm.poison_resistance");
    }

    public static void register() {
        // Mob Rewind registers its effect first and owns poison removal when we share it.
        if (Loader.isModLoaded("mobrewind")) {
            effect = PotionUtil.getPotionByName("potion.poison_resistance");
            if (effect != null) return;
        }
        int id = NagaConfig.poisonResistancePotionId;
        if (id < 1 || id >= potionTypes.length || potionTypes[id] != null) throw new IllegalStateException(
            "Potion " + id + " unavailable. Change naga.poisonResistancePotionId in mobrewindmm.cfg.");
        effect = new PoisonResistance(id);
    }

    static PotionEffect create(int duration) {
        return new PotionEffect(effect.id, duration);
    }

    public static void clearPoison(EntityLivingBase entity) {
        if (effect instanceof PoisonResistance && !entity.worldObj.isRemote
            && entity.isPotionActive(effect)
            && entity.isPotionActive(poison)) entity.removePotionEffect(poison.id);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect active, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(ICON);
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}
