package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import com.google.common.io.ByteStreams;

import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;

/**
 * The pinned jar stores this model in a class instead of a geometry file. Read literal model data
 * once, without defining the class, linking modern Minecraft or executing any of its instructions.
 */
final class ModelRig {

    enum Source {

        GROTTOL("Grottol", 44, 42, 35),
        NAGA("Naga", 97, 93, 74),
        BALL("PoisonBall", 2, 0, 2);

        final String path;
        final int parts, links, boxes;

        Source(String name, int parts, int links, int boxes) {
            path = "com/bobmowzie/mowziesmobs/client/model/entity/Model" + name + ".class";
            this.parts = parts;
            this.links = links;
            this.boxes = boxes;
        }
    }

    private final Source source;
    private final Map<String, Clip> clips = new HashMap<>();
    private final Map<String, Bone> bones = new HashMap<>();
    private final List<Bone> all = new ArrayList<>();

    Clip clip(String name) {
        Clip result = clips.get(name);
        if (result == null) throw new IllegalStateException("Missing " + source + " animation " + name);
        return result;
    }

    ModelRig(ModelBase model, Source source) {
        this.source = source;
        try (InputStream input = DepEnsurerAPI.open(MobRewindMM.MODID, "mm182", source.path)) {
            if (input == null) throw new IOException("Missing " + source.path);
            byte[] data = ByteStreams.toByteArray(input);
            // Forge's ASM 5 rejects Java 17's header. This model uses only Java 8 constant pool tags.
            data[7] = Opcodes.V1_8;
            ClassNode node = new ClassNode();
            new ClassReader(data).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (MethodNode method : node.methods) {
                if ("<init>".equals(method.name)) readBones(model, method);
                if ("animate".equals(method.name) && (method.access & Opcodes.ACC_BRIDGE) == 0) readClips(method);
            }
            if (bones.size() != source.parts
                || source == Source.GROTTOL
                    && (clip("IDLE").end != 47 || clip("DIE").end != 53 || clip("BURROW").end != 60)
                || source == Source.NAGA && clips.size() != 9)
                throw new IllegalStateException("Unexpected skeleton or animation lengths for " + source);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + source + " model data from Mowzie's Mobs 1.8.2", e);
        }
    }

    Bone bone(String name) {
        Bone part = bones.get(name);
        if (part == null) throw new IllegalStateException("Unknown model bone " + name);
        return part;
    }

    void reset() {
        for (int i = 0; i < all.size(); i++) all.get(i)
            .reset();
    }

    private void readBones(ModelBase model, MethodNode method) {
        int links = 0, boxes = 0;
        for (AbstractInsnNode op : method.instructions.toArray()) {
            if (op.getOpcode() == Opcodes.PUTFIELD) {
                FieldInsnNode field = (FieldInsnNode) op;
                if (field.desc.startsWith("L") && field.desc.endsWith("/AdvancedModelRenderer;")) {
                    AbstractInsnNode constructor = op.getPrevious();
                    Bone part = new Bone(model, (int) number(constructor, 2), (int) number(constructor, 1));
                    bones.put(field.name, part);
                    all.add(part);
                } else if ("mirror".equals(field.name)) {
                    bone(field(op, 2)).mirror = number(op, 1) != 0;
                }
            }
            if (!(op instanceof MethodInsnNode)) continue;
            switch (((MethodInsnNode) op).name) {
                case "setRotationPoint" -> bone(field(op, 4))
                    .setRotationPoint(number(op, 3), number(op, 2), number(op, 1));
                case "setRotateAngle" -> {
                    Bone part = bone(field(op, 4));
                    part.rx = number(op, 3);
                    part.ry = number(op, 2);
                    part.rz = number(op, 1);
                }
                case "addBox" -> {
                    int offset = ((MethodInsnNode) op).desc.endsWith("Z)V") ? 1 : 0;
                    int w = (int) number(op, 4 + offset), h = (int) number(op, 3 + offset),
                        d = (int) number(op, 2 + offset);
                    if (w + h + d > 0) {
                        Bone part = bone(field(op, 8 + offset));
                        if (offset == 1) part.mirror = number(op, 1) != 0;
                        part.addBox(
                            number(op, 7 + offset),
                            number(op, 6 + offset),
                            number(op, 5 + offset),
                            w,
                            h,
                            d,
                            number(op, 1 + offset));
                        boxes++;
                    }
                }
                case "addChild" -> {
                    Bone parent = bone(field(op, 3)), child = bone(field(op, 1));
                    child.parent = parent;
                    parent.addChild(child);
                    links++;
                }
            }
        }
        if (links != source.links || boxes != source.boxes) throw new IllegalStateException(
            "Incomplete geometry: " + source + " has " + links + " links and " + boxes + " boxes");
        for (Bone part : all) {
            part.x = part.rotationPointX;
            part.y = part.rotationPointY;
            part.z = part.rotationPointZ;
        }
    }

    private void readClips(MethodNode method) {
        Clip clip = null;
        List<Offset> pose = null;
        for (AbstractInsnNode op : method.instructions.toArray()) {
            if (!(op instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) op;
            if (!call.owner.endsWith("/MMModelAnimator")) continue;
            switch (call.name) {
                case "setAnimation" -> {
                    String name = field(op, 1);
                    clip = new Clip();
                    clips.put(name.replace("_ANIMATION", ""), clip);
                }
                case "startKeyframe", "resetKeyframe" -> {
                    pose = new ArrayList<>();
                    clip.add(duration(op), pose);
                }
                case "setStaticKeyframe" -> clip.add(duration(op), pose);
                case "rotate", "move" -> pose.add(
                    new Offset(
                        bone(field(op, 4)),
                        "move".equals(call.name),
                        number(op, 3),
                        number(op, 2),
                        number(op, 1)));
            }
        }
    }

    // The first turn of the swoop stores its length in a local, unlike the other frames.
    private static int duration(AbstractInsnNode op) {
        if (op.getPrevious()
            .getOpcode() != Opcodes.ILOAD) return (int) number(op, 1);
        int slot = ((VarInsnNode) op.getPrevious()).var;
        for (AbstractInsnNode p = op.getPrevious(); p != null; p = p.getPrevious())
            if (p.getOpcode() == Opcodes.ISTORE && ((VarInsnNode) p).var == slot) return (int) number(p, 1);
        throw new IllegalStateException("Missing animation duration");
    }

    // Operands are literal pushes immediately before a field write or a model builder call.
    private static AbstractInsnNode before(AbstractInsnNode op, int count) {
        while (count-- > 0) op = op.getPrevious();
        return op;
    }

    private static String field(AbstractInsnNode op, int index) {
        return ((FieldInsnNode) before(op, index)).name;
    }

    private static float number(AbstractInsnNode op, int index) {
        AbstractInsnNode arg = before(op, index);
        if (arg instanceof LdcInsnNode) return ((Number) ((LdcInsnNode) arg).cst).floatValue();
        if (arg instanceof IntInsnNode) return ((IntInsnNode) arg).operand;
        int code = arg.getOpcode();
        if (code >= Opcodes.FCONST_0 && code <= Opcodes.FCONST_2) return code - Opcodes.FCONST_0;
        if (code >= Opcodes.ICONST_M1 && code <= Opcodes.ICONST_5) return code - Opcodes.ICONST_0;
        throw new IllegalStateException("Expected a model constant at opcode " + code);
    }

    static final class Bone extends ModelRenderer {

        float x, y, z, rx, ry, rz;
        Bone parent;
        float sx = 1, sy = 1, sz = 1;
        boolean scaleChildren;

        void stretch(float a, float b, float c) {
            sx = a;
            sy = b;
            sz = c;
        }

        @Override
        public void render(float unit) {
            if (isHidden || !showModel) return;
            if (sx == 1 && sy == 1 && sz == 1) {
                super.render(unit);
                return;
            }
            // Scale in bone space. The chest and throat inflate without moving their children.
            GL11.glPushMatrix();
            float ax = rotateAngleX, ay = rotateAngleY, az = rotateAngleZ;
            float px = rotationPointX, py = rotationPointY, pz = rotationPointZ;
            List<ModelRenderer> children = childModels;
            try {
                postRender(unit);
                rotationPointX = rotationPointY = rotationPointZ = rotateAngleX = rotateAngleY = rotateAngleZ = 0;
                if (!scaleChildren) childModels = null;
                GL11.glPushMatrix();
                try {
                    GL11.glScalef(sx, sy, sz);
                    super.render(unit);
                } finally {
                    GL11.glPopMatrix();
                }
                if (!scaleChildren && children != null) for (ModelRenderer child : children) child.render(unit);
            } finally {
                childModels = children;
                setRotationPoint(px, py, pz);
                rotateAngleX = ax;
                rotateAngleY = ay;
                rotateAngleZ = az;
                GL11.glPopMatrix();
            }
        }

        Bone(ModelBase model, int u, int v) {
            super(model, u, v);
        }

        void reset() {
            stretch(1, 1, 1);
            scaleChildren = false;
            setRotationPoint(x, y, z);
            rotateAngleX = rx;
            rotateAngleY = ry;
            rotateAngleZ = rz;
        }
    }

    private static final class Offset {

        final Bone part;
        final boolean move;
        final float x, y, z;

        Offset(Bone part, boolean move, float x, float y, float z) {
            this.part = part;
            this.move = move;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        void apply(float weight) {
            if (move) {
                part.rotationPointX += weight * x;
                part.rotationPointY += weight * y;
                part.rotationPointZ += weight * z;
            } else {
                part.rotateAngleX += weight * x;
                part.rotateAngleY += weight * y;
                part.rotateAngleZ += weight * z;
            }
        }
    }

    private static final class Frame {

        final int end;
        final List<Offset> pose;

        Frame(int end, List<Offset> pose) {
            this.end = end;
            this.pose = pose;
        }

        void apply(float weight) {
            for (int i = 0; i < pose.size(); i++) pose.get(i)
                .apply(weight);
        }
    }

    static final class Clip {

        private final List<Frame> frames = new ArrayList<>();
        private int end;

        void add(int duration, List<Offset> pose) {
            end += duration;
            frames.add(new Frame(end, pose));
        }

        void apply(float tick) {
            Frame previous = null;
            for (int i = 0; i < frames.size(); i++) {
                Frame next = frames.get(i);
                if (tick < next.end) {
                    if (previous != null && previous.pose == next.pose) next.apply(1);
                    else {
                        int start = previous == null ? 0 : previous.end;
                        float progress = (tick - start) / (next.end - start);
                        float weight = MathHelper.sin((float) (progress * Math.PI / 2));
                        if (previous != null) previous.apply(1 - weight);
                        next.apply(weight);
                    }
                    return;
                }
                previous = next;
            }
            if (previous != null && tick == end) previous.apply(1);
        }
    }
}
