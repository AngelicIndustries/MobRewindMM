package industries.angelic.mobrewindmm.common;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.MobRewindMM;

public class MMPotion extends Potion {

    private final ResourceLocation icon;

    public MMPotion(int id, boolean harmful, int color, String key) {
        this(id, harmful, color, key, key);
    }

    protected MMPotion(int id, boolean harmful, int color, String key, String texture) {
        super(id, harmful, color);
        setPotionName("potion.mobrewindmm." + key);
        icon = new ResourceLocation(MobRewindMM.MODID, "textures/mob_effect/" + texture + ".png");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(icon);
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}
