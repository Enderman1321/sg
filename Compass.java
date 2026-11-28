package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

/** Heading strip at the top of the screen (N / NE / E ...). */
public class Compass extends Module {
    private static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private final Setting width = num("width", "Width", 200, 120, 400, 10);
    private final Setting top = num("top", "Distance from top", 6, 0, 60, 1);
    private final Setting degrees = bool("degrees", "Show heading number", true);

    public Compass() {
        super("compass", "Compass", "Heading strip at the top of the screen.", Category.HUD);
        enabled = true;
    }

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        float bearing = ((mc.player.getYaw() + 180f) % 360f + 360f) % 360f;
        int wpx = (int) width.n, half = wpx / 2, ty = (int) top.n;
        int cx = c.getScaledWindowWidth() / 2;
        float ppd = 1.6f, range = half / ppd;
        Modules.style.panel(c, cx - half, ty, wpx, 20);
        int start = (int) Math.floor((bearing - range) / 15f) * 15;
        int end = (int) (bearing + range);
        for (int deg = start; deg <= end; deg += 15) {
            float d = deg - bearing;
            int px = cx + Math.round(d * ppd);
            if (Math.abs(px - cx) > half - 8) continue;
            float f = 1f - Math.abs(d) / range;
            int a = (int) (255 * Math.max(0f, f));
            if (a < 12) continue;
            int nd = ((deg % 360) + 360) % 360;
            if (nd % 45 == 0) {
                String l = DIRS[nd / 45];
                int col = nd == 0 ? 0xFFFF5F5F : 0xFFFFFFFF;
                UI.text(c, l, px - UI.w(l) / 2, ty + 5, UI.alpha(col, a / 255f), true);
            } else {
                c.fill(px, ty + 8, px + 1, ty + 12, UI.alpha(0xFFFFFFFF, a / 400f));
            }
        }
        // centre marker
        c.fill(cx, ty + 15, cx + 1, ty + 19, UI.accent(255));
        c.fill(cx - 1, ty + 17, cx + 2, ty + 19, UI.accent(255));
        if (degrees.b) {
            String s = String.valueOf(Math.round(bearing) % 360);
            UI.text(c, s, cx - UI.w(s) / 2, ty + 23, 0xFFBDBDC8, true);
        }
    }
}
