package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class NearbyPlayers extends HudModule {
    private final Setting range = num("range", "Range (m)", 40, 10, 128, 5);
    private final Setting max = num("max", "Max players", 5, 1, 10, 1);

    public NearbyPlayers() {
        super("nearby", "Nearby Players", "Closest players with HP and distance.", 10000, 360);
        w = 120;
        h = 18;
    }

    @Override
    public void draw(DrawContext c, float td) {
        var me = mc().player;
        List<AbstractClientPlayerEntity> l = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc().world.getPlayers()) {
            if (p != me && me.distanceTo(p) <= range.n) l.add(p);
        }
        if (l.isEmpty()) return;
        l.sort(Comparator.comparingDouble(me::distanceTo));
        int n = Math.min(l.size(), (int) max.n);
        String[] a = new String[n], b = new String[n];
        int[] col = new int[n];
        int aw = 0, bw = 0;
        for (int i = 0; i < n; i++) {
            AbstractClientPlayerEntity p = l.get(i);
            a[i] = p.getName().getString();
            b[i] = String.format(Locale.ROOT, "%.0f HP  %.0fm", p.getHealth() + p.getAbsorptionAmount(), me.distanceTo(p));
            col[i] = 0xFF000000 | MathHelper.hsvToRgb(0.33f * MathHelper.clamp(p.getHealth() / p.getMaxHealth(), 0f, 1f), 0.75f, 1f);
            aw = Math.max(aw, UI.w(a[i]));
            bw = Math.max(bw, UI.w(b[i]));
        }
        w = aw + bw + 26;
        h = 8 + n * 11;
        Modules.style.panel(c, x, y, w, h);
        for (int i = 0; i < n; i++) {
            int ly = y + 5 + i * 11;
            Modules.style.text(c, a[i], x + 7, ly, 0xFFFFFFFF);
            Modules.style.text(c, b[i], x + w - 7 - UI.w(b[i]), ly, col[i]);
        }
    }
}
