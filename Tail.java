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

/** A wireframe tail: cat, fox, bunny pom-pom or devil. */
public class Tail extends Module {
    private final Setting style = mode("style", "Style", 0, "Cat", "Fox", "Bunny", "Devil");
    private final Setting scale = num("scale", "Size", 1.0, 0.5, 2.0, 0.05);
    private final Setting wag = num("wag", "Wag", 1.0, 0.0, 2.0, 0.05);
    private final Setting glow = bool("glow", "Glow", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 30, 80);

    public Tail() {
        super("tail", "Tail", "Cat, fox, bunny or devil tail (third person).", Category.COSMETICS);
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
                boolean crouch = Rig.crouching(pl);
                Rig.Frame f = new Rig.Frame(p.x, p.y, p.z, Rig.bodyYaw(pl, td), 0f);
                double rootY = pl.getHeight() - 1.0 + (crouch ? 0.08 : 0.0);
                double rootC = crouch ? -0.02 : -0.12;
                double[] back = {-f.fx, 0, -f.fz};
                double[] left = f.left();
                double moving = MathHelper.clamp(Math.hypot(pl.getX() - pl.prevX, pl.getZ() - pl.prevZ) * 6.0, 0.0, 1.0);

                if (st == 2) { // bunny: a round pom-pom made of three rings
                    double r = 0.085 * scale.n;
                    double cx = f.x(0, rootY + 0.02, rootC - 0.07), cy = f.y(0, rootY + 0.02, rootC - 0.07), cz = f.z(0, rootY + 0.02, rootC - 0.07);
                    double[][] ax = {left, {0, 1, 0}, back};
                    int col = color.argb(255);
                    for (int a = 0; a < 3; a++) {
                        double[] u = ax[a], v = ax[(a + 1) % 3];
                        for (int i = 0; i < 16; i++) {
                            double a1 = Math.PI * 2 * i / 16, a2 = Math.PI * 2 * (i + 1) / 16;
                            Lines.line(vc, e,
                                    cx + (u[0] * Math.cos(a1) + v[0] * Math.sin(a1)) * r, cy + (u[1] * Math.cos(a1) + v[1] * Math.sin(a1)) * r, cz + (u[2] * Math.cos(a1) + v[2] * Math.sin(a1)) * r,
                                    cx + (u[0] * Math.cos(a2) + v[0] * Math.sin(a2)) * r, cy + (u[1] * Math.cos(a2) + v[1] * Math.sin(a2)) * r, cz + (u[2] * Math.cos(a2) + v[2] * Math.sin(a2)) * r,
                                    col);
                        }
                    }
                    if (glow.b) {
                        double r2 = r * 1.3;
                        for (int i = 0; i < 16; i++) {
                            double a1 = Math.PI * 2 * i / 16, a2 = Math.PI * 2 * (i + 1) / 16;
                            Lines.line(vc, e,
                                    cx + (left[0] * Math.cos(a1) + back[0] * Math.sin(a1)) * r2, cy, cz + (left[2] * Math.cos(a1) + back[2] * Math.sin(a1)) * r2,
                                    cx + (left[0] * Math.cos(a2) + back[0] * Math.sin(a2)) * r2, cy, cz + (left[2] * Math.cos(a2) + back[2] * Math.sin(a2)) * r2,
                                    Lines.alpha(col, 0.25f));
                        }
                    }
                    continue;
                }

                int segs = st == 1 ? 13 : 12;
                double len = (st == 1 ? 0.75 : st == 0 ? 0.8 : 0.7) * scale.n;
                double ds = len / segs;
                double px = f.x(0, rootY, rootC), py = f.y(0, rootY, rootC), pz = f.z(0, rootY, rootC);
                double psi0 = st == 3 ? 10 : 24; // starting angle above the horizontal (degrees)
                double curl = st == 0 ? 7.5 : st == 1 ? 2.5 : 5.0;
                double waveAmp = (0.025 + 0.05 * moving) * wag.n;
                double[][] prevRing = null;
                for (int i = 0; i <= segs; i++) {
                    double k = i / (double) segs;
                    double psi = Math.toRadians(psi0 + curl * i - (crouch ? 14 : 0));
                    double wave = Math.sin(t * 0.004 + i * 0.55) * waveAmp * k * 4.0;
                    double[] dir = Rig.norm(new double[]{back[0] * Math.cos(psi) + left[0] * wave, Math.sin(psi), back[2] * Math.cos(psi) + left[2] * wave});
                    if (i > 0) {
                        px += dir[0] * ds;
                        py += dir[1] * ds;
                        pz += dir[2] * ds;
                    }
                    double rad0 = switch (st) {
                        case 1 -> 0.035 + 0.1 * Math.sin(Math.PI * Math.min(1.0, k * 0.95 + 0.05)); // bushy
                        case 3 -> 0.022 * (1.0 - 0.4 * k);
                        default -> 0.03 * (1.0 - 0.3 * k);
                    };
                    double rad = rad0 * scale.n;
                    double[] u = left;
                    double[] v = Rig.norm(new double[]{dir[1] * left[2] - dir[2] * left[1], dir[2] * left[0] - dir[0] * left[2], dir[0] * left[1] - dir[1] * left[0]});
                    int rgb = color.rgbShift(k * 40.0);
                    int col = (255 << 24) | rgb;
                    if (st == 1 && i >= segs - 3) col = 0xFFFFFFFF; // white fox tip
                    double[][] ring = new double[8][3];
                    for (int j = 0; j < 8; j++) {
                        double a = Math.PI * 2 * j / 8;
                        ring[j][0] = px + (u[0] * Math.cos(a) + v[0] * Math.sin(a)) * rad;
                        ring[j][1] = py + (u[1] * Math.cos(a) + v[1] * Math.sin(a)) * rad;
                        ring[j][2] = pz + (u[2] * Math.cos(a) + v[2] * Math.sin(a)) * rad;
                    }
                    for (int j = 0; j < 8; j++) {
                        int j2 = (j + 1) % 8;
                        Lines.line(vc, e, ring[j][0], ring[j][1], ring[j][2], ring[j2][0], ring[j2][1], ring[j2][2], col);
                        if (prevRing != null && j % 2 == 0) {
                            Lines.line(vc, e, prevRing[j][0], prevRing[j][1], prevRing[j][2], ring[j][0], ring[j][1], ring[j][2],
                                    Lines.alpha(col, glow.b ? 0.8f : 1f));
                        }
                    }
                    prevRing = ring;
                    if (st == 3 && i == segs) { // devil spade tip
                        double sp = 0.07 * scale.n;
                        double tx = px + dir[0] * sp * 1.6, ty = py + dir[1] * sp * 1.6, tz = pz + dir[2] * sp * 1.6;
                        for (int sgn = -1; sgn <= 1; sgn += 2) {
                            double bx = px + left[0] * sp * sgn - dir[0] * sp * 0.2, by = py - dir[1] * sp * 0.2, bz = pz + left[2] * sp * sgn - dir[2] * sp * 0.2;
                            Lines.line(vc, e, px, py, pz, bx, by, bz, col);
                            Lines.line(vc, e, bx, by, bz, tx, ty, tz, col);
                            Lines.line(vc, e, px + v[0] * sp * sgn, py + v[1] * sp * sgn, pz + v[2] * sp * sgn, tx, ty, tz, Lines.alpha(col, 0.8f));
                        }
                    }
                }
            }
        });
    }
}
