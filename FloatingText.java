package pl.visualsy.plus.core;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Billboarded text in the world (damage numbers, totem pop labels). */
public final class FloatingText {
    private FloatingText() {}

    private record Entry(Vec3d pos, String text, int rgb, long t, long dur, float scale, float rise, boolean shadow) {}

    private static final List<Entry> LIST = new ArrayList<>();

    public static void add(Vec3d pos, String text, int rgb, long durMs, float scale, float rise, boolean shadow) {
        LIST.add(new Entry(pos, text, rgb & 0xFFFFFF, System.currentTimeMillis(), Math.max(200, durMs), scale, rise, shadow));
        if (LIST.size() > 80) LIST.remove(0);
    }

    public static void clear() { LIST.clear(); }

    public static void render(WorldRenderContext ctx) {
        if (LIST.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        Camera cam = ctx.camera();
        Vec3d cp = cam.getPos();
        VertexConsumerProvider vcp = ctx.consumers();
        MatrixStack ms = ctx.matrixStack();
        if (vcp == null || ms == null) return;
        long now = System.currentTimeMillis();
        LIST.removeIf(e -> now - e.t() > e.dur());
        for (Entry e : LIST) {
            float age = (now - e.t()) / (float) e.dur();
            Vec3d p = e.pos().add(0, UI.easeOutCubic(age) * e.rise(), 0);
            ms.push();
            ms.translate(p.x - cp.x, p.y - cp.y, p.z - cp.z);
            ms.multiply(cam.getRotation());
            float pop = age < 0.2f ? 0.35f + 0.65f * UI.easeOutBack(age / 0.2f) : 1.0f;
            float sc = 0.025f * e.scale() * pop;
            ms.scale(sc, -sc, sc);
            float fade = age < 0.55f ? 1f : 1f - (float) Math.pow((age - 0.55f) / 0.45f, 2);
            int a = Math.max(8, (int) (255 * fade));
            Text tx = UI.t(e.text());
            tr.draw(tx, -tr.getWidth(tx) / 2f, 0, (a << 24) | e.rgb(), e.shadow(),
                    ms.peek().getPositionMatrix(), vcp, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
            ms.pop();
        }
    }
}
