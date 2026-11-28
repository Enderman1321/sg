package pl.visualsy.plus.world;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.ArrayList;
import java.util.List;

public class Trails extends Module {
    private final Setting length = num("length", "Length (ticks)", 40, 8, 120, 2);
    private final Setting height = num("height", "Height", 0.1, 0.0, 1.8, 0.05);
    private final Setting layers = num("layers", "Thickness", 2, 1, 4, 1);
    private final Setting fp = bool("fp", "Show in first person", true);
    private final Setting ribbon = bool("ribbon", "Ribbon (vertical fill)", false);
    private final Setting gradient = bool("gradient", "Colour gradient", true);
    private final ColorSet color = color("color", "Colour", 300);

    private final List<Vec3d> pts = new ArrayList<>();

    public Trails() {
        super("trails", "Trails", "A coloured trail behind you.", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || !enabled) { pts.clear(); return; }
        Vec3d now = new Vec3d(p.getX(), p.getY(), p.getZ());
        if (pts.isEmpty() || pts.get(pts.size() - 1).squaredDistanceTo(now) > 0.0004) pts.add(now);
        else if (pts.size() > 1) pts.remove(0); // standing still: let it fade
        while (pts.size() > (int) length.n) pts.remove(0);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        if (pts.size() < 2) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!fp.b && mc.options.getPerspective().isFirstPerson()) return;
        final int n = pts.size();
        final long t = System.currentTimeMillis();
        Lines.with(ctx, (vc, e) -> {
            for (int i = 1; i < n; i++) {
                Vec3d a = pts.get(i - 1), b = pts.get(i);
                float f = i / (float) n;
                int al = Math.max(6, (int) (235 * f * f));
                int rgb = color.rainbow.b
                        ? MathHelper.hsvToRgb(((t / 20 + i * 4) % 360) / 360f, color.sat.n / 100f > 0 ? (float) (color.sat.n / 100.0) : 1f, 1f)
                        : gradient.b ? color.rgbShift((1f - f) * 80.0) : color.rgb();
                int col = (al << 24) | rgb;
                for (int k = 0; k < (int) layers.n; k++) {
                    double dy = height.n + k * 0.02;
                    Lines.line(vc, e, a.x, a.y + dy, a.z, b.x, b.y + dy, b.z, col);
                }
                if (ribbon.b && i % 2 == 0) {
                    Lines.line(vc, e, b.x, b.y + height.n, b.z, b.x, b.y + height.n + 0.45 * f, b.z, Lines.alpha(col, 0.55f));
                }
            }
        });
    }
}
