package pl.visualsy.plus.world;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

/**
 * Screen colour grading without shaders: a gray veil lowers saturation/contrast,
 * an optional tinted veil adds a colour cast. (It also covers the vanilla HUD.)
 */
public class ColorSaturation extends Module {
    private final Setting desat = num("desat", "Desaturate %", 30, 0, 100, 1);
    private final Setting tint = num("tint", "Tint strength %", 0, 0, 60, 1);
    private final ColorSet tintColor = color("tintcolor", "Tint", 30, 60);
    private final Setting vig = num("vig", "Vignette %", 35, 0, 100, 1);

    public ColorSaturation() {
        super("saturation", "Color Saturation", "Vignette, washed-out colours (gray veil) and/or a colour tint.", Category.WORLD);
    }

    @Override
    public void onHud(DrawContext c, float td) {
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int a = (int) (desat.n / 100.0 * 150);
        if (a > 0) c.fill(0, 0, w, h, (a << 24) | 0x808080);
        int t = (int) (tint.n / 100.0 * 255);
        if (t > 0) c.fill(0, 0, w, h, (t << 24) | tintColor.rgb());
        int v = (int) (vig.n / 100.0 * 190);
        if (v > 0) {
            int edge = v << 24;
            int eh = h / 4, ew = w / 4;
            c.fillGradient(0, 0, w, eh, edge, 0x00000000);
            c.fillGradient(0, h - eh, w, h, 0x00000000, edge);
            UI.hgrad(c, 0, eh, ew, h - 2 * eh, edge, 0x00000000);
            UI.hgrad(c, w - ew, eh, ew, h - 2 * eh, 0x00000000, edge);
        }
    }
}
