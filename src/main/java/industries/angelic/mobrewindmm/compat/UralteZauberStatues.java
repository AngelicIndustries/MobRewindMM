package industries.angelic.mobrewindmm.compat;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.mobrewindmm.config.FrostmawConfig;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;

/** Loaded only when Uralte Zauber is installed. */
public final class UralteZauberStatues {

    private static final String SOURCE = "mobrewindmm:frost";

    private UralteZauberStatues() {}

    public static boolean frozen(EntityLivingBase entity) {
        return FrozenEntityState.isFrozen(entity);
    }

    public static void freeze(EntityLivingBase entity) {
        if (!FrozenEntityState.freeze(entity, FrostmawConfig.freezeDuration)) return;
        // Tag this specific statue. UZ discards the marker with it, even on an early shatter.
        FrozenEntityState.validState(entity)
            .setBoolean(SOURCE, true);
        entity.playSound("mobrewindmm:frostmaw.frozencrash", 1, 1);
    }

    public static void thaw(EntityLivingBase entity) {
        if (entity.worldObj.isRemote) return;
        NBTTagCompound state = FrozenEntityState.validState(entity);
        if (state != null && state.getBoolean(SOURCE) && FrozenEntityState.isIceStatue(entity))
            FrozenEntityState.thaw(entity, false);
    }
}
