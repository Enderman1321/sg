package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayList;
import java.util.List;

public class Watermark extends HudModule {
    private final Setting name = bool("name", "Show name", true);
    private final Setting fps = bool("fps", "Show FPS", true);
    private final Setting ping = bool("ping", "Show ping", true);

    public Watermark() {
        super("watermark", "Watermark", "Client name with FPS and ping.", 6, 6);
        enabled = true;
        h = 18;
    }

    /** green -> yellow -> red depending on how "bad" the value is. */
    private static int level(double v, double good, double ok) {
        if (v <= good) return 0xFF7DFF8A;
        if (v <= ok) return 0xFFFFD84A;
        return 0xFFFF5F5F;
    }

    @Override
    public void draw(DrawContext c, float td) {
        MinecraftClient mc = mc();
        List<String> parts = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        if (name.b) {
            parts.add(mc.player.getName().getString());
            cols.add(0xFFE8E8F0);
        }
        if (fps.b) {
            int f = mc.getCurrentFps();
            parts.add(f + " FPS");
            cols.add(f >= 100 ? 0xFF7DFF8A : f >= 50 ? 0xFFFFD84A : 0xFFFF5F5F);
        }
        if (ping.b && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) {
                parts.add(e.getLatency() + " ms");
                cols.add(level(e.getLatency(), 60, 140));
            }
        }
        String brand = "Visualsy+";
        String sep = "  |  ";
        int sepW = UI.w(sep);
        int tw = UI.w(brand);
        for (String p : parts) tw += sepW + UI.w(p);
        w = tw + 14;
        h = 18;
        Modules.style.panel(c, x, y, w, h);
        int cx = x + 7;
        UI.gradText(c, brand, cx, y + 5, true);
        cx += UI.w(brand);
        for (int i = 0; i < parts.size(); i++) {
            Modules.style.text(c, sep, cx, y + 5, 0xFF4E4E62);
            cx += sepW;
            Modules.style.text(c, parts.get(i), cx, y + 5, cols.get(i));
            cx += UI.w(parts.get(i));
        }
    }
}
