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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A swaying line-art cape. Swings back when you run, sways when you strafe, flutters when you fall. */
public class Cape extends Module {
    private final Setting pattern = mode("pattern", "Pattern", 0, "Grid", "Stripes", "Dense mesh");
    private final Setting width = num("width", "Width", 0.58, 0.3, 1.0, 0.02);
    private final Setting length = num("length", "Length", 1.1, 0.5, 1.8, 0.05);
    private final Setting sway = num("sway", "Sway amount", 1.0, 0.0, 2.0, 0.05);
    private final Setting shift = num("shift", "Gradient shift", 70, -180, 180, 1);
    private final Setting trim = bool("trim", "Bright edge", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 280);

    private static final class St {
        double ang, vel, side, sideVel;
    }

    private final Map<UUID, St> states = new HashMap<>();

    public Cape() {
        super("cape", "Cape", "A swaying cape drawn on your back (third person).", Category.COSMETICS);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled || mc.world == null) { states.clear(); return; }
        Set<UUID> seen = new HashSet<>();
        for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
            seen.add(pl.getUuid());
            St s = states.computeIfAbsent(pl.getUuid(), k -> new St());
            double dx = pl.getX() - pl.prevX, dy = pl.getY() - pl.prevY, dz = pl.getZ() - pl.prevZ;
            double yaw = Math.toRadians(pl.bodyYaw);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = Math.cos(yaw), lz = Math.sin(yaw);
            double vf = dx * fx + dz * fz, vs = dx * lx + dz * lz;
            double target = MathHelper.clamp(vf * 190.0, 0.0, 62.0) + MathHelper.clamp(-dy * 70.0, -10.0, 30.0);
            target *= sway.n;
            s.vel += (target - s.ang) * 0.16;
            s.vel *= 0.72;
            s.ang += s.vel;
            double ts = MathHelper.clamp(-vs * 11.0, -0.35, 0.35) * sway.n;
            s.sideVel += (ts - s.side) * 0.14;
            s.sideVel *= 0.74;
            s.side += s.sideVel;
        }
        states.keySet().retainAll(seen);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        final long t = System.currentTimeMillis();
        final int cols = pattern.mode == 2 ? 14 : 8;
        final int rows = pattern.mode == 2 ? 16 : 11;
        Lines.with(ctx, (vc, e) -> {
            for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
                if (!Rig.canShow(mc, pl, others.b)) continue;
                St s = states.get(pl.getUuid());
                if (s == null) continue;
                Vec3d p = pl.getLerpedPos(td);
                boolean crouch = Rig.crouching(pl);
                Rig.Frame f = new Rig.Frame(p.x, p.y, p.z, Rig.bodyYaw(pl, td), 0f);
                double topY = pl.getHeight() - 0.42;
                double topC = crouch ? 0.02 : -0.125;
                double base = (crouch ? 22 : 5) + s.ang;
                double flutter = MathHelper.clamp(s.ang / 40.0, 0.0, 1.0);

                double[][] centre = new double[rows + 1][3];
                double cx = f.x(0, topY, topC), cy = f.y(0, topY, topC), cz = f.z(0, topY, topC);
                double ds = length.n / rows;
                double[] back = {-f.fx, 0, -f.fz};
                for (int r = 0; r <= rows; r++) {
                    double k = r / (double) rows;
                    if (r > 0) {
                        double phi = Math.toRadians(base * (0.3 + 0.7 * k));
                        cx += back[0] * Math.sin(phi) * ds;
                        cy -= Math.cos(phi) * ds;
                        cz += back[2] * Math.sin(phi) * ds;
                    }
                    double wob = Math.sin(t * 0.007 + r * 0.8) * 0.02 * flutter * k;
                    centre[r][0] = cx + f.lx * s.side * k * k + back[0] * wob;
                    centre[r][1] = cy;
                    centre[r][2] = cz + f.lz * s.side * k * k + back[2] * wob;
                }
                double[][][] g = new double[rows + 1][cols + 1][3];
                for (int r = 0; r <= rows; r++) {
                    double k = r / (double) rows;
                    double hw = width.n / 2 * (1 + 0.14 * k);
                    for (int c = 0; c <= cols; c++) {
                        double a = -hw + 2 * hw * c / cols;
                        double curve = (1 - Math.abs(a) / Math.max(0.01, hw)) * 0.02 * (1 - k); // slight curve over the shoulders
                        g[r][c][0] = centre[r][0] + f.lx * a + back[0] * curve;
                        g[r][c][1] = centre[r][1];
                        g[r][c][2] = centre[r][2] + f.lz * a + back[2] * curve;
                    }
                }
                for (int r = 0; r <= rows; r++) {
                    int rc = color.argbShift(235, shift.n * r / rows);
                    boolean edge = r == 0 || r == rows;
                    if (pattern.mode != 1 || edge) {
                        for (int c = 0; c < cols; c++) {
                            Lines.line(vc, e, g[r][c][0], g[r][c][1], g[r][c][2], g[r][c + 1][0], g[r][c + 1][1], g[r][c + 1][2],
                                    edge && trim.b ? (rc | 0xFF000000) : rc);
                        }
                    }
                    if (r < rows) {
                        int vcol = color.argbShift(235, shift.n * (r + 0.5) / rows);
                        for (int c = 0; c <= cols; c++) {
                            boolean side = c == 0 || c == cols;
                            Lines.line(vc, e, g[r][c][0], g[r][c][1], g[r][c][2], g[r + 1][c][0], g[r + 1][c][1], g[r + 1][c][2],
                                    side && trim.b ? vcol | 0xFF000000 : Lines.alpha(vcol, 0.85f));
                        }
                    }
                }
            }
        });
    }
}
