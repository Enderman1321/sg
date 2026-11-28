package pl.visualsy.plus.core;

import net.minecraft.util.math.MathHelper;

/** Hue / saturation / rainbow trio used wherever a module needs a colour. */
public class ColorSet {
    public final Setting rainbow, hue, sat;

    public ColorSet(Setting rainbow, Setting hue, Setting sat) {
        this.rainbow = rainbow;
        this.hue = hue;
        this.sat = sat;
    }

    public int rgb() {
        return rgbShift(0);
    }

    public int argb(int alpha) {
        return ((alpha & 255) << 24) | rgb();
    }

    /** Same colour with the hue rotated by `deg` degrees (for gradients). */
    public int rgbShift(double deg) {
        double h = rainbow.b ? (System.currentTimeMillis() % 5000L) / 5000.0 * 360.0 : hue.n;
        h = (((h + deg) % 360.0) + 360.0) % 360.0;
        return MathHelper.hsvToRgb((float) (h / 360.0), (float) (sat.n / 100.0), 1.0f);
    }

    public int argbShift(int alpha, double deg) {
        return ((alpha & 255) << 24) | rgbShift(deg);
    }
}
