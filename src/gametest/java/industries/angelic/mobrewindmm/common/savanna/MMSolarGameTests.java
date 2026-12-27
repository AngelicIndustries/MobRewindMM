package industries.angelic.mobrewindmm.common.savanna;

import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;

public final class MMSolarGameTests {

    private MMSolarGameTests() {}

    @GameTest(description = "Solar Beam hits along its path and stops at a wall")
    public static void beam(TestContext t) {
        EntityPlayer caster = t.player("SunTester", 0, -4)
            .entity();
        caster.rotationYaw = caster.rotationPitch = 0;
        t.fill(-1, 0, 2, 1, 2, 2, Blocks.stone);
        t.check(SolarEffect.cast(caster, SolarEffect.BEAM), "beam did not spawn");
        EntityCow exposed = t.spawnVanilla(EntityCow::new, 0, -1);
        EntityCow behindWall = t.spawnVanilla(EntityCow::new, 0, 4);
        t.sequence()
            .waitTicks(19)
            .then(() -> {
                t.check(exposed.getHealth() == exposed.getMaxHealth(), "beam hit during windup");
                exposed.setPosition(t.x(0), t.y(0), t.z(-1));
                behindWall.setPosition(t.x(0), t.y(0), t.z(4));
            })
            .waitTicks(4)
            .then(() -> {
                t.check(exposed.getHealth() < exposed.getMaxHealth(), "beam missed the exposed target");
                t.check(behindWall.getHealth() == behindWall.getMaxHealth(), "beam went through stone");
            })
            .succeed();
    }

    @GameTest(description = "Umvuthi is safe inside his own beam and Sunstrike but vulnerable to other casters")
    public static void ownSunlight(TestContext t) {
        Umvuthi chief = t.spawnVanilla(Umvuthi::new, 0, 0);
        float health = chief.getHealth();
        t.check(SolarEffect.cast(chief, SolarEffect.BEAM), "beam did not spawn");
        t.check(SolarEffect.strike(chief, chief.posX, chief.posY, chief.posZ), "Sunstrike did not spawn");
        t.sequence()
            .waitTicks(38)
            .then(() -> {
                t.check(chief.getHealth() == health && chief.lost == 0, "own cast hurt the chief");
                t.check(!chief.attackEntityFrom(DamageSource.causeMobDamage(chief), 4), "accepted own damage source");
                EntityPlayer player = t.player("OtherCaster", 0, -4)
                    .entity();
                t.check(
                    SolarEffect.strike(player, chief.posX, chief.posY, chief.posZ),
                    "player Sunstrike did not spawn");
            })
            .waitTicks(38)
            .then(() -> t.check(chief.getHealth() < health, "immune to another caster"))
            .succeed();
    }
}
