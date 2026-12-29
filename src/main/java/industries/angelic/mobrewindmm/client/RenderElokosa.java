package industries.angelic.mobrewindmm.client;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.ModelPose;
import com.geckolib.cache.animation.Animation;
import com.geckolib.loading.math.MolangContext;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa.Action;

/** Resolve the pack's geometry and clips through Dep Ensurer, including resource pack overrides. */
public final class RenderElokosa extends GeoEntityRenderer<EntityElokosa> {

    private static final ResourceLocation NORMAL = skin(""), ELITE = skin("_elite"), BLEND = skin("_transforming");
    private static final ResourceLocation[] MARKS = { skin("_paw_full"), skin("_paw_gibbous"), skin("_paw_half"),
        skin("_paw_crescent") };
    private float blend;

    private static ResourceLocation asset(String path) {
        return new ResourceLocation(MobRewindMM.MODID, path);
    }

    private static ResourceLocation skin(String suffix) {
        return asset("textures/entity/elokosa" + suffix + ".png");
    }

    public RenderElokosa() {
        super(new RuntimeModel<>("elokosa", "elokosa", e -> e.howler() ? ELITE : NORMAL), .45F);
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        addRenderLayer(new TextureLayerGeoLayer<EntityElokosa>(this, BLEND) {

            @Override
            public void render(RenderPassInfo<EntityElokosa> info) {
                if (blend > 0) draw(info, BLEND, blend);
            }
        });
        addRenderLayer(new TextureLayerGeoLayer<EntityElokosa>(this, MARKS[0]) {

            @Override
            public void render(RenderPassInfo<EntityElokosa> info) {
                int moon = info.animatable()
                    .moon();
                draw(info, MARKS[Math.min(3, Math.min(moon, 8 - moon))], 1);
            }
        });
    }

    private static void draw(RenderPassInfo<EntityElokosa> info, ResourceLocation texture, float opacity) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        info.reRender(texture, 1, 1, 1, opacity);
    }

    @Override
    protected float getDeathMaxRotation(net.minecraft.entity.EntityLivingBase entity) {
        return 0;
    }

    private static void hide(ModelPose pose, String bone, boolean hidden) {
        pose.get(bone)
            .ifPresent(
                b -> b.skipRender(hidden)
                    .skipChildrenRender(hidden));
    }

    @Override
    protected void applyRenderPose(EntityElokosa e, ModelPose pose, float swing, float amount, float yaw, float pitch,
        float partial) {
        String surface = e.face() == ForgeDirection.DOWN ? "ground"
            : e.face() == ForgeDirection.UP ? "ceiling" : "wall";
        boolean floor = surface.equals("ground");
        Action a = e.action();
        String clip = switch (a) {
            case IDLE -> floor ? amount > .015F ? "walk" : "idle" : "idle_" + surface;
            case DAWN, DUSK -> a.clip + (floor ? "" : "_" + surface);
            case TAKEOFF, LAND, HURT, SCREAM -> a.clip + "_" + surface;
            default -> a.clip;
        };
        boolean loop = a == Action.IDLE || a == Action.SIT || a == Action.AIR;
        if (loop) AnimationClock.reset(e);
        double t = (loop ? e.ticksExisted + partial : AnimationClock.sample(e, a.name(), e.frame(), partial)) / 20.0;
        Animation anim = model.getBakedAnimation(e, clip);
        if (anim != null) {
            double length = Math.max(.001, anim.length());
            pose.apply(
                AnimationProcessor.evaluate(anim, loop ? t % length : Math.min(t, length), MolangContext.EMPTY),
                false);
        }
        if (a == Action.SCREAM) {
            Animation jaw = model.getBakedAnimation(e, "scream_jaw_only");
            if (jaw != null)
                pose.apply(AnimationProcessor.evaluate(jaw, Math.min(jaw.length(), t), MolangContext.EMPTY), false);
        }
        float form = pose.get("whichFormController")
            .map(b -> Math.abs(b.getTranslateX()))
            .orElse(0F);
        blend = pose.get("transformTextureController")
            .map(b -> Math.min(1F, Math.abs(b.getTranslateX())))
            .orElse(0F);
        boolean night = form > .1F || e.night();
        shadowSize = .4F + .5F * (form <= .1F ? (night ? 1 : 0) : Math.min(1, form));
        if (floor) ElokosaGait.apply(e, pose, swing, amount, partial);
        hide(pose, "root", !night);
        hide(pose, "root_day", form >= 1 || form <= .1F && e.night());
        hide(pose, "scythe", !e.howler());
        hide(pose, "beard", !e.howler());
        hide(pose, "tailTuft", e.howler());
        if (e.howler()) for (int i = 1; i <= 4; i++) pose.get("tuft" + i)
            .ifPresent(b -> b.setScaleY(b.getScaleY() * 1.18F));
        pose.get(night ? "headLook" : "head_day")
            .ifPresent(b -> {
                b.setRotX(b.getRotX() + (float) Math.toRadians(pitch));
                b.setRotY(b.getRotY() + (float) Math.toRadians(yaw));
            });
    }
}
