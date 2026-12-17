package industries.angelic.mobrewindmm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.entity.EntityPoisonBall;

public final class NagaEffects {

    private static IIcon pixel, bubble;

    private NagaEffects() {}

    public static void register(TextureMap atlas) {
        pixel = atlas.registerIcon("mobrewindmm:naga_pixel");
        bubble = atlas.registerIcon("mobrewindmm:naga_bubble");
    }

    public static void swoop(EntityNaga naga) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new MovingSound(new ResourceLocation("mobrewindmm", "naga.swoop")) {

                {
                    volume = 2;
                    field_147663_c = 1.2F;
                    update();
                }

                @Override
                public void update() {
                    donePlaying = !naga.isEntityAlive() || naga.worldObj != Minecraft.getMinecraft().theWorld;
                    xPosF = (float) naga.posX;
                    yPosF = (float) naga.posY;
                    zPosF = (float) naga.posZ;
                }
            });
    }

    private static Vec3 radial(Entity e, double radius) {
        Vec3 v = Vec3.createVectorHelper(radius, 0, 0);
        v.rotateAroundY(e.worldObj.rand.nextFloat() * 6.2831855F);
        v.rotateAroundX(e.worldObj.rand.nextFloat() * 6.2831855F);
        return v;
    }

    public static void charge(EntityNaga mob) {
        if (mob.mouth == null) return;
        for (int i = 0; i < 4; i++) {
            Vec3 v = radial(mob, 3);
            emit(
                mob,
                mob.mouth.addVector(v.xCoord, v.yCoord, v.zCoord),
                Vec3.createVectorHelper(0, 0, 0),
                null,
                15,
                0.9,
                mob);
        }
    }

    public static void burst(EntityNaga mob) {
        if (mob.mouth == null) return;
        for (int i = 0; i < 25; i++) {
            Vec3 v = radial(mob, 0.25);
            emit(
                mob,
                mob.mouth.addVector(v.xCoord, v.yCoord, v.zCoord),
                v,
                null,
                20 + mob.getRNG()
                    .nextInt(10),
                0.6,
                null,
                2.4);
        }
    }

    public static void impact(EntityPoisonBall ball) {
        Vec3 center = Vec3.createVectorHelper(ball.posX, ball.posY, ball.posZ);
        for (int i = 0; i < 75; i++) {
            Vec3 v = radial(ball, ball.worldObj.rand.nextFloat() * 0.25);
            IIcon icon = i < 26 ? null : i < 52 ? pixel : bubble;
            int life = i < 26 ? 30 + ball.worldObj.rand.nextInt(17)
                : i < 52 ? 10 + ball.worldObj.rand.nextInt(5) : 20 + ball.worldObj.rand.nextInt(10);
            emit(ball, i < 26 ? center : center.addVector(v.xCoord, v.yCoord, v.zCoord), v, icon, life, 0.6, null, 3.5);
        }
    }

    public static void trail(EntityPoisonBall ball) {
        for (int step = 0; step < 4; step++) {
            double t = step * 0.25 - 0.5;
            Vec3 point = Vec3.createVectorHelper(
                ball.prevPosX + (ball.posX - ball.prevPosX) * t,
                ball.prevPosY + (ball.posY - ball.prevPosY) * t + 0.25,
                ball.prevPosZ + (ball.posZ - ball.prevPosZ) * t);
            for (int i = 0; i < 4; i++) {
                if (i == 3 && ball.worldObj.rand.nextFloat() >= 0.9F) continue;
                double scale = i == 0 ? 0.02 : 0.06;
                Vec3 v = Vec3.createVectorHelper(jitter(ball) * scale, jitter(ball) * scale, jitter(ball) * scale);
                int life = i == 0 ? 15 + ball.worldObj.rand.nextInt(10) : 10 + ball.worldObj.rand.nextInt(5);
                emit(
                    ball,
                    i == 1 || i == 2 ? point.addVector(v.xCoord, v.yCoord, v.zCoord) : point,
                    v,
                    i == 0 ? null : i == 3 ? bubble : pixel,
                    life,
                    i == 3 ? 0.85 : 0.99,
                    null);
            }
        }
    }

    private static double jitter(Entity entity) {
        return entity.worldObj.rand.nextFloat() * 2 - 1;
    }

    private static void emit(Entity source, Vec3 p, Vec3 v, IIcon icon, int life, double drag, EntityNaga target) {
        emit(source, p, v, icon, life, drag, target, 1);
    }

    private static void emit(Entity source, Vec3 p, Vec3 v, IIcon icon, int life, double drag, EntityNaga target,
        double speed) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new Acid(source, p, v, icon, life, drag, target, speed));
    }

    private static final class Acid extends EntityFX {

        private final EntityNaga target;
        private final double drag;

        Acid(Entity source, Vec3 p, Vec3 v, IIcon icon, int life, double drag, EntityNaga target, double speed) {
            super(source.worldObj, p.xCoord, p.yCoord, p.zCoord);
            this.target = target;
            this.drag = drag;
            noClip = true;
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            motionX = speed * v.xCoord;
            motionY = speed * v.yCoord;
            motionZ = speed * v.zCoord;
            particleMaxAge = life;
            float value = rand.nextFloat() * (target == null ? 0.1F : 0.15F);
            particleRed = particleBlue = (icon == pixel ? 0.07F : 0.25F) + value;
            particleGreen = (icon == pixel ? 0.25F : 0.75F) + value;
            particleIcon = icon;
            if (icon == null) {
                particleScale *= 1.875F;
                setParticleTextureIndex(target == null ? 7 : 0);
            } else particleScale = 1.5F;
        }

        @Override
        public int getFXLayer() {
            return particleIcon == null ? 0 : 2;
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            float progress = (float) particleAge / particleMaxAge;
            if (particleIcon == null) setParticleTextureIndex((int) (7 * (target == null ? 1 - progress : progress)));
            if (target != null) {
                if (target.mouth == null || target.action() != EntityNaga.Action.SPIT) {
                    setDead();
                    return;
                }
                Vec3 d = target.mouth.subtract(Vec3.createVectorHelper(posX, posY, posZ));
                if (d.lengthVector() < 0.5) {
                    setDead();
                    return;
                }
                double pull = -0.7 * progress * progress;
                motionX = pull * d.xCoord;
                motionY = pull * d.yCoord;
                motionZ = pull * d.zCoord;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
        }
    }
}
