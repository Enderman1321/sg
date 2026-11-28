package pl.visualsy.plus.cosmetics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.Lines;

/** Shared maths for cosmetics: player-relative frames, flat shapes placed in 3D, line drawing. */
public final class Rig {
    private Rig() {}

    /** Player-relative frame. a = to the player's left, b = up, c = forward. */
    public static final class Frame {
        public final double ox, oy, oz;
        public final double lx, lz;   // left (horizontal)
        public final double fx, fz;   // forward (horizontal)
        public final double cp, sp;   // cos / sin of pitch (positive pitch = looking down)

        public Frame(double ox, double oy, double oz, float yawDeg, float pitchDeg) {
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            double y = Math.toRadians(yawDeg);
            lx = Math.cos(y);
            lz = Math.sin(y);
            fx = -Math.sin(y);
            fz = Math.cos(y);
            double p = Math.toRadians(pitchDeg);
            cp = Math.cos(p);
            sp = Math.sin(p);
        }

        public double x(double a, double b, double c) { return ox + lx * a + fx * sp * b + fx * cp * c; }

        public double y(double a, double b, double c) { return oy + cp * b - sp * c; }

        public double z(double a, double b, double c) { return oz + lz * a + fz * sp * b + fz * cp * c; }

        /** World direction of local "left", "up", "forward". */
        public double[] left() { return new double[]{lx, 0, lz}; }

        public double[] up() { return new double[]{fx * sp, cp, fz * sp}; }

        public double[] fwd() { return new double[]{fx * cp, -sp, fz * cp}; }
    }

    /** A flat 2D drawing surface placed in the world: point(x, y) = origin + X * x + Y * y. */
    public static final class Plane {
        final double ox, oy, oz, xx, xy, xz, yx, yy, yz;

        public Plane(double[] o, double[] x, double[] y) {
            ox = o[0]; oy = o[1]; oz = o[2];
            xx = x[0]; xy = x[1]; xz = x[2];
            yx = y[0]; yy = y[1]; yz = y[2];
        }

        double px(double x, double y) { return ox + xx * x + yx * y; }

        double py(double x, double y) { return oy + xy * x + yy * y; }

        double pz(double x, double y) { return oz + xz * x + yz * y; }
    }

    // ------------------------------------------------------------------ player checks

    public static float bodyYaw(AbstractClientPlayerEntity p, float td) {
        return MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
    }

