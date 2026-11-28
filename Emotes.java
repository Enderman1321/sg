package pl.visualsy.plus.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Emote bubbles above your head. Open the wheel with B (or /aura emote <name>). */
public class Emotes extends Module {
    public enum Anim { BOB, BOUNCE, SHAKE, TWINKLE, FLOAT }

    public record Emote(String id, String name, String glyph, int rgb, Anim anim, ParticleEffect fx) {}

    public static final List<Emote> LIST = List.of(
            new Emote("heart", "Heart", "\u2665", 0xFF4D6D, Anim.BOB, ParticleTypes.HEART),
            new Emote("smile", "Smile", "\u263A", 0xFFE04D, Anim.BOUNCE, ParticleTypes.HAPPY_VILLAGER),
            new Emote("sad", "Sad", "\u2639", 0x5DA9FF, Anim.FLOAT, ParticleTypes.FALLING_WATER),
            new Emote("angry", "Angry", "!!", 0xFF3B3B, Anim.SHAKE, ParticleTypes.ANGRY_VILLAGER),
            new Emote("gg", "GG", "GG", 0x6BFF9A, Anim.BOUNCE, ParticleTypes.HAPPY_VILLAGER),
            new Emote("skull", "Skull", "\u2620", 0xE8E8F0, Anim.SHAKE, ParticleTypes.SOUL),
            new Emote("star", "Star", "\u2605", 0xFFD34D, Anim.TWINKLE, ParticleTypes.END_ROD),
            new Emote("note", "Music", "\u266A", 0xC77DFF, Anim.BOB, ParticleTypes.NOTE),
            new Emote("laugh", "Laugh", "xD", 0xFFA94D, Anim.SHAKE, ParticleTypes.HAPPY_VILLAGER),
            new Emote("cool", "Cool", "B)", 0x4DE1FF, Anim.BOUNCE, ParticleTypes.END_ROD),
            new Emote("fire", "Fire", "\u2668", 0xFF7A2E, Anim.TWINKLE, ParticleTypes.FLAME),
            new Emote("zzz", "Sleepy", "Zzz", 0x9DB4FF, Anim.FLOAT, ParticleTypes.CLOUD));

    private final Setting scale = num("scale", "Size", 1.0, 0.5, 2.5, 0.05);
    private final Setting duration = num("duration", "Duration (s)", 3.0, 1.0, 8.0, 0.5);
    private final Setting height = num("height", "Height above head", 0.55, 0.2, 1.5, 0.05);
    private final Setting bubble = bool("bubble", "Bubble ring", true);
    private final Setting particles = bool("particles", "Particles", true);
    private final Setting front = bool("front", "In front of you in first person", true);
    private final ColorSet ring = color("ring", "Custom", 200);
    private final Setting useRing = bool("usering", "Use custom colour", false);

    private Emote current;
    private long startMs;

    public Emotes() {
        super("emotes", "Emotes", "Emote bubbles above your head. Press B for the wheel or /aura emote <name>.", Category.COSMETICS);
        enabled = true;
    }

    public static List<String> ids() {
        List<String> l = new ArrayList<>();
        for (Emote e : LIST) l.add(e.id());
        return l;
    }

    public boolean playById(String id) {
        String q = id == null ? "" : id.toLowerCase(Locale.ROOT);
        for (Emote e : LIST) {
            if (e.id().equals(q)) {
                play(e);
                return true;
            }
        }
        return false;
    }

    public void play(Emote e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        current = e;
        startMs = System.currentTimeMillis();
        if (particles.b && mc.world != null && mc.player != null) burst(e, 8);
    }

