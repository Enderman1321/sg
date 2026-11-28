package pl.visualsy.plus.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public final class UI {
    private UI() {}

    // null = vanilla default font. "custom" can be overridden by a resource pack (see README).
    private static final Identifier[] FONTS = {
            null,
            Identifier.ofVanilla("uniform"),
            Identifier.ofVanilla("alt"),
            Identifier.ofVanilla("illageralt"),
            Identifier.of("visualsy_plus", "custom")
    };

    public static Text t(String s) {
        int f = Modules.gui == null ? 0 : Modules.gui.font.mode;
        Identifier id = FONTS[Math.max(0, Math.min(f, FONTS.length - 1))];
        MutableText m = Text.literal(s);
        return id == null ? m : m.setStyle(Style.EMPTY.withFont(id));
    }

    public static int w(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(t(s));
    }

    public static void text(DrawContext c, String s, int x, int y, int color, boolean shadow) {
        c.drawText(MinecraftClient.getInstance().textRenderer, t(s), x, y, color, shadow);
    }

    // ------------------------------------------------------------------ colours

    public static int accent(int alpha) {
        if (Modules.gui == null) return ((alpha & 255) << 24) | 0x8C6BFF;
        return Modules.gui.accent.argb(alpha);
    }

    /** Second accent colour (hue shifted) - used for gradients. */
    public static int accent2(int alpha) {
        if (Modules.gui == null) return ((alpha & 255) << 24) | 0xFF6BD0;
        return Modules.gui.accent.argbShift(alpha, 55);
    }

    /** Linear blend of two ARGB colours (alpha included). */
    public static int mix(int a, int b, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Multiplies the alpha channel by f (0..1). */
    public static int alpha(int argb, float f) {
        int a = (int) ((argb >>> 24) * MathHelper.clamp(f, 0f, 1f));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ easing

    public static float easeOutCubic(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Overshoots slightly past 1 before settling - gives "pop" animations. */
    public static float easeOutBack(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        float c1 = 1.70158f, c3 = c1 + 1f, u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    // ------------------------------------------------------------------ shapes

    public static void rect(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + h, color);
    }

    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        if (r <= 0 || w < 2 * r || h < 2 * r) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x + r, y, x + w - r, y + h, color);
        c.fill(x, y + r, x + r, y + h - r, color);
        c.fill(x + w - r, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int inset = inset(r, i);
            c.fill(x + inset, y + i, x + r, y + i + 1, color);
            c.fill(x + w - r, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + r, y + h - i, color);
            c.fill(x + w - r, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Rounded rectangle with a vertical gradient (row by row - use for small panels). */
    public static void rrectGrad(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        if (r * 2 > Math.min(w, h)) r = Math.min(w, h) / 2;
        for (int i = 0; i < h; i++) {
            int in = 0;
            if (r > 0) {
                if (i < r) in = inset(r, i);
                else if (i >= h - r) in = inset(r, h - 1 - i);
            }
            float t = h <= 1 ? 0f : i / (float) (h - 1);
            c.fill(x + in, y + i, x + w - in, y + i + 1, mix(top, bottom, t));
        }
    }

    /** 1px rounded outline that follows the same curve as rrect. */
    public static void outline(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 1 || h <= 1) return;
        if (r <= 0 || w < 2 * r || h < 2 * r) {
            c.drawBorder(x, y, w, h, color);
            return;
        }
        c.fill(x + r, y, x + w - r, y + 1, color);
        c.fill(x + r, y + h - 1, x + w - r, y + h, color);
        c.fill(x, y + r, x + 1, y + h - r, color);
        c.fill(x + w - 1, y + r, x + w, y + h - r, color);
        int prev = r;
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            int end = i == 0 ? r : Math.max(in + 1, prev);
            c.fill(x + in, y + i, x + end, y + i + 1, color);
            c.fill(x + w - end, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + end, y + h - i, color);
            c.fill(x + w - end, y + h - 1 - i, x + w - in, y + h - i, color);
            prev = in;
        }
    }

    /** Soft drop shadow made of a few nested translucent rounded rects. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, int spread, int maxAlpha) {
        for (int i = spread; i >= 1; i--) {
            int a = Math.max(1, (int) (maxAlpha * (spread - i + 1) / (float) (spread * spread)));
            rrect(c, x - i, y - i + 1, w + 2 * i, h + 2 * i, r + i, a << 24);
        }
    }

    /** Neon glow: fading outlines drawn outside the given rect. */
    public static void glow(DrawContext c, int x, int y, int w, int h, int r, int color, int layers) {
        for (int k = layers; k >= 1; k--) {
            outline(c, x - k, y - k, w + 2 * k, h + 2 * k, r + k, alpha(color, 0.38f / k));
        }
    }

    /** Horizontal gradient bar (column by column, fine for thin lines and small bars). */
    public static void hgrad(DrawContext c, int x, int y, int w, int h, int left, int right) {
        if (w <= 0 || h <= 0) return;
        int step = w > 160 ? 2 : 1;
        for (int i = 0; i < w; i += step) {
            float t = w <= 1 ? 0f : i / (float) (w - 1);
            c.fill(x + i, y, Math.min(x + w, x + i + step), y + h, mix(left, right, t));
        }
    }

    /** Text whose colour sweeps from accent to accent2 letter by letter. */
    public static void gradText(DrawContext c, String s, int x, int y, boolean shadow) {
        int cx = x;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            String ch = s.substring(i, i + 1);
            float t = n <= 1 ? 0f : i / (float) (n - 1);
            text(c, ch, cx, y, mix(accent(255), accent2(255), t), shadow);
            cx += w(ch);
        }
    }
}