    public static float headYaw(AbstractClientPlayerEntity p, float td) {
        return MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw);
    }

    /** Should a cosmetic be drawn on this player right now? */
    public static boolean canShow(MinecraftClient mc, AbstractClientPlayerEntity pl, boolean others) {
        boolean self = pl == mc.player;
        if (self && mc.options.getPerspective().isFirstPerson()) return false;
        if (!self && !others) return false;
        if (!self && mc.player != null && mc.player.distanceTo(pl) > 48) return false;
        if (!pl.isAlive() || pl.isInvisible() || pl.isSpectator()) return false;
        EntityPose pose = pl.getPose();
        return pose == EntityPose.STANDING || pose == EntityPose.CROUCHING;
    }

    public static boolean crouching(AbstractClientPlayerEntity pl) {
        return pl.getPose() == EntityPose.CROUCHING;
    }

    // ------------------------------------------------------------------ vector helpers

    public static double[] add(double[] a, double[] b) { return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }

    public static double[] mul(double[] a, double k) { return new double[]{a[0] * k, a[1] * k, a[2] * k}; }

    public static double[] norm(double[] a) {
        double l = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return l < 1.0E-9 ? a : new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    // ------------------------------------------------------------------ drawing

    public static void line2(VertexConsumer vc, MatrixStack.Entry e, Plane p,
                             double x1, double y1, double x2, double y2, int argb) {
        Lines.line(vc, e, p.px(x1, y1), p.py(x1, y1), p.pz(x1, y1), p.px(x2, y2), p.py(x2, y2), p.pz(x2, y2), argb);
    }

    /** Polyline from flat {x0,y0,x1,y1,...}. */
    public static void poly(VertexConsumer vc, MatrixStack.Entry e, Plane p, double[] pts, boolean closed, int argb) {
        int n = pts.length / 2;
        for (int i = 0; i < n; i++) {
            int j = i + 1;
            if (j == n) {
                if (!closed) break;
                j = 0;
            }
            line2(vc, e, p, pts[2 * i], pts[2 * i + 1], pts[2 * j], pts[2 * j + 1], argb);
        }
    }

    /** Closed outline + concentric shrunk copies, which reads as a filled shape. */
    public static void filled(VertexConsumer vc, MatrixStack.Entry e, Plane p, double[] pts, int argb, int layers) {
        poly(vc, e, p, pts, true, argb);
        int n = pts.length / 2;
        double cx = 0, cy = 0;
        for (int i = 0; i < n; i++) {
            cx += pts[2 * i];
            cy += pts[2 * i + 1];
        }
        cx /= n;
        cy /= n;
        double[] q = new double[pts.length];
        for (int k = 1; k <= layers; k++) {
            double s = 1.0 - k / (layers + 1.0);
            for (int i = 0; i < n; i++) {
                q[2 * i] = cx + (pts[2 * i] - cx) * s;
                q[2 * i + 1] = cy + (pts[2 * i + 1] - cy) * s;
            }
            poly(vc, e, p, q, true, Lines.alpha(argb, 0.55f - 0.4f * k / (layers + 1f)));
        }
    }

    /** Scaled copy of a polygon around its own centre (used for inner ear / glow). */
    public static double[] scaled(double[] pts, double s, double dx, double dy) {
        int n = pts.length / 2;
        double cx = 0, cy = 0;
        for (int i = 0; i < n; i++) {
            cx += pts[2 * i];
            cy += pts[2 * i + 1];
        }
        cx /= n;
        cy /= n;
        double[] q = new double[pts.length];
        for (int i = 0; i < n; i++) {
            q[2 * i] = cx + (pts[2 * i] - cx) * s + dx;
            q[2 * i + 1] = cy + (pts[2 * i + 1] - cy) * s + dy;
        }
        return q;
    }

    public static double[] translated(double[] pts, double dx, double dy) {
        double[] q = new double[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            q[i] = pts[i] + dx;
            q[i + 1] = pts[i + 1] + dy;
        }
        return q;
    }

    /** Leaf / feather outline growing along +y from (0,0). bend shifts the tip sideways (x). */
    public static double[] leaf(double len, double width, double bend, int steps) {
        double[] r = new double[(steps + 1) * 4];
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double w = width * Math.sin(Math.PI * (0.15 + 0.85 * t));
            double cx = bend * t * t, cy = len * t;
            r[2 * i] = cx - w;
            r[2 * i + 1] = cy;
            int k = 2 * (steps + 1) + 2 * (steps - i);
            r[k] = cx + w;
            r[k + 1] = cy;
        }
        return r;
    }

    /** Ellipse outline, rotated by rotDeg. */
    public static double[] ellipse(double cx, double cy, double rx, double ry, double rotDeg, int n) {
        double[] r = new double[n * 2];
        double rot = Math.toRadians(rotDeg), cr = Math.cos(rot), sr = Math.sin(rot);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double x = Math.cos(a) * rx, y = Math.sin(a) * ry;
            r[2 * i] = cx + x * cr - y * sr;
            r[2 * i + 1] = cy + x * sr + y * cr;
        }
        return r;
    }

    /** Leaf rotated so that it points along angleDeg (0 = +x, 90 = +y) and starts at (ox, oy). */
    public static double[] leafAt(double ox, double oy, double angleDeg, double len, double width, double bend, int steps) {
        double[] l = leaf(len, width, bend, steps);
        double a = Math.toRadians(angleDeg - 90.0), c = Math.cos(a), s = Math.sin(a);
        double[] r = new double[l.length];
        for (int i = 0; i < l.length; i += 2) {
            r[i] = ox + l[i] * c - l[i + 1] * s;
            r[i + 1] = oy + l[i] * s + l[i + 1] * c;
        }
        return r;
    }
}
