package pl.visualsy.plus.world;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

public class Halo extends Module {
    private final Setting radius = num("radius", "Radius", 0.4, 0.2, 1.0, 0.05);
    private final Setting height = num("height", "Height above head", 0.3, 0.0, 1.0, 0.05);
    private final Setting layers = num("layers", "Thickness", 2, 1, 4, 1);
    private final Setting bob = bool("bob", "Bobbing", true);
    private final Setting others = bool("others", "Other players", false);
    private final ColorSet color = color("color", "Colour", 50);

    public Halo() {
        super("halo", "Halo", "A glowing ring above your head (third person).", Category.WORLD);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        final boolean fp = mc.options.getPerspective().isFirstPerson();
        final long t = System.currentTimeMillis();
        final int col = color.argb(255);
        Lines.with(ctx, (vc, e) -> {
            for (AbstractClientPlayerEntity pl : mc.world.getPlayers()) {
                boolean self = pl == mc.player;
                if (self && fp) continue;
                if (!self && !others.b) continue;
                if (!self && mc.player.distanceTo(pl) > 48) continue;
                Vec3d p = pl.getLerpedPos(td);
                double y = p.y + pl.getHeight() + height.n + (bob.b ? Math.sin(t / 300.0) * 0.03 : 0);
                for (int i = 0; i < (int) layers.n; i++) Lines.glowRing(vc, e, p.x, y + i * 0.012, p.z, radius.n, 40, col);
                Lines.comet(vc, e, p.x, y + 0.01, p.z, radius.n, t / 700.0, 1.6, 18, 0xFFFFFFFF);
            }
        });
    }
}
