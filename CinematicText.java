package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

public class CinematicText extends Module {
    private final Setting bars = bool("bars", "Letterbox bars", true);
    private final Setting barH = num("barh", "Bar height %", 12, 4, 25, 1);
    private final Setting dur = num("dur", "Duration (s)", 4, 1, 10, 0.5);
    private final Setting size = num("size", "Text size", 2.0, 1.0, 4.0, 0.25);
    private final Setting onKill = bool("onkill", "Show on kill", true);
    private final ColorSet color = color("color", "Colour", 0, 0);

    private String text = "", sub = "";
    private long start;

    public CinematicText() {
        super("cinematic", "Cinematic Text", "Movie-style title with letterbox bars. Command: /aura cinematic <text>", Category.HUD);
    }

    public void show(String t, String s) {
        text = t;
        sub = s == null ? "" : s;
        start = System.currentTimeMillis();
    }

    @Override
    public void onKill(LivingEntity e) {
        if (onKill.b) show("ELIMINATED", e.getName().getString());
    }

    @Override
    public void onHud(DrawContext c, float td) {
        if (text.isEmpty()) return;
        long el = System.currentTimeMillis() - start;
        long total = (long) (dur.n * 1000);
        if (el > total) { text = ""; return; }
        float a = Math.min(Math.min(1f, el / 400f), Math.min(1f, (total - el) / 500f));
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        if (bars.b) {
            int bh = (int) (sh * barH.n / 100.0 * a);
            c.fill(0, 0, sw, bh, 0xFF000000);
            c.fill(0, sh - bh, sw, sh, 0xFF000000);
        }
        String s = text.substring(0, (int) Math.min(text.length(), el / 50));
        int col = (Math.max(5, (int) (255 * a)) << 24) | color.rgb();
        var ms = c.getMatrices();
        ms.push();
        ms.translate(sw / 2f, sh / 2f - 10, 0);
        ms.scale((float) size.n, (float) size.n, 1f);
        UI.text(c, s, -UI.w(s) / 2, 0, col, true);
        ms.pop();
        if (!sub.isEmpty() && el > 600) {
            UI.text(c, sub, sw / 2 - UI.w(sub) / 2, (int) (sh / 2f + 8 * size.n), col, true);
        }
    }
}
