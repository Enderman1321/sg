package pl.visualsy.plus.hud;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.UI;

public class Keystrokes extends HudModule {
    private final float[] a = new float[5];
    private long last;

    public Keystrokes() {
        super("keystrokes", "Keystrokes", "WASD and jump display.", 6, 10000);
        w = 62;
        h = 62;
    }

    private void key(DrawContext c, int i, KeyBinding k, String label, int kx, int ky, int kw, int kh, float dt) {
        a[i] = MathHelper.clamp(a[i] + (k.isPressed() ? dt : -dt) * 10f, 0f, 1f);
        UI.rrect(c, kx, ky, kw, kh, 4, UI.mix(0x66000000, UI.accent(200), a[i]));
        UI.outline(c, kx, ky, kw, kh, 4, UI.alpha(UI.accent(255), 0.2f + 0.6f * a[i]));
        UI.text(c, label, kx + (kw - UI.w(label)) / 2, ky + (kh - 8) / 2, 0xFFFFFFFF, true);
    }

    @Override
    public void draw(DrawContext c, float td) {
        long ns = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (ns - last) / 1.0e9f);
        last = ns;
        var o = mc().options;
        key(c, 0, o.forwardKey, "W", x + 22, y, 18, 18, dt);
        key(c, 1, o.leftKey, "A", x, y + 20, 18, 18, dt);
        key(c, 2, o.backKey, "S", x + 22, y + 20, 18, 18, dt);
        key(c, 3, o.rightKey, "D", x + 44, y + 20, 18, 18, dt);
        key(c, 4, o.jumpKey, "SPACE", x, y + 40, 62, 16, dt);
        w = 62;
        h = 56;
    }
}
