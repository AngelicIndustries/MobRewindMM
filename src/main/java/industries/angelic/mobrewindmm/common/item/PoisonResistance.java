package industries.angelic.mobrewindmm.common.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import cpw.mods.fml.common.Loader;
import industries.angelic.angellib.util.PotionUtil;
import industries.angelic.mobrewindmm.common.MMPotion;
import industries.angelic.mobrewindmm.config.NagaConfig;

public final class PoisonResistance extends MMPotion {

    private static Potion effect;

    private PoisonResistance(int id) {
        super(id, false, 0x66FF33, "poison_resistance", "poison_resist");
    }

    public static boolean useSharedEffect() {
        if (!Loader.isModLoaded("mobrewind")) return false;
        effect = PotionUtil.getPotionByName("potion.poison_resistance");
        return effect != null;
    }

    public static void register() {
        if (effect == null) effect = new PoisonResistance(NagaConfig.poisonResistancePotionId);
    }

    static PotionEffect create(int duration) {
        return new PotionEffect(effect.id, duration);
    }

    public static void clearPoison(EntityLivingBase entity) {
        if (effect instanceof PoisonResistance && !entity.worldObj.isRemote
            && entity.isPotionActive(effect)
            && entity.isPotionActive(poison)) entity.removePotionEffect(poison.id);
    }
}
