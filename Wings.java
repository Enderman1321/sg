package pl.visualsy.plus.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.ArrayList;
import java.util.List;

/** Line-art wings on your back (Angel, Bat, Butterfly, Fairy). */
public class Wings extends Module {
    private final Setting style = mode("style", "Style", 0, "Angel", "Bat", "Butterfly", "Fairy");
    private final Setting scale = num("scale", "Size", 1.0, 0.4, 2.2, 0.05);
    private final Setting spread = num("spread", "Spread angle", 30, 0, 80, 1);
    private final Setting flap = mode("flap", "Flapping", 1, "Off", "Subtle (flap in air)", "Always");
    private final Setting gradient = bool("gradient", "Colour gradient", true);
    private final Setting glow = bool("glow", "Glow", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 190, 55);

    /** One drawn part of a wing: points + how it is painted. */
    private record Part(double[] pts, boolean closed, boolean fill, float alpha, double shift) {}

    private final List<Part> cache = new ArrayList<>();
    private int cachedStyle = -1;

    public Wings() {
        super("wings", "Wings", "Angel, bat, butterfly or fairy wings on your back (third person).", Category.COSMETICS);
    }

    // ------------------------------------------------------------------ shapes (left wing, x = outwards, y = up)

    private void build(int st) {
        cache.clear();
        switch (st) {
            case 0 -> angel();
            case 1 -> bat();
            case 2 -> butterfly();
            default -> fairy();
        }
        cachedStyle = st;
    }

    private void add(double[] pts, boolean closed, boolean fill, float alpha, double shift) {
        cache.add(new Part(pts, closed, fill, alpha, shift));
    }

    private void angel() {
        final int n = 7;
        double[] lead = new double[2 * 9];
        for (int i = 0; i < 9; i++) { // leading edge: bezier from the shoulder up and out
            double t = i / 8.0, u = 1 - t;
            lead[2 * i] = u * u * 0.02 + 2 * u * t * 0.38 + t * t * 1.05;
            lead[2 * i + 1] = u * u * 0.05 + 2 * u * t * 0.98 + t * t * 0.62;
        }
        add(lead, false, false, 1f, 0);
        for (int layer = 0; layer < 2; layer++) {
            for (int k = 0; k < n; k++) {
                double t = k / (double) (n - 1);
                double rx = (1 - t) * (1 - t) * 0.02 + 2 * (1 - t) * t * 0.38 + t * t * 1.05;
                double ry = (1 - t) * (1 - t) * 0.05 + 2 * (1 - t) * t * 0.98 + t * t * 0.62;
                double ang = -98 + 92 * Math.pow(t, 0.85);
                double len = 0.45 + 0.55 * Math.sin(Math.PI * (0.12 + 0.8 * t));
                if (layer == 1) len *= 0.5; // covert feathers
                double[] f = Rig.leafAt(rx, ry, ang, len, layer == 0 ? 0.075 : 0.06, (t - 0.5) * 0.06, 6);
                add(f, true, layer == 0, layer == 0 ? 1f : 0.7f, t * 70);
                if (layer == 0) { // quill
                    add(new double[]{rx, ry, rx + Math.cos(Math.toRadians(ang)) * len, ry + Math.sin(Math.toRadians(ang)) * len},
                            false, false, 0.55f, t * 70);
                }
            }
        }
    }

    private void bat() {
        double[] wrist = {0.85, 0.9};
        double[][] tips = {{1.55, 0.78}, {1.45, 0.22}, {1.08, -0.22}, {0.6, -0.52}};
        double[] body = {0.05, -0.45};
        add(new double[]{0, 0, 0.45, 0.5, wrist[0], wrist[1]}, false, false, 1f, 0); // arm
        List<Double> outline = new ArrayList<>();
        outline.add(wrist[0]);
        outline.add(wrist[1]);
        double[] prev = wrist;
        for (int i = 0; i < tips.length + 1; i++) {
            double[] to = i < tips.length ? tips[i] : body;
            if (i > 0) { // scalloped membrane: sag towards the shoulder between two finger tips
                double mx = (prev[0] + to[0]) / 2 - 0.12, my = (prev[1] + to[1]) / 2 + 0.0;
                for (int k = 1; k <= 4; k++) {
                    double t = k / 5.0, u = 1 - t;
                    outline.add(u * u * prev[0] + 2 * u * t * mx + t * t * to[0]);
                    outline.add(u * u * prev[1] + 2 * u * t * my + t * t * to[1]);
                }
            }
            outline.add(to[0]);
            outline.add(to[1]);
            prev = to;
        }
        double[] o = new double[outline.size()];
        for (int i = 0; i < o.length; i++) o[i] = outline.get(i);
        add(o, true, true, 1f, 0);
        for (int i = 0; i < tips.length; i++) { // finger bones
            add(new double[]{wrist[0], wrist[1], tips[i][0], tips[i][1]}, false, false, 0.9f, i * 18.0);
        }
        add(new double[]{0, 0, body[0], body[1]}, false, false, 0.8f, 0);
    }

