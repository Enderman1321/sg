package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import pl.visualsy.plus.combat.CombatTracker;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.UI;

public class SessionStats extends HudModule {
    private int hits, kills, best;

    public SessionStats() {
        super("stats", "Session Stats", "Hits, kills and best combo this session.", 6, 152);
        w = 90;
        h = 40;
    }

    @Override
    public void onHit(LivingEntity e) { hits++; }

    @Override
    public void onKill(LivingEntity e) { kills++; }

    @Override
    public void draw(DrawContext c, float td) {
        best = Math.max(best, CombatTracker.combo);
        String[] k = {"Hits", "Kills", "Best combo"};
        String[] v = {String.valueOf(hits), String.valueOf(kills), "x" + best};
        int kw = 0, vw = 0;
        for (int i = 0; i < 3; i++) {
            kw = Math.max(kw, UI.w(k[i]));
            vw = Math.max(vw, UI.w(v[i]));
        }
        w = kw + vw + 24;
        h = 8 + 3 * 11;
        Modules.style.panel(c, x, y, w, h);
        for (int i = 0; i < 3; i++) {
            Modules.style.text(c, k[i], x + 7, y + 5 + i * 11, 0xFFBDBDC8);
            Modules.style.text(c, v[i], x + w - 7 - UI.w(v[i]), y + 5 + i * 11, UI.accent(255));
        }
    }
}
