package pl.visualsy.plus.combat;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

public class TargetEsp extends Module {
    private final Setting mode = mode("mode", "Mode", 0, "Spinner", "Ring", "Box", "Halo", "Dashed", "Cylinder");
    private final Setting hold = num("hold", "Hold time (s)", 3, 0.5, 10, 0.5);
    private final Setting radius = num("radius", "Extra radius", 0.15, 0.0, 0.6, 0.05);
    private final Setting speed = num("speed", "Spin speed", 1.0, 0.3, 3.0, 0.1);
    private final Setting thick = num("thick", "Thickness", 2, 1, 4, 1);
    private final Setting pop = bool("pop", "Pop-in animation", true);
    private final Setting hurt = bool("hurt", "Flash red when hurt", true);
    private final ColorSet color = color("color", "Colour", 280);

    private LivingEntity last;
    private long start, seen;

    public TargetEsp() {
        super("targetesp", "Target ESP", "Marks your current target; starts spinning the moment you hit it.", Category.COMBAT);
        enabled = true;
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        LivingEntity t = CombatTracker.target;
        if (mc.player == null || t == null || !t.isAlive() || t.isRemoved()) return;
        final long now = System.currentTimeMillis();
        if (now - CombatTracker.targetTime > hold.n * 1000) return;

        // animation restarts when a new target is hit (or the old one was off-screen for a while)
        if (t != last || now - seen > hold.n * 1000 + 500) {
            last = t;
            start = now;
        }
        seen = now;

        final Vec3d p = t.getLerpedPos(td);
        final double h = t.getHeight();
        double popF = 1.0;
        if (pop.b) {
            double k = Math.min(1.0, (now - start) / 280.0);
            popF = 1.0 + 0.7 * Math.pow(1 - k, 3);
        }
        final double r = (t.getWidth() * 0.5 + radius.n) * popF;
        final int col = (hurt.b && t.hurtTime > 0) ? 0xFFFF3030 : color.argb(255);
        final int layers = (int) thick.n;
        final double spin = (now - start) / 1000.0 * speed.n * Math.PI * 2 * 0.6;
        final double slide = 0.5 + 0.5 * Math.sin((now - start) / 1000.0 * speed.n * Math.PI * 1.2);

        Lines.with(ctx, (vc, e) -> {
            switch (mode.mode) {
                case 0 -> { // comets chasing each other, sliding along the body
                    for (int i = 0; i < layers; i++) {
                        double y = p.y + h * slide + i * 0.012;
                        Lines.comet(vc, e, p.x, y, p.z, r, spin, 2.4, 26, col);
                        Lines.comet(vc, e, p.x, y, p.z, r, spin + Math.PI, 2.4, 26, col);
                        Lines.comet(vc, e, p.x, y, p.z, r * 0.78, -spin * 1.4, 1.7, 18, Lines.alpha(col, 0.8f));
                    }
                    Lines.ring(vc, e, p.x, p.y + h * slide, p.z, r, 36, Lines.alpha(col, 0.18f), 0, 0);
                }
                case 1 -> { // glowing ring sliding up and down with two ghost copies
                    for (int i = 0; i < layers; i++) {
                        Lines.glowRing(vc, e, p.x, p.y + h * slide + i * 0.012, p.z, r, 44, col);
                    }
                    Lines.ring(vc, e, p.x, p.y + h * Math.max(0, slide - 0.12), p.z, r, 36, Lines.alpha(col, 0.30f), 0, 0);
                    Lines.ring(vc, e, p.x, p.y + h * Math.max(0, slide - 0.24), p.z, r, 36, Lines.alpha(col, 0.12f), 0, 0);
                }
                case 2 -> { // box + spinning ring at the feet
                    double dx = p.x - t.getX(), dy = p.y - t.getY(), dz = p.z - t.getZ();
                    for (int i = 0; i < layers; i++) {
                        Lines.box(vc, e, t.getBoundingBox().offset(dx, dy, dz).expand(0.03 + radius.n * 0.3 + i * 0.01), col);
                        Lines.comet(vc, e, p.x, p.y + 0.02 + i * 0.012, p.z, r + 0.2, spin, 3.0, 30, col);
                        Lines.comet(vc, e, p.x, p.y + 0.02 + i * 0.012, p.z, r + 0.2, spin + Math.PI, 3.0, 30, col);
                    }
                }
                case 3 -> { // halo above head, spinning, with glow
                    for (int i = 0; i < layers; i++) {
                        Lines.glowRing(vc, e, p.x, p.y + h + 0.25 + i * 0.012, p.z, Math.max(0.3, r * 0.8), 40, col);
                    }
                    Lines.comet(vc, e, p.x, p.y + h + 0.27, p.z, Math.max(0.3, r * 0.8), spin * 1.5, 1.8, 20, 0xFFFFFFFF);
                }
                case 4 -> { // classic dashed rings (the original Spinner)
                    for (int i = 0; i < layers; i++) {
                        double y = p.y + h * slide + i * 0.012;
                        Lines.dashed(vc, e, p.x, y, p.z, r, 6, 0.6, spin, col);
                        Lines.dashed(vc, e, p.x, y, p.z, r * 0.8, 4, 0.55, -spin * 1.4, col);
                    }
                }
                default -> { // cylinder of counter-rotating dashed rings
                    for (int k = 0; k <= 5; k++) {
                        double y = p.y + 0.05 + (h - 0.1) * k / 5.0;
                        float f = 0.25f + 0.75f * (k / 5f);
                        Lines.dashed(vc, e, p.x, y, p.z, r, 8, 0.5, (k % 2 == 0 ? 1 : -1) * spin, Lines.alpha(col, f));
                    }
                }
            }
        });
    }
}
