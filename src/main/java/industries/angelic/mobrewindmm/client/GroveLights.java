package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.apache.commons.io.IOUtils;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import com.geckolib.renderer.base.RenderPassInfo;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana.Act;

/** One depth-tested batch after Angelica has composited the world, like Uralte Zauber's Light spell. */
public final class GroveLights {

    private static final GroveLights INSTANCE = new GroveLights();
    private final List<Light> lights = new ArrayList<>();
    private int count, program, packUniform;
    private boolean inWorld;

    static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    @SubscribeEvent
    public void start(TickEvent.RenderTickEvent event) {
        count = 0;
        inWorld = event.phase == TickEvent.Phase.START;
    }

    static void render(RenderPassInfo<Umvuthana> pass, float age) {
        boolean shaders = RenderLantern.shadersActive();
        if (shaders && RenderLantern.shadowPass()) return;
        Umvuthana mob = pass.animatable();
        boolean boss = mob.boss();
        String pivot = boss ? "sun_render" : "head";
        var bone = pass.transforms()
            .getBone(pivot)
            .orElse(null);
        if (bone == null) return;
        float wave = (float) Math.sin(4 * age);
        float factor = mob.action() == Act.NOVA && mob.frame() > 90 ? Math
            .min(1, Math.max(0, AnimationClock.sample(mob, Act.NOVA.name(), mob.frame(), pass.partialTick()) - 90) / 10)
            : 1;
        // Portraits (including Vintage Damage Indicators) have their own projection and framebuffer.
        // They must finish before the caller restores those, even during a world render.
        boolean preview = !INSTANCE.inWorld || mob.worldObj != Minecraft.getMinecraft().theWorld;
        float scale = preview ? RenderSolar.previewScale() : 1;
        float glow = RenderSolar.glowSize(mob, pass.partialTick()) * factor * scale;
        if (!preview && glow > 0) mob.sunSmoke(bone.modelSpacePosition(), pass.partialTick());
        if (!(shaders || boss) || !INSTANCE.available()) {
            if (boss) pass.runAtBone(pivot, () -> RenderSolar.sun(wave, factor, glow));
            else pass.runAtBone(pivot, () -> RenderSolar.spark(wave, glow));
            return;
        }
        if (INSTANCE.count == INSTANCE.lights.size()) INSTANCE.lights.add(new Light());
        Light light = INSTANCE.lights.get(INSTANCE.count);
        light.matrix = bone.renderSpaceMatrix();
        light.radiusScale = preview ? scale * bone.modelSpaceMatrix()
            .getScale(light.scale).x : light.matrix.getScale(light.scale).x;
        light.boss = boss;
        light.wave = wave;
        light.factor = factor;
        light.glow = glow;
        if (preview) INSTANCE.drawLights(INSTANCE.count, INSTANCE.count + 1, shaders);
        else INSTANCE.count++;
    }

    private boolean available() {
        if (program != 0) return program > 0;
        if (!GLContext.getCapabilities().OpenGL20) {
            program = -1;
            return false;
        }
        int vertex = 0, fragment = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, "sun.vert");
            fragment = compile(GL20.GL_FRAGMENT_SHADER, "sun.frag");
            program = GL20.glCreateProgram();
            GL20.glAttachShader(program, vertex);
            GL20.glAttachShader(program, fragment);
            GL20.glLinkProgram(program);
            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0)
                throw new IllegalStateException(GL20.glGetProgramInfoLog(program, 4096));
            packUniform = GL20.glGetUniformLocation(program, "shaderPack");
        } catch (IOException | RuntimeException error) {
            if (program > 0) GL20.glDeleteProgram(program);
            program = -1;
            MobRewindMM.LOG.warn("Cannot draw grove lights, using the regular sun layer", error);
        } finally {
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
        return program > 0;
    }

    private static int compile(int type, String file) throws IOException {
        ResourceLocation path = new ResourceLocation("mobrewindmm", "shaders/" + file);
        String code;
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(path)
            .getInputStream()) {
            code = IOUtils.toString(in, StandardCharsets.UTF_8);
        }
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, code);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == 0) {
            String message = GL20.glGetShaderInfoLog(id, 4096);
            GL20.glDeleteShader(id);
            throw new IllegalStateException(message);
        }
        return id;
    }

    @SubscribeEvent
    public void draw(RenderWorldLastEvent event) {
        inWorld = false;
        if (count == 0) return;
        int end = count;
        count = 0;
        drawLights(0, end, RenderLantern.shadersActive());
    }

    private void drawLights(int start, int end, boolean shaders) {
        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_TEXTURE_BIT | GL11.GL_ENABLE_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(RenderSolar.SPARK);
            GL20.glUseProgram(program);
            GL20.glUniform1i(packUniform, shaders ? 1 : 0);
            Tessellator t = Tessellator.instance;
            t.startDrawing(GL11.GL_TRIANGLES);
            for (int i = start; i < end; i++) lights.get(i)
                .emit(t, shaders);
            t.draw();
            boolean started = false;
            for (int i = start; i < end; i++) {
                Light light = lights.get(i);
                if (light.glow <= 0) continue;
                if (!started) {
                    Minecraft.getMinecraft()
                        .getTextureManager()
                        .bindTexture(RenderLantern.HALO);
                    t.startDrawing(GL11.GL_TRIANGLES);
                    t.setColorRGBA(255, 255, 255, 0); // Select the glow pass.
                    started = true;
                }
                light.billboard(t, light.glow);
            }
            if (started) t.draw();
        } finally {
            GL20.glUseProgram(previous);
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(unit);
        }
    }

    private static final class Light {

        private static final SunMesh SUN = new SunMesh();
        private final Vector3f scale = new Vector3f();
        Matrix4f matrix;
        boolean boss;
        float wave, factor, glow, radiusScale;

        void emit(Tessellator t, boolean shaders) {
            if (boss && !shaders) {
                SUN.emit(t, matrix, wave, factor);
                return;
            }
            // Use the outer shell radius for Umvuthi and the middle eight sprite texels for the birds.
            float radius = radiusScale
                * (boss ? SunMesh.outerRadius(wave, factor) : RenderSolar.sparkSize(wave) * .25F);
            t.setColorOpaque(255, 255, 255);
            billboard(t, radius * 1.125F);
        }

        private void billboard(Tessellator t, float radius) {
            for (int sign = -1; sign <= 1; sign += 2) {
                corner(t, radius, -1, -1);
                corner(t, radius, sign, -sign);
                corner(t, radius, 1, 1);
            }
        }

        private void corner(Tessellator t, float radius, int u, int v) {
            t.addVertexWithUV(matrix.m30() + radius * u, matrix.m31() + radius * v, matrix.m32(), u, v);
        }
    }
}
