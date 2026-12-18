package industries.angelic.mobrewindmm.client;

import net.minecraft.client.renderer.Tessellator;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Umvuthi's four translucent shells and solid center. Shared by both render paths. */
final class SunMesh {

    private static final Vector3f[] POINTS = new Vector3f[12];
    private static final int[] TRIANGLES = new int[60];

    static {
        // Three perpendicular 2 by 4 rectangles. Wind the twenty faces outwards.
        for (int i = 0; i < POINTS.length; i++) {
            int axis = i / 4;
            POINTS[i] = new Vector3f().setComponent(axis, (i & 1) == 0 ? -1 : 1)
                .setComponent((axis + 1) % 3, (i & 2) == 0 ? -2 : 2);
        }
        int n = 0;
        for (int i = 0; i < 12; i++) for (int j = 0; j < i; j++) for (int k = 0; k < j; k++) {
            Vector3f a = POINTS[i], b = POINTS[j], c = POINTS[k];
            if (a.distanceSquared(b) > 6 || a.distanceSquared(c) > 6 || b.distanceSquared(c) > 6) continue;
            boolean reverse = a.dot(b.cross(c, new Vector3f())) < 0;
            TRIANGLES[n++] = i;
            TRIANGLES[n++] = reverse ? k : j;
            TRIANGLES[n++] = reverse ? j : k;
        }
    }

    private final Vector3f[] vertices = new Vector3f[12];
    private final Vector3f normal = new Vector3f();
    private final int[] outline = new int[12];

    SunMesh() {
        for (int i = 0; i < vertices.length; i++) vertices[i] = new Vector3f();
    }

    private static float pulse(float wave, float factor) {
        return (.9F + .07F * wave) * factor;
    }

    static float outerRadius(float wave, float factor) {
        return .12F * (1 + 3 * pulse(wave, factor));
    }

    // A null matrix leaves the vertices in bone space for the fixed-function preview.
    void emit(Tessellator t, Matrix4f matrix, float wave, float factor) {
        float pulse = pulse(wave, factor);
        for (int layer = 0; layer < 5; layer++) {
            boolean core = layer == 4;
            float radius = .06F * (core ? 1.2F * factor : 1 + layer * pulse);
            float offset = core ? radius : .06F;
            for (int i = 0; i < vertices.length; i++) {
                Vector3f v = vertices[i].set(POINTS[i])
                    .mul(radius)
                    .add(.06F - offset, -offset, -offset);
                if (matrix != null) matrix.transformPosition(v);
            }
            if (matrix == null) t.setColorRGBA_F(1, 1, core ? 1 : .4F, core ? 1 : .2F);
            else findOutline();
            for (int i = 0; i < TRIANGLES.length; i += 3) {
                int a = TRIANGLES[i], b = TRIANGLES[i + 1], c = TRIANGLES[i + 2];
                if (matrix == null) {
                    for (int j = i; j < i + 3; j++) {
                        Vector3f v = vertices[TRIANGLES[j]];
                        t.addVertexWithUV(v.x, v.y, v.z, 0, .5);
                    }
                } else {
                    // Each channel interpolates from zero at one silhouette edge to one opposite it.
                    // Shared interior edges stay fully covered to avoid seams between triangles.
                    int r = (outline[b] & 1 << c) == 0 ? 255 : 0;
                    int g = (outline[c] & 1 << a) == 0 ? 255 : 0;
                    int blue = (outline[a] & 1 << b) == 0 ? 255 : 0;
                    int alpha = core ? 255 : 51;
                    vertex(t, vertices[a], 255, g, blue, alpha);
                    vertex(t, vertices[b], r, 255, blue, alpha);
                    vertex(t, vertices[c], r, g, 255, alpha);
                }
            }
        }
    }

    private void findOutline() {
        java.util.Arrays.fill(outline, 0);
        // An edge belongs to the silhouette when exactly one adjacent face points at the camera.
        for (int i = 0; i < TRIANGLES.length; i += 3) {
            int a = TRIANGLES[i], b = TRIANGLES[i + 1], c = TRIANGLES[i + 2];
            if (vertices[a].dot(vertices[b].cross(vertices[c], normal)) >= 0) continue;
            outline[a] ^= (1 << b) | (1 << c);
            outline[b] ^= (1 << a) | (1 << c);
            outline[c] ^= (1 << a) | (1 << b);
        }
    }

    private static void vertex(Tessellator t, Vector3f v, int r, int g, int b, int alpha) {
        t.setColorRGBA(r, g, b, alpha);
        t.addVertexWithUV(v.x, v.y, v.z, -2, -2);
    }
}
