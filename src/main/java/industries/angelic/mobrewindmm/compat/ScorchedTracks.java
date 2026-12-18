package industries.angelic.mobrewindmm.compat;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.pastfootsteps.api.ContactEvents;
import industries.angelic.pastfootsteps.client.ResolvedContact;
import industries.angelic.pastfootsteps.config.Config;
import industries.angelic.pastfootsteps.footprint.DecalGeometry;
import industries.angelic.pastfootsteps.footprint.DecalGeometry.Vertex;
import industries.angelic.pastfootsteps.footprint.FootprintSettings;
import industries.angelic.pastfootsteps.movement.ContactKind;
import industries.angelic.pastfootsteps.world.SurfaceResolver.Surface;

/** Past Footsteps supplies gait, contact points and the surface supporting each foot. */
public final class ScorchedTracks {

    private static final ResourceLocation BIRD = new ResourceLocation(
        "mobrewindmm:textures/particle/strix_footprint.png");
    private static final ResourceLocation PLAYER = new ResourceLocation(
        "mobrewindmm:textures/particle/player_footprint.png");
    private final ArrayDeque<Track> tracks = new ArrayDeque<>();
    private World world;

    public static void register() {
        ScorchedTracks marks = new ScorchedTracks();
        try {
            // The released PF API only observes contacts. Newer builds also let us replace the shoe decal.
            ContactEvents.class.getMethod("replaceFootprint", Predicate.class)
                .invoke(null, (Predicate<ResolvedContact>) marks::contact);
        } catch (NoSuchMethodException old) {
            ContactEvents.listen(marks::contact);
        } catch (ReflectiveOperationException error) {
            MobRewindMM.LOG.warn("Cannot register scorched footprints", error);
            return;
        }
        MinecraftForge.EVENT_BUS.register(marks);
        FMLCommonHandler.instance()
            .bus()
            .register(marks);
    }

    private static boolean enabled() {
        return Config.enabled && FootprintSettings.enabled && FootprintSettings.maximum > 0;
    }

    private boolean contact(ResolvedContact step) {
        boolean player = step.actor instanceof EntityPlayer;
        if (player ? !step.actor.isPotionActive(MMConfig.blessingPotionId)
            : !(step.actor instanceof Umvuthana bird) || bird.boss()) return false;
        Surface s = step.surface;
        ContactKind kind = step.contact.kind;
        if (!enabled() || !s.grounded
            || s.supportEntity != null
            || step.actor.isInWater()
            || step.actor.isInvisible()
            || !step.actor.isEntityAlive()
            || kind.isJump()
            || kind.isLanding()
            || kind == ContactKind.SWIM
            || kind == ContactKind.CLIMB
            || kind == ContactKind.STAND
            || kind == ContactKind.SHUFFLE) return false;
        if (world != step.actor.worldObj) {
            tracks.clear();
            world = step.actor.worldObj;
        }
        if (!world.blockExists(s.x, s.y, s.z) || !Double.isFinite(s.decalY)) return false;
        if (!DecalGeometry.select(
            step.actor.getUniqueID()
                .getLeastSignificantBits(),
            step.contact.sequence,
            FootprintSettings.density)) return true;
        // Central quarter of each padded sprite contains the print.
        double side = (player ? .25 : .5) * FootprintSettings.size;
        Vertex[] shape = DecalGeometry.clipped(
            s.contactX,
            s.contactZ,
            Math.toRadians(step.actor.renderYawOffset),
            side,
            side,
            s.minX,
            s.maxX,
            s.minZ,
            s.maxZ);
        if (shape.length < 3) return false;
        int life = player ? 100 : 200;
        if (step.rainExposed) life = Math.max(1, (int) (life * FootprintSettings.rainLifetime));
        else if (step.snowExposed) life = Math.max(1, (int) (life * FootprintSettings.snowLifetime));
        while (tracks.size() >= FootprintSettings.maximum) tracks.removeFirst();
        tracks.addLast(new Track(world, s, shape, player, life));
        return true;
    }

    private static final class Track {

        final int x, y, z, meta, life;
        final double cx, cy, cz;
        final Block block;
        final boolean player;
        final Vertex[] shape;
        int age;

        Track(World w, Surface s, Vertex[] shape, boolean player, int life) {
            x = s.x;
            y = s.y;
            z = s.z;
            cx = s.contactX;
            cy = s.decalY;
            cz = s.contactZ;
            block = w.getBlock(x, y, z);
            meta = w.getBlockMetadata(x, y, z);
            this.player = player;
            this.life = life;
            this.shape = shape;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!enabled() || world != mc.theWorld || world == null) {
            tracks.clear();
            world = null;
            return;
        }
        if (mc.isGamePaused()) return;
        for (Iterator<Track> it = tracks.iterator(); it.hasNext();) {
            Track p = it.next();
            if (++p.age >= p.life || tracks.size() > FootprintSettings.maximum
                || !world.blockExists(p.x, p.y, p.z)
                || world.getBlock(p.x, p.y, p.z) != p.block
                || world.getBlockMetadata(p.x, p.y, p.z) != p.meta) {
                it.remove();
            } else if (p.age < (p.player ? 60 : 80) && world.rand.nextFloat() < .3F) {
                double theta = world.rand.nextFloat() * Math.PI * 2, r = world.rand.nextFloat() * .2;
                world.spawnParticle(
                    "smoke",
                    p.cx + Math.cos(theta) * r,
                    p.cy + .05,
                    p.cz + Math.sin(theta) * r,
                    0,
                    0,
                    0);
            }
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (tracks.isEmpty() || world != mc.theWorld || !enabled()) return;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_POLYGON_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1, -1);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            draw(mc, false, event.partialTicks);
            draw(mc, true, event.partialTicks);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void draw(Minecraft mc, boolean player, float partial) {
        Tessellator t = Tessellator.instance;
        int range = FootprintSettings.distance;
        boolean started = false;
        for (Track p : tracks) {
            if (player != p.player) continue;
            double x = p.cx - RenderManager.renderPosX, y = p.cy - RenderManager.renderPosY,
                z = p.cz - RenderManager.renderPosZ;
            if (x * x + y * y + z * z > range * range) continue;
            if (!started) {
                mc.getTextureManager()
                    .bindTexture(player ? PLAYER : BIRD);
                t.startDrawing(GL11.GL_TRIANGLES);
                started = true;
            }
            float age = (p.age + partial) / p.life;
            float hot = Math.max(0, 1 - age / .3F);
            t.setColorRGBA_F(.05F + .945F * hot, .05F + .9F * hot, .05F + .05F * hot, .8F + .2F * hot);
            for (int i = 2; i < p.shape.length; i++) {
                vertex(t, p.shape[0], y);
                vertex(t, p.shape[i - 1], y);
                vertex(t, p.shape[i], y);
            }
        }
        if (started) t.draw();
    }

    private static void vertex(Tessellator t, Vertex v, double y) {
        t.addVertexWithUV(
            v.x - RenderManager.renderPosX,
            y + .005625,
            v.z - RenderManager.renderPosZ,
            .375 + .25 * v.u,
            .375 + .25 * v.v);
    }
}
