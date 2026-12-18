package industries.angelic.mobrewindmm.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;

/** Salamander picks the camera-facing side of flat cubes. Some feathers have ink on just one side. */
final class FeatherPlanes {

    static void complete(BakedGeoModel model, ResourceLocation skin) throws IOException {
        try (InputStream stream = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(skin)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(stream);
            if (image == null) throw new IOException("Invalid skin " + skin);
            for (var bone : model.boneLookup()
                .values()) {
                if (bone instanceof CuboidGeoBone cuboid) {
                    for (GeoCube cube : cuboid.cubes()) complete(cube, image);
                }
            }
        }
    }

    private static void complete(GeoCube cube, BufferedImage image) {
        var size = cube.size();
        if (size.x() != 0 && size.y() != 0 && size.z() != 0) return;
        GeoQuad[] faces = cube.quads();
        GeoQuad front = null;
        int back = -1;
        for (int i = 0; i < faces.length; ++i) {
            if (faces[i] == null) {
                if (back < 0) back = i;
            } else if (!painted(faces[i], image)) back = i;
            else if (front != null) return; // Preserve separately painted backs.
            else front = faces[i];
        }
        if (front == null || back < 0) return;
        GeoVertex[] v = front.vertices();
        faces[back] = new GeoQuad(
            new GeoVertex[] { v[3], v[2], v[1], v[0] },
            -front.normalX(),
            -front.normalY(),
            -front.normalZ(),
            front.direction()
                .getOpposite());
    }

    private static boolean painted(GeoQuad face, BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        int left = Integer.MAX_VALUE, top = Integer.MAX_VALUE, right = Integer.MIN_VALUE, bottom = Integer.MIN_VALUE;
        for (GeoVertex v : face.vertices()) {
            int x = Math.round(v.texU() * w), y = Math.round(v.texV() * h);
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        for (int y = top; y < bottom; y++) for (int x = left; x < right; x++)
            if ((image.getRGB(Math.floorMod(x, w), Math.floorMod(y, h)) >>> 24) != 0) return true;
        return false;
    }
}
