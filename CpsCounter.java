package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayDeque;

public class CpsCounter extends HudModule {
    private final Setting right = bool("right", "Show right click", true);
    private final ArrayDeque<Long> l = new ArrayDeque<>(), r = new ArrayDeque<>();
    private boolean wl, wr;

    public CpsCounter() {
        super("cps", "CPS Counter", "Clicks per second.", 6, 130);
        enabled = true;
        w = 70;
        h = 18;
    }

    private static int count(ArrayDeque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }

    @Override
    public void draw(DrawContext c, float td) {
        long now = System.currentTimeMillis();
        boolean pl = mc().options.attackKey.isPressed(), pr = mc().options.useKey.isPressed();
        if (pl && !wl) l.addLast(now);
        if (pr && !wr) r.addLast(now);
        wl = pl;
        wr = pr;
        int cl = count(l, now), cr = count(r, now);
        String s = right.b ? cl + " | " + cr + " CPS" : cl + " CPS";
        w = UI.w(s) + 14;
        h = 18;
        Modules.style.panel(c, x, y, w, h);
        Modules.style.text(c, s, x + 7, y + 5, cl >= 12 ? 0xFFFFD84A : 0xFFFFFFFF);
    }
}
