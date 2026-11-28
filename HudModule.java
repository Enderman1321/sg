package pl.visualsy.plus.hud;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Module;

/** A draggable HUD element. x/y/w/h are in GUI pixels. */
public abstract class HudModule extends Module {
    public int x, y, w = 100, h = 20;
    private final int defX, defY;

    protected HudModule(String id, String name, String desc, int x, int y) {
        super(id, name, desc, Category.HUD);
        this.x = this.defX = x;
        this.y = this.defY = y;
    }

    protected static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public abstract void draw(DrawContext c, float td);

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = mc();
        if (mc.player == null) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        x = Math.max(0, Math.min(x, Math.max(0, sw - w)));
        y = Math.max(0, Math.min(y, Math.max(0, sh - h)));
        draw(c, td);
    }

    @Override
    public JsonObject save(boolean diffOnly) {
        JsonObject o = super.save(diffOnly);
        if (!diffOnly || x != defX || y != defY) {
            o.addProperty("x", x);
            o.addProperty("y", y);
        }
        return o;
    }

    @Override
    public void load(JsonObject o) {
        super.load(o);
        try {
            if (o.has("x")) x = o.get("x").getAsInt();
            if (o.has("y")) y = o.get("y").getAsInt();
        } catch (Exception ignored) {
        }
    }

    public void resetPos() {
        x = defX;
        y = defY;
    }

    @Override
    public void resetAll() {
        super.resetAll();
        x = defX;
        y = defY;
    }
}
