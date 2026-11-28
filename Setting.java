package pl.visualsy.plus.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

public class Setting {
    public enum Type { BOOL, NUM, MODE }

    public final String id, label;
    public final Type type;
    public boolean b;
    public double n, min, max, step;
    public int mode;
    public String[] modes;
    private boolean defB;
    private double defN;
    private int defMode;

    private Setting(String id, String label, Type type) {
        this.id = id;
        this.label = label;
        this.type = type;
    }

    public static Setting bool(String id, String label, boolean def) {
        Setting s = new Setting(id, label, Type.BOOL);
        s.b = s.defB = def;
        return s;
    }

    public static Setting num(String id, String label, double def, double min, double max, double step) {
        Setting s = new Setting(id, label, Type.NUM);
        s.n = s.defN = def;
        s.min = min;
        s.max = max;
        s.step = step;
        return s;
    }

    public static Setting mode(String id, String label, int def, String... modes) {
        Setting s = new Setting(id, label, Type.MODE);
        s.mode = s.defMode = def;
        s.modes = modes;
        return s;
    }

    public String modeName() {
        return modes[MathHelper.clamp(mode, 0, modes.length - 1)];
    }

    public double fraction() {
        return (n - min) / (max - min);
    }

    public void setFraction(double f) {
        f = MathHelper.clamp(f, 0.0, 1.0);
        double v = min + (max - min) * f;
        if (step > 0) v = Math.round(v / step) * step;
        n = MathHelper.clamp(v, min, max);
    }

    public String display() {
        return switch (type) {
            case BOOL -> b ? "ON" : "OFF";
            case NUM -> step >= 1 ? String.valueOf((int) Math.round(n))
                    : String.format(Locale.ROOT, step < 0.1 ? "%.2f" : "%.1f", n);
            case MODE -> modeName();
        };
    }

    public boolean isDefault() {
        return switch (type) {
            case BOOL -> b == defB;
            case NUM -> n == defN;
            case MODE -> mode == defMode;
        };
    }

    public void reset() {
        b = defB;
        n = defN;
        mode = defMode;
    }

    public JsonElement toJson() {
        return switch (type) {
            case BOOL -> new JsonPrimitive(b);
            case NUM -> new JsonPrimitive(n);
            case MODE -> new JsonPrimitive(mode);
        };
    }

    public void fromJson(JsonElement e) {
        try {
            switch (type) {
                case BOOL -> b = e.getAsBoolean();
                case NUM -> n = MathHelper.clamp(e.getAsDouble(), min, max);
                case MODE -> mode = MathHelper.clamp(e.getAsInt(), 0, modes.length - 1);
            }
        } catch (Exception ignored) {
        }
    }
}
