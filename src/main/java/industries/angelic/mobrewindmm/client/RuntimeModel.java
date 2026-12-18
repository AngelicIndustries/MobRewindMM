package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.model.GeoModel;

import industries.angelic.mobrewindmm.MobRewindMM;

final class RuntimeModel<T extends com.geckolib.animatable.GeoAnimatable> extends GeoModel<T>
    implements IResourceManagerReloadListener {

    private final ResourceLocation GEO, ANIM;
    private final java.util.function.Function<T, ResourceLocation> texture;

    RuntimeModel(String geometry, String animation, java.util.function.Function<T, ResourceLocation> texture) {
        GEO = new ResourceLocation(MobRewindMM.MODID, "geo/" + geometry + ".geo.json");
        ANIM = new ResourceLocation(MobRewindMM.MODID, "animations/" + animation + ".animation.json");
        this.texture = texture;
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(this);
    }

    private ResourceLocation planeTexture;

    RuntimeModel<T> twoSided(ResourceLocation skin) {
        planeTexture = skin;
        return this;
    }

    private BakedGeoModel geometry;
    private BakedAnimations clips;

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        geometry = null;
        clips = null;
    }

    private Reader read(ResourceLocation key) throws IOException {
        return new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(key)
                .getInputStream(),
            StandardCharsets.UTF_8);
    }

    private void load() {
        if (clips != null) return;
        GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
        try (Reader geo = read(GEO); Reader anim = read(ANIM)) {
            geometry = loader.loadModel(GEO, geo);
            if (planeTexture != null) FeatherPlanes.complete(geometry, planeTexture);
            clips = loader.loadAnimations(anim);
        } catch (IOException failure) {
            throw new IllegalStateException("Missing assets from mm182 for " + GEO, failure);
        }
    }

    @Override
    public ResourceLocation getModelResource(T e) {
        return GEO;
    }

    @Override
    public ResourceLocation getAnimationResource(T e) {
        return ANIM;
    }

    @Override
    public ResourceLocation getTextureResource(T e) {
        return texture.apply(e);
    }

    @Override
    public BakedGeoModel getBakedModel(ResourceLocation path) {
        load();
        return geometry;
    }

    @Override
    public BakedAnimations getBakedAnimations(T e) {
        load();
        return clips;
    }

    @Override
    public Animation getBakedAnimation(T e, String name) {
        return getBakedAnimations(e).getAnimation(name);
    }
}