    private void butterfly() {
        double[] up = Rig.ellipse(0.62, 0.45, 0.66, 0.5, 22, 28);
        double[] low = Rig.ellipse(0.42, -0.34, 0.42, 0.34, -28, 24);
        add(up, true, true, 1f, 0);
        add(low, true, true, 1f, 40);
        add(Rig.ellipse(0.7, 0.5, 0.2, 0.15, 22, 12), true, false, 0.9f, 130); // eye spots
        add(Rig.ellipse(0.46, -0.34, 0.12, 0.1, -28, 10), true, false, 0.9f, 130);
        for (int i = 0; i < 5; i++) { // veins
            double a = Math.toRadians(8 + i * 17);
            add(new double[]{0, 0, Math.cos(a) * 1.15 + 0.1, Math.sin(a) * 0.95 + 0.1}, false, false, 0.45f, i * 12.0);
        }
        add(new double[]{0, 0, 0.7, -0.5}, false, false, 0.45f, 30);
    }

    private void fairy() {
        add(Rig.leafAt(0.0, 0.0, 58, 1.05, 0.22, 0.12, 10), true, true, 1f, 0);
        add(Rig.leafAt(0.0, 0.0, 58, 1.0, 0.0, 0.0, 1), false, false, 0.5f, 0);
        add(Rig.leafAt(0.0, 0.0, -32, 0.7, 0.15, -0.1, 10), true, true, 1f, 50);
        add(new double[]{0, 0, 0.55, 0.88}, false, false, 0.45f, 20);
        add(new double[]{0, 0, 0.5, -0.36}, false, false, 0.45f, 60);
        add(Rig.leafAt(0.0, 0.0, 30, 0.8, 0.1, 0.05, 8), true, false, 0.6f, 25);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        if (cachedStyle != style.mode) build(style.mode);
        final long t = System.currentTimeMillis();
        Lines.with(ctx, (vc, e) -> {
            for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
                if (!Rig.canShow(mc, pl, others.b)) continue;
                Vec3d p = pl.getLerpedPos(td);
                boolean crouch = Rig.crouching(pl);
                boolean air = !pl.isOnGround();
                double h = pl.getHeight();
                Rig.Frame f = new Rig.Frame(p.x, p.y, p.z, Rig.bodyYaw(pl, td), 0f);
                double rootY = h - 0.5, rootC = crouch ? 0.04 : -0.13;

                double amp = 0, spd = 0;
                if (flap.mode == 2) { amp = air ? 26 : 12; spd = air ? 0.018 : 0.006; }
                else if (flap.mode == 1) { amp = air ? 26 : 3; spd = air ? 0.018 : 0.0025; }
                double beta = Math.toRadians(spread.n + (crouch ? -12 : 0) + Math.sin(t * spd) * amp);
                double tau = Math.toRadians(crouch ? 28 : 12); // wings lean back a little

                for (int side = -1; side <= 1; side += 2) {
                    double[] left = f.left();
                    double[] back = {-f.fx, 0, -f.fz};
                    double[] outDir = Rig.add(Rig.mul(left, side * Math.cos(beta)), Rig.mul(back, Math.sin(beta)));
                    double[] upDir = Rig.norm(Rig.add(new double[]{0, Math.cos(tau), 0}, Rig.mul(back, Math.sin(tau))));
                    double[] origin = {f.x(side * 0.07, rootY, rootC), f.y(side * 0.07, rootY, rootC), f.z(side * 0.07, rootY, rootC)};
                    outDir = Rig.mul(outDir, scale.n);
                    upDir = Rig.mul(upDir, scale.n);
                    Rig.Plane pl2 = new Rig.Plane(origin, outDir, upDir);
                    for (Part part : cache) {
                        int col = gradient.b ? color.argbShift(255, part.shift()) : color.argb(255);
                        col = Lines.alpha(col, part.alpha());
                        if (part.fill()) Rig.filled(vc, e, pl2, part.pts(), col, 2);
                        else Rig.poly(vc, e, pl2, part.pts(), part.closed(), col);
                        if (glow.b && part.fill()) {
                            Rig.poly(vc, e, pl2, Rig.scaled(part.pts(), 1.06, 0, 0), true, Lines.alpha(col, 0.22f));
                        }
                    }
                }
            }
        });
    }
}
