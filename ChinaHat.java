package pl.visualsy.plus.world;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

public class ChinaHat extends Module {
    private final Setting radius = num("radius", "Radius", 0.6, 0.3, 1.2, 0.05);
    private final Setting hgt = num("height", "Cone height", 0.35, 0.15, 0.8, 0.05);
    private final Setting spokes = num("spokes", "Spokes", 16, 6, 32, 1);
    private final Setting spin = bool("spin", "Spin", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 340);

    public ChinaHat() {
        super("chinahat", "China Hat", "A cone hat on your head (third person).", Category.WORLD);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        final boolean fp = mc.options.getPerspective().isFirstPerson();
        final double rot = spin.b ? (System.currentTimeMillis() % 6000L) / 6000.0 * Math.PI * 2 : 0;
        final int col = color.argb(255);
        Lines.with(ctx, (vc, e) -> {
            for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
                boolean self = pl == mc.player;
                if (self && fp) continue;
                if (!self && !others.b) continue;
                if (!self && mc.player.distanceTo(pl) > 48) continue;
                Vec3d p = pl.getLerpedPos(td);
                double by = p.y + pl.getHeight() + 0.02;
                double ty = by + hgt.n;
                int n = (int) spokes.n;
                int seg = 48;
                for (int i = 0; i < seg; i++) { // base ring, hue sweeps around it
                    double a1 = rot + Math.PI * 2 * i / seg, a2 = rot + Math.PI * 2 * (i + 1) / seg;
                    int c1 = color.argbShift(255, 70.0 * i / seg);
                    Lines.line(vc, e, p.x + Math.cos(a1) * radius.n, by, p.z + Math.sin(a1) * radius.n,
                            p.x + Math.cos(a2) * radius.n, by, p.z + Math.sin(a2) * radius.n, c1);
                    Lines.line(vc, e, p.x + Math.cos(a1) * (radius.n + 0.03), by, p.z + Math.sin(a1) * (radius.n + 0.03),
                            p.x + Math.cos(a2) * (radius.n + 0.03), by, p.z + Math.sin(a2) * (radius.n + 0.03), Lines.alpha(c1, 0.3f));
                }
                for (int i = 0; i < n; i++) {
                    double a = rot + Math.PI * 2 * i / n;
                    int sc = color.argbShift(255, 70.0 * i / n);
                    Lines.line(vc, e, p.x, ty, p.z, p.x + Math.cos(a) * radius.n, by, p.z + Math.sin(a) * radius.n, sc);
                }
                // inner ring half way up the cone
                Lines.ring(vc, e, p.x, by + hgt.n * 0.5, p.z, radius.n * 0.5, 28, Lines.alpha(col, 0.55f), 0, 0);
            }
        });
    }
}