    private void burst(Emote e, int n) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double y = mc.player.getY() + mc.player.getHeight() + height.n * 0.6;
        for (int i = 0; i < n; i++) {
            double ox = (r.nextDouble() - 0.5) * 0.7, oz = (r.nextDouble() - 0.5) * 0.7;
            mc.world.addParticle(e.fx(), mc.player.getX() + ox, y + r.nextDouble() * 0.3, mc.player.getZ() + oz,
                    ox * 0.05, 0.03 + r.nextDouble() * 0.04, oz * 0.05);
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled || current == null) return;
        long age = System.currentTimeMillis() - startMs;
        if (age > duration.n * 1000.0) { current = null; return; }
        if (particles.b && mc.player != null && (age / 50) % 6 == 0) burst(current, 1);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        Emote em = current;
        if (em == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        long now = System.currentTimeMillis();
        double durMs = duration.n * 1000.0;
        float age = (float) ((now - startMs) / durMs);
        if (age >= 1f) return;
        float secs = (now - startMs) / 1000f;

        Vec3d base = mc.player.getLerpedPos(td).add(0, mc.player.getHeight() + height.n, 0);
        if (front.b && mc.options.getPerspective().isFirstPerson()) {
            Vec3d eye = mc.player.getCameraPosVec(td);
            base = eye.add(mc.player.getRotationVec(td).multiply(2.2)).add(0, 0.25, 0);
        }

        float pop = secs < 0.18f ? UI.easeOutBack(secs / 0.18f) : 1f;
        float fade = age < 0.8f ? 1f : 1f - (age - 0.8f) / 0.2f;
        double dy = 0, rot = 0;
        float pulse = 1f;
        switch (em.anim()) {
            case BOB -> dy = Math.sin(secs * 4.0) * 0.05;
            case BOUNCE -> dy = Math.abs(Math.sin(secs * 6.0)) * 0.12;
            case SHAKE -> rot = Math.sin(secs * 32.0) * 7.0 * Math.max(0f, 1f - secs / 1.2f + 0.3f);
            case TWINKLE -> { pulse = 1f + 0.16f * (float) Math.sin(secs * 9.0); rot = Math.sin(secs * 2.0) * 10.0; }
            case FLOAT -> dy = secs * 0.12 + Math.sin(secs * 3.0) * 0.03;
        }
        Vec3d pos = base.add(0, dy, 0);
        int rgb = useRing.b ? ring.rgb() : em.rgb();
        int alpha = Math.max(6, (int) (255 * MathHelper.clamp(fade, 0f, 1f)));

        Camera cam = ctx.camera();
        Vec3d cp = cam.getPos();
        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;
        float sizeK = scale.n > 0 ? (float) scale.n : 1f;

        if (bubble.b) {
            Quaternionf q = cam.getRotation();
            Vector3f right = q.transform(new Vector3f(1, 0, 0), new Vector3f());
            Vector3f up = q.transform(new Vector3f(0, 1, 0), new Vector3f());
            final double r = 0.36 * sizeK * pop * pulse;
            final Vec3d c = pos;
            final int col = (alpha << 24) | rgb;
            Lines.with(ctx, (vc, e) -> {
                int segs = 28;
                for (int ringI = 0; ringI < 2; ringI++) {
                    double rr = r * (ringI == 0 ? 1.0 : 1.12);
                    int cc = ringI == 0 ? col : Lines.alpha(col, 0.3f);
                    for (int i = 0; i < segs; i++) {
                        double a1 = Math.PI * 2 * i / segs, a2 = Math.PI * 2 * (i + 1) / segs;
                        Lines.line(vc, e,
                                c.x + (right.x * Math.cos(a1) + up.x * Math.sin(a1)) * rr, c.y + (right.y * Math.cos(a1) + up.y * Math.sin(a1)) * rr, c.z + (right.z * Math.cos(a1) + up.z * Math.sin(a1)) * rr,
                                c.x + (right.x * Math.cos(a2) + up.x * Math.sin(a2)) * rr, c.y + (right.y * Math.cos(a2) + up.y * Math.sin(a2)) * rr, c.z + (right.z * Math.cos(a2) + up.z * Math.sin(a2)) * rr,
                                cc);
                    }
                }
            });
        }

        TextRenderer tr = mc.textRenderer;
        ms.push();
        ms.translate(pos.x - cp.x, pos.y - cp.y, pos.z - cp.z);
        ms.multiply(cam.getRotation());
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) rot));
        float sc = 0.05f * sizeK * pop * pulse;
        ms.scale(sc, -sc, sc);
        Text tx = Text.literal(em.glyph());
        float w = tr.getWidth(tx);
        tr.draw(tx, -w / 2f, -4f, (alpha << 24) | rgb, true,
                ms.peek().getPositionMatrix(), vcp, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
        ms.pop();
    }
}
