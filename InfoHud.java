package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.Locale;

public class InfoHud extends HudModule {
    private final Setting coords = bool("coords", "Coordinates", true);
    private final Setting facing = bool("facing", "Facing direction", true);
    private final Setting speed = bool("speed", "Speed (blocks/s)", true);

    public InfoHud() {
        super("infohud", "Info HUD", "Coordinates, direction and speed.", 6, 28);
        enabled = true;
        w = 110;
        h = 20;
    }

    @Override
    public void draw(DrawContext c, float td) {
        var p = mc().player;
        String[] l = new String[3];
        int n = 0;
        if (coords.b) l[n++] = String.format(Locale.ROOT, "XYZ  %d  %d  %d", (int) Math.floor(p.getX()), (int) Math.floor(p.getY()), (int) Math.floor(p.getZ()));
        if (facing.b) {
            String f = p.getHorizontalFacing().asString();
            l[n++] = "Facing  " + Character.toUpperCase(f.charAt(0)) + f.substring(1);
        }
        if (speed.b) l[n++] = String.format(Locale.ROOT, "Speed  %.1f b/s", p.getVelocity().horizontalLength() * 20.0);
        if (n == 0) return;
        int mw = 0;
        for (int i = 0; i < n; i++) mw = Math.max(mw, UI.w(l[i]));
        w = mw + 14;
        h = 6 + n * 11;
        Modules.style.panel(c, x, y, w, h);
        for (int i = 0; i < n; i++) {
            int sp = l[i].indexOf("  ");
            String key = l[i].substring(0, sp), val = l[i].substring(sp + 2);
            Modules.style.text(c, key, x + 7, y + 5 + i * 11, UI.accent(255));
            Modules.style.text(c, val, x + 7 + UI.w(key + "  "), y + 5 + i * 11, 0xFFFFFFFF);
        }
    }
}
