package industries.angelic.mobrewindmm.common.entity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.function.Predicate;
import java.util.function.ToLongBiFunction;

import net.minecraft.entity.EntityLivingBase;

import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.body.BodyClearance;
import industries.angelic.behavioral.entity.body.BodyPose;
import industries.angelic.behavioral.entity.body.BodyShape;

/** Test the minimum open span for lift separately from the full, banked visual stroke. */
final class NagaSpace {

    // The published Behavioral dependency predates the travel overload with custom drag.
    private static final MethodHandle STEP = step();

    private static final Predicate<EntityNaga> LIFT = register(NagaSpace::open, EntityNaga.class);

    static boolean canFly(EntityNaga mob) {
        return LIFT.test(mob);
    }

    private static void open(EntityNaga mob, BodyPose pose, BodyShape.Parts out) {
        double yaw = Math.toRadians(pose.yaw), c = Math.cos(yaw), s = Math.sin(yaw);
        for (int side = 1; side >= -1; side -= 2) {
            out.none();
            for (int i = 1; i <= 6; i++) {
                double lateral = side * (i + .25);
                double x = c * lateral - s * .25, z = s * lateral + c * .25;
                double w = .59 * Math.abs(c) + 1.24 * Math.abs(s), d = .59 * Math.abs(s) + 1.24 * Math.abs(c);
                out.also(x - w, .16, z - d, x + w, 1.3 + i * .16, z + d);
            }
        }
    }

    // The pinned Behavioral release has BodyClearance but predates the shared flight policy.
    @SuppressWarnings("unchecked")
    private static Predicate<EntityNaga> register(BodyShape<EntityNaga> open, Class<?>... types) {
        try {
            return (Predicate<EntityNaga>) Class.forName("industries.angelic.behavioral.entity.body.WingFlight")
                .getMethod("register", BodyShape.class, Class[].class)
                .invoke(null, open, types);
        } catch (ClassNotFoundException | NoSuchMethodException older) {
            BodyClearance<EntityNaga> clearance = new BodyClearance<>(open, Collections.emptySet());
            return mob -> mob.worldObj == null || mob.worldObj.isRemote
                || mob.noClip
                || clearance.fitsAt(
                    mob,
                    new BodyPose(mob.posX, mob.posY, mob.posZ, mob.renderYawOffset, mob.rotationPitch, 0, 0));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Cannot register wing clearance", ex);
        }
    }

    private final ToLongBiFunction<EntityNaga, BodyPose> wings = checker();
    private int nextCheck, mask;

    @SuppressWarnings("unchecked")
    private static ToLongBiFunction<EntityNaga, BodyPose> checker() {
        BodyShape<EntityNaga> stroke = NagaSpace::stroke;
        try {
            // The pinned release predates FoldingParts. It can still test the same shapes.
            return (ToLongBiFunction<EntityNaga, BodyPose>) Class
                .forName("industries.angelic.behavioral.entity.body.FoldingParts")
                .getConstructor(BodyShape.class, int.class)
                .newInstance(stroke, 6);
        } catch (ClassNotFoundException | NoSuchMethodException oldVersion) {
            return new BodyClearance<>(stroke, Collections.emptySet())::blocked;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Cannot create Behavioral wing clearance", ex);
        }
    }

    int check(EntityNaga mob) {
        if (mob.ticksExisted >= nextCheck) {
            nextCheck = mob.ticksExisted + 2;
            mask = (int) wings
                .applyAsLong(mob, new BodyPose(mob.posX, mob.posY, mob.posZ, mob.rotationYaw, mob.rotationPitch, 0, 0));
        }
        return mask;
    }

    private static void stroke(EntityNaga mob, BodyPose pose, BodyShape.Parts out) {
        if (mob.flight() == EntityNaga.Flight.FALLEN || mob.flight() == EntityNaga.Flight.FALLING
            || !mob.isEntityAlive()) return;
        double yaw = Math.toRadians(pose.yaw);
        double c = Math.cos(yaw), s = Math.sin(yaw);
        // 8 + 15 + 20 + 11 pixels to the hand, then up to 53 more along the outer rib.
        // The two tips bank in opposite directions. Check forward into the next two ticks of travel.
        for (int side = 1; side >= -1; side -= 2) {
            out.none();
            for (int i = 1; i <= 6; i++) {
                double lateral = side * (i + .25);
                double x = c * lateral - s * .25, z = s * lateral + c * .25;
                double w = .59 * Math.abs(c) + 1.24 * Math.abs(s), d = .59 * Math.abs(s) + 1.24 * Math.abs(c);
                double height = .55 + i * (.16 + mob.hover() * .42);
                double y = .75 - lateral * Math.sin(Math.toRadians(10 * mob.bank()));
                out.also(
                    x - w + Math.min(0, 2 * mob.motionX),
                    Math.max(.08, y - height),
                    z - d + Math.min(0, 2 * mob.motionZ),
                    x + w + Math.max(0, 2 * mob.motionX),
                    y + height,
                    z + d + Math.max(0, 2 * mob.motionZ));
            }
        }
    }

    private static MethodHandle step() {
        try {
            return MethodHandles.publicLookup()
                .findStatic(
                    FlightMotor.class,
                    "travel",
                    MethodType.methodType(void.class, EntityLivingBase.class, double.class, double.class));
        } catch (NoSuchMethodException oldVersion) {
            return null;
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static void move(EntityLivingBase mob) {
        if (STEP == null) {
            mob.moveEntity(mob.motionX, mob.motionY, mob.motionZ);
            return;
        }
        try {
            STEP.invokeExact(mob, 1D, 1D);
        } catch (RuntimeException | Error ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IllegalStateException(ex);
        }
    }
}
