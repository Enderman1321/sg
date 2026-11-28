package pl.visualsy.plus.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

public class HitMarker extends Module {
    private final Setting size = num("size", "Length", 5, 2, 14, 1);
    private final Setting gap = num("gap", "Gap", 3, 0, 12, 1);
    private final Setting thick = num("thick", "Thickness", 1, 1, 3, 1);
    private final Setting fade = num("fade", "Fade time (ms)", 300, 100, 1000, 50);
    private final Setting sound = mode("sound", "Sound", 0, "Off", "XP orb", "Arrow ding", "Pling");
    private final ColorSet color = color("color", "Colour", 0, 0);
    private long last;

    public HitMarker() {
        super("hitmarker", "Hit Marker", "X marker on the crosshair when you land a hit.", Category.COMBAT);
        enabled = true;
    }

    @Override
    public void onHit(LivingEntity e) {
        last = System.currentTimeMillis();
        MinecraftClient mc = MinecraftClient.getInstance();
        SoundEvent s = switch (sound.mode) {
            case 1 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            case 3 -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
            default -> null;
        };
        if (s != null) mc.getSoundManager().play(PositionedSoundInstance.master(s, 1.4f, 0.6f));
    }

    @Override
    public void onHud(DrawContext c, float td) {
        long age = System.currentTimeMillis() - last;
        if (age > fade.n) return;
        float t = (float) (age / fade.n);
        int a = (int) (255 * (1.0 - t * t));
        if (a < 8) return;
        int base = color.argb(a);
        int col = age < 70 ? UI.mix(UI.alpha(0xFFFFFFFF, a / 255f), base, age / 70f) : base;
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        int th = (int) thick.n;
        int g = (int) (gap.n + UI.easeOutCubic(t) * 4);
        int len = Math.max(1, (int) Math.round(size.n * (1.0 - 0.35 * t)));
        int[][] dirs = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int[] d : dirs) {
            for (int i = g; i < g + len; i++) {
                int px = d[0] > 0 ? cx + i : cx - i - th;
                int py = d[1] > 0 ? cy + i : cy - i - th;
                c.fill(px - 1, py - 1, px + th + 1, py + th + 1, UI.alpha(0xFF000000, a / 700f));
                c.fill(px, py, px + th, py + th, col);
            }
        }
    }
}
