package pl.visualsy.plus.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Ears / horns on your head: cat, rabbit, fox, bear, mouse, elf, devil. */
public class Ears extends Module {
    private final Setting style = mode("style", "Style", 0, "Cat", "Rabbit", "Fox", "Bear", "Mouse", "Elf", "Devil horns");
    private final Setting scale = num("scale", "Size", 1.0, 0.5, 2.0, 0.05);
    private final Setting tilt = num("tilt", "Tilt outwards", 12, -20, 45, 1);
    private final Setting droop = num("droop", "Droop (rabbit)", 0.0, 0.0, 1.0, 0.05);
    private final Setting twitch = bool("twitch", "Twitch", true);
    private final Setting physics = bool("physics", "Move with jumps", true);
    private final Setting inner = bool("inner", "Inner ear colour", true);
    private final Setting glow = bool("glow", "Glow", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 25, 70);
    private final ColorSet innerColor = color("inner", "Inner", 335, 45);

    public Ears() {
        super("ears", "Ears", "Cat, rabbit, fox, bear, mouse, elf ears or devil horns on your head.", Category.COSMETICS);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        final long t = System.currentTimeMillis();
        final int st = style.mode;
        Lines.with(ctx, (vc, e) -> {
            for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
                if (!Rig.canShow(mc, pl, others.b)) continue;
                Vec3d p = pl.getLerpedPos(td);
                double neckY = pl.getHeight() - 0.40; // pivot of the head
                Rig.Frame f = new Rig.Frame(p.x, p.y + neckY, p.z, Rig.headYaw(pl, td), pl.getPitch(td));

                double vy = physics.b ? MathHelper.clamp((pl.getY() - pl.prevY) * 55.0, -25.0, 30.0) : 0.0;

                // root position on the head (a = side, b = height above the neck, c = forward) + outwards shift
                double ra, rb, rc;
                switch (st) {
                    case 1 -> { ra = 0.10; rb = 0.47; rc = -0.03; }
                    case 3 -> { ra = 0.20; rb = 0.45; rc = 0.0; }
                    case 4 -> { ra = 0.20; rb = 0.43; rc = 0.0; }
                    case 5 -> { ra = 0.235; rb = 0.30; rc = 0.0; }
                    case 6 -> { ra = 0.13; rb = 0.47; rc = 0.05; }
                    default -> { ra = 0.17; rb = 0.47; rc = -0.01; }
                }

                for (int side = -1; side <= 1; side += 2) {
                    double tw = 0;
                    if (twitch.b) {
                        double w = Math.sin(t * 0.0011 + (side > 0 ? 1.7 : 0.0));
                        tw = Math.pow(Math.max(0.0, w), 14) * Math.sin(t * 0.05) * 9.0;
                    }
                    double tiltDeg = tilt.n + tw - vy * 0.5;
                    if (st == 5) tiltDeg = 80 + tw; // elf: points sideways
                    if (st == 6) tiltDeg = 10 + tilt.n * 0.4;
                    double leanDeg = (st == 1 ? 8 + Math.sin(t * 0.0021) * 2 : st == 5 ? -12 : 0) - (physics.b ? vy * 0.4 : 0);
                    double tr = Math.toRadians(tiltDeg), lr = Math.toRadians(leanDeg);

                    double[] L = Rig.mul(f.left(), side);
                    double[] U = f.up(), F = f.fwd();
                    double[] x1 = Rig.add(Rig.mul(L, Math.cos(tr)), Rig.mul(U, -Math.sin(tr)));
                    double[] y1 = Rig.add(Rig.mul(U, Math.cos(tr)), Rig.mul(L, Math.sin(tr)));
                    double[] y2 = Rig.add(Rig.mul(y1, Math.cos(lr)), Rig.mul(F, Math.sin(lr)));
                    double[] o = {f.x(side * ra, rb, rc), f.y(side * ra, rb, rc), f.z(side * ra, rb, rc)};
                    Rig.Plane plane = new Rig.Plane(o, Rig.mul(x1, scale.n), Rig.mul(y2, scale.n));

                    double[] outer, in;
                    switch (st) {
                        case 1 -> {
                            outer = Rig.leaf(0.56, 0.075, 0.05 + droop.n * 0.4, 12);
                            in = Rig.leaf(0.44, 0.04, 0.05 + droop.n * 0.32, 10);
                        }
                        case 2 -> {
                            outer = new double[]{-0.11, 0, 0.11, 0, 0.03, 0.33};
                            in = new double[]{-0.06, 0.01, 0.06, 0.01, 0.025, 0.2};
                        }
                        case 3 -> {
                            outer = Rig.ellipse(0, 0.06, 0.085, 0.085, 0, 16);
                            in = Rig.ellipse(0, 0.06, 0.045, 0.045, 0, 12);
                        }
                        case 4 -> {
                            outer = Rig.ellipse(0, 0.09, 0.12, 0.12, 0, 18);
                            in = Rig.ellipse(0, 0.09, 0.075, 0.075, 0, 14);
                        }
                        case 5 -> {
                            outer = Rig.leaf(0.32, 0.065, -0.03, 10);
                            in = Rig.leaf(0.22, 0.03, -0.02, 8);
                        }
                        case 6 -> {
                            outer = Rig.leaf(0.3, 0.055, 0.14, 10);
                            in = null;
                        }
                        default -> {
                            outer = new double[]{-0.1, 0, 0.1, 0, 0.012, 0.21};
                            in = new double[]{-0.055, 0.012, 0.055, 0.012, 0.01, 0.12};
                        }
                    }
                    // flat triangles get an outwards-leaning tip so they read as pointy ears
                    int col = color.argb(255);
                    Rig.filled(vc, e, plane, outer, col, 3);
                    if (glow.b) Rig.poly(vc, e, plane, Rig.scaled(outer, 1.1, 0, 0), true, Lines.alpha(col, 0.25f));
                    if (inner.b && in != null) {
                        Rig.filled(vc, e, plane, in, innerColor.argb(255), 2);
                    }
                }
            }
        }
        );
    }
}
