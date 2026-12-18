package industries.angelic.mobrewindmm.common.savanna;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import net.minecraft.util.ResourceLocation;

import org.joml.Vector3f;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.ModelPose;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MolangContext;
import com.geckolib.renderer.base.GeoModelRenderer;

import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.DeathDrop;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana.Act;

/** The death clips hold their final pose. Sample each attachment once without a client or a GL context. */
final class MaskLanding {

    private static final Vector3f BIRD = endpoint("umvuthana", Act.DIE, "maskTwitcher");
    private static final Vector3f CHIEF = endpoint("umvuthi", Act.DEATH, "mask");

    static void release(Umvuthana bird, DeathDrop drop) {
        Vector3f pivot = bird.boss() ? CHIEF : BIRD;
        float scale = bird.modelScale();
        drop.release(bird, pivot.x * scale, pivot.y * scale + .01, pivot.z * scale);
    }

    private static Reader read(String path) throws IOException {
        var input = DepEnsurerAPI.open(MobRewindMM.MODID, "mm182", "assets/mowziesmobs/" + path);
        if (input == null) throw new IOException("Missing " + path);
        return new InputStreamReader(input, StandardCharsets.UTF_8);
    }

    private static Vector3f endpoint(String key, Act death, String bone) {
        String path = "geo/" + key + ".geo.json";
        try (Reader geometry = read(path); Reader animation = read("animations/" + key + ".animation.json")) {
            var loader = new GeckoLibGsonLoader();
            var model = loader.loadModel(new ResourceLocation(MobRewindMM.MODID, path), geometry);
            var clip = loader.loadAnimations(animation)
                .getAnimation(death.clip);
            ModelPose pose = ModelPose.create(model);
            pose.apply(AnimationProcessor.evaluate(clip, death.length / 20D, MolangContext.EMPTY), false);
            return GeoModelRenderer.captureTransforms(model, pose)
                .getBone(bone)
                .get()
                .modelSpacePosition();
        } catch (IOException | RuntimeException error) {
            MobRewindMM.LOG.error("Could not pose " + key + " for its mask drop", error);
            return new Vector3f();
        }
    }
}
