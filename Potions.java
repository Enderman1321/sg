package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Potions extends HudModule {
    private final Setting level = bool("level", "Show level", true);
    private final Setting timer = bool("timer", "Show time", true);
    private final Setting colored = bool("colored", "Coloured dot", true);
    private final Setting bars = bool("bars", "Remaining-time bars", true);
    private final Setting sort = mode("sort", "Sort by", 0, "Time left", "Name");

    private final Map<Object, Integer> maxDur = new HashMap<>();

    public Potions() {
        super("potions", "Potions", "Active status effects with timers.", 10000, 6);
        enabled = true;
        w = 110;
        h = 20;
    }

    private static String fmt(StatusEffectInstance e) {
        if (e.isInfinite()) return "inf";
        int sec = e.getDuration() / 20;
        return (sec / 60) + ":" + String.format("%02d", sec % 60);
    }

    @Override
    public void draw(DrawContext c, float td) {
        List<StatusEffectInstance> list = new ArrayList<>(mc().player.getStatusEffects());
        if (list.isEmpty()) {
            maxDur.clear();
            return;
        }
        Comparator<StatusEffectInstance> cmp = sort.mode == 0
                ? Comparator.comparingInt(StatusEffectInstance::getDuration).reversed()
                : Comparator.comparing(e -> e.getEffectType().value().getName().getString());
        list.sort(cmp);

        int n = list.size();
        String[] left = new String[n], right = new String[n];
        int[] col = new int[n];
        float[] frac = new float[n];
        boolean[] low = new boolean[n];
        Set<Object> active = new HashSet<>();
        int lw = 0, rw = 0;
        for (int i = 0; i < n; i++) {
            StatusEffectInstance e = list.get(i);
            String nm = e.getEffectType().value().getName().getString();
            if (level.b && e.getAmplifier() > 0) nm += " " + (e.getAmplifier() + 1);
            left[i] = nm;
            right[i] = timer.b ? fmt(e) : "";
            col[i] = 0xFF000000 | e.getEffectType().value().getColor();
            lw = Math.max(lw, UI.w(nm));
            rw = Math.max(rw, UI.w(right[i]));

            Object key = e.getEffectType();
            active.add(key);
            int max = maxDur.merge(key, e.getDuration(), Math::max);
            frac[i] = e.isInfinite() ? 1f : MathHelper.clamp(e.getDuration() / (float) Math.max(1, max), 0f, 1f);
            low[i] = !e.isInfinite() && e.getDuration() < 100;
        }
        maxDur.keySet().retainAll(active);

        int rowH = bars.b ? 14 : 11;
        w = 12 + (colored.b ? 8 : 0) + lw + (timer.b ? 10 + rw : 0);
        h = 8 + n * rowH - (bars.b ? 2 : 0);
        Modules.style.panel(c, x, y, w, h);
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 130.0);
        for (int i = 0; i < n; i++) {
            int ly = y + 5 + i * rowH;
            int tx = x + 6;
            int textCol = low[i] ? UI.mix(0xFFFFFFFF, 0xFFFF5F5F, pulse) : 0xFFFFFFFF;
            if (colored.b) {
                UI.rrect(c, tx, ly + 1, 5, 5, 2, col[i]);
                tx += 8;
            }
            Modules.style.text(c, left[i], tx, ly, textCol);
            if (timer.b) {
                Modules.style.text(c, right[i], x + w - 6 - UI.w(right[i]), ly,
                        low[i] ? textCol : 0xFFBDBDC8);
            }
            if (bars.b) {
                int bx = x + 6, bw = w - 12;
                c.fill(bx, ly + 10, bx + bw, ly + 11, 0x55000000);
                int fw = Math.round(bw * frac[i]);
                if (fw > 0) UI.hgrad(c, bx, ly + 10, fw, 1, UI.mix(col[i], 0xFF000000, 0.35f), col[i]);
            }
        }
    }
}
