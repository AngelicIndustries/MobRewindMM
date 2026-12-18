package industries.angelic.mobrewindmm.common.entity;

import net.minecraft.world.World;

public final class EntityElokosaHowler extends EntityElokosa {

    public EntityElokosaHowler(World world) {
        super(world);
    }

    @Override
    public boolean howler() {
        return true;
    }
}
