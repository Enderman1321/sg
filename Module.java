package pl.visualsy.plus.core;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public enum Category {
        COMBAT("Combat"), HUD("HUD"), ANIMATIONS("Animations"), SOUND("Sound"), WORLD("World"), CLIENT("Client"), COSMETICS("Cosmetics"), SETTINGS("Settings");
        public final String label;
        Category(String label) { this.label = label; }
    }

    public final String id, name, desc;
    public final Category cat;
    public boolean enabled;
    public boolean defEnabled;
    public final List<Setting> settings = new ArrayList<>();

    protected Module(String id, String name, String desc, Category cat) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.cat = cat;
    }

    protected Setting bool(String id, String label, boolean def) {
        Setting s = Setting.bool(id, label, def);
        settings.add(s);
        return s;
    }

    protected Setting num(String id, String label, double def, double min, double max, double step) {
        Setting s = Setting.num(id, label, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected Setting mode(String id, String label, int def, String... modes) {
        Setting s = Setting.mode(id, label, def, modes);
        settings.add(s);
        return s;
    }

    protected ColorSet color(String id, String label, double hue) {
        return color(id, label, hue, 100);
    }

    protected ColorSet color(String id, String label, double hue, double sat) {
        return new ColorSet(
                bool(id + "_rb", label + " rainbow", false),
                num(id + "_h", label + " hue", hue, 0, 360, 1),
                num(id + "_s", label + " saturation", sat, 0, 100, 1));
    }

    public void toggle() { enabled = !enabled; }

    // hooks (all optional)
    public void onTick(MinecraftClient mc) {}
    public void onWorld(WorldRenderContext ctx, float td) {}
    public void onHud(DrawContext c, float td) {}
    public void onHit(LivingEntity e) {}
    public void onDamage(LivingEntity e, float dmg) {}
    public void onKill(LivingEntity e) {}

    public JsonObject save(boolean diffOnly) {
        JsonObject o = new JsonObject();
        if (!diffOnly || enabled != defEnabled) o.addProperty("on", enabled);
        for (Setting s : settings) {
            if (!diffOnly || !s.isDefault()) o.add(s.id, s.toJson());
        }
        return o;
    }

    public void load(JsonObject o) {
        if (o.has("on")) {
            try { enabled = o.get("on").getAsBoolean(); } catch (Exception ignored) {}
        }
        for (Setting s : settings) {
            if (o.has(s.id)) s.fromJson(o.get(s.id));
        }
    }

    public void resetAll() {
        enabled = defEnabled;
        for (Setting s : settings) s.reset();
    }
}
