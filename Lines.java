package pl.visualsy.plus.core;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.util.math.Vec3d;
import java.util.function.BiConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

/** Tiny helpers for drawing world-space lines with RenderLayer.getLines(). */
public final class Lines {
    private Lines() {}

    /** Sets up camera-relative line drawing and runs body(vertexConsumer, matrixEntry). */
    public static void with(WorldRenderContext ctx, BiConsumer<VertexConsumer, MatrixStack.Entry> body) {
        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;
        Vec3d cp = ctx.camera().getPos();
        ms.push();
        ms.translate(-cp.x, -cp.y, -cp.z);
        body.accept(vcp.getBuffer(RenderLayer.getLines()), ms.peek());
        ms.pop();
    }

    public static void line(VertexConsumer vc, MatrixStack.Entry e,
                            double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
        float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
        float l = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1.0E-6f) return;
        dx /= l;
        dy /= l;
        dz /= l;
        vc.vertex(e, (float) x1, (float) y1, (float) z1).color(argb).normal(e, dx, dy, dz);
        vc.vertex(e, (float) x2, (float) y2, (float) z2).color(argb).normal(e, dx, dy, dz);
    }

    public static void box(VertexConsumer vc, MatrixStack.Entry e, Box b, int argb) {
        double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
        line(vc, e, x1, y1, z1, x2, y1, z1, argb);
        line(vc, e, x2, y1, z1, x2, y1, z2, argb);
        line(vc, e, x2, y1, z2, x1, y1, z2, argb);
        line(vc, e, x1, y1, z2, x1, y1, z1, argb);
        line(vc, e, x1, y2, z1, x2, y2, z1, argb);
        line(vc, e, x2, y2, z1, x2, y2, z2, argb);
        line(vc, e, x2, y2, z2, x1, y2, z2, argb);
        line(vc, e, x1, y2, z2, x1, y2, z1, argb);
        line(vc, e, x1, y1, z1, x1, y2, z1, argb);
        line(vc, e, x2, y1, z1, x2, y2, z1, argb);
        line(vc, e, x2, y1, z2, x2, y2, z2, argb);
        line(vc, e, x1, y1, z2, x1, y2, z2, argb);
    }

    /** Ring in the XZ plane. gapStart/gapLen (radians) leave a hole; gapLen = 0 gives a closed ring. */
    public static void ring(VertexConsumer vc, MatrixStack.Entry e, double cx, double cy, double cz,
                            double r, int segments, int argb, double gapStart, double gapLen) {
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;
            if (gapLen > 0) {
                double d = ((a1 - gapStart) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                if (d < gapLen) continue;
            }
            line(vc, e, cx + Math.cos(a1) * r, cy, cz + Math.sin(a1) * r,
                    cx + Math.cos(a2) * r, cy, cz + Math.sin(a2) * r, argb);
        }
    }

    /** Ring made of `dashes` arcs (each covering `fill` of its slot), rotated by `offset` radians. */
    public static void dashed(VertexConsumer vc, MatrixStack.Entry e, double cx, double cy, double cz,
                              double r, int dashes, double fill, double offset, int argb) {
        double step = Math.PI * 2 / dashes;
        double len = step * fill;
        int segs = Math.max(2, (int) (fill * 8));
        for (int d = 0; d < dashes; d++) {
            double a0 = offset + d * step;
            for (int i = 0; i < segs; i++) {
                double t1 = a0 + len * i / segs, t2 = a0 + len * (i + 1) / segs;
                line(vc, e, cx + Math.cos(t1) * r, cy, cz + Math.sin(t1) * r,
                        cx + Math.cos(t2) * r, cy, cz + Math.sin(t2) * r, argb);
            }
        }
    }

    /** Multiplies the alpha of an ARGB colour by f. */
    public static int alpha(int argb, float f) {
        int a = (int) (((argb >>> 24) & 255) * MathHelper.clamp(f, 0f, 1f));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Arc that starts at angle `head` and trails `length` radians behind it, fading out like a comet tail. */
    public static void comet(VertexConsumer vc, MatrixStack.Entry e, double cx, double cy, double cz,
                             double r, double head, double length, int segments, int argb) {
        for (int i = 0; i < segments; i++) {
            double t1 = i / (double) segments, t2 = (i + 1) / (double) segments;
            double a1 = head - length * t1, a2 = head - length * t2;
            float f = (float) (1.0 - t1);
            int col = alpha(argb, f * f);
            line(vc, e, cx + Math.cos(a1) * r, cy, cz + Math.sin(a1) * r,
                    cx + Math.cos(a2) * r, cy, cz + Math.sin(a2) * r, col);
        }
    }

    /** Closed ring with a soft halo: the main ring plus two faint rings just outside and inside it. */
    public static void glowRing(VertexConsumer vc, MatrixStack.Entry e, double cx, double cy, double cz,
                                double r, int segments, int argb) {
        ring(vc, e, cx, cy, cz, r, segments, argb, 0, 0);
        ring(vc, e, cx, cy, cz, r + 0.03, segments, alpha(argb, 0.35f), 0, 0);
        ring(vc, e, cx, cy, cz, Math.max(0.05, r - 0.03), segments, alpha(argb, 0.35f), 0, 0);
        ring(vc, e, cx, cy, cz, r + 0.06, segments, alpha(argb, 0.15f), 0, 0);
    }
}
