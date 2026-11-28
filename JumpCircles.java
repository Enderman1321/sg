package pl.visualsy.plus.world;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.ArrayList;
import java.util.List;

public class JumpCircles extends Module {
    private final Setting radius = num("radius", "Max radius", 1.6, 0.5, 4.0, 0.1);
    private final Setting dur = num("dur", "Duration (ms)", 900, 300, 2500, 100);
    private final Setting thick = num("thick", "Thickness", 2, 1, 4, 1);
    private final Setting dbl = bool("double", "Double ring", true);
    private final ColorSet color = color("color", "Colour", 200);

    private record Ring(double x, double y, double z, long t) {}

    private final List<Ring> rings = new ArrayList<>();
    private boolean wasGround = true;

    public JumpCircles() {
        super("jumpcircles", "Jump Circles", "Expanding ring on the floor when you jump.", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) { rings.clear(); return; }
        boolean g = p.isOnGround();
        if (enabled && wasGround && !g && p.getVelocity().y > 0.2) {
            rings.add(new Ring(p.getX(), p.getY() + 0.02, p.getZ(), System.currentTimeMillis()));
            if (rings.size() > 12) rings.remove(0);
        }
        wasGround = g;
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        if (rings.isEmpty()) return;
        long now = System.currentTimeMillis();
        rings.removeIf(r -> now - r.t() > dur.n);
        Lines.with(ctx, (vc, e) -> {
            for (Ring r : rings) {
                float age = (now - r.t()) / (float) dur.n;
                double ease = 1 - Math.pow(1 - age, 3);
                float lag = Math.max(0f, (age - 0.12f) / 0.88f);
                double ease2 = 1 - Math.pow(1 - lag, 3);
                float fade = (float) Math.pow(1 - age, 1.4);
                int a = Math.max(8, (int) (255 * fade));
                int col = color.argb(a);
                int col2 = color.argbShift((int) (a * 0.75f), 45);
                for (int i = 0; i < (int) thick.n; i++) {
                    double y = r.y() + i * 0.012;
                    Lines.ring(vc, e, r.x(), y, r.z(), radius.n * ease, 48, col, 0, 0);
                    if (i == 0) Lines.ring(vc, e, r.x(), y, r.z(), radius.n * ease + 0.05, 48, Lines.alpha(col, 0.3f), 0, 0);
                    if (dbl.b) Lines.ring(vc, e, r.x(), y, r.z(), radius.n * ease2 * 0.65, 36, col2, 0, 0);
                }
            }
        });
    }
}
