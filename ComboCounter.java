package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.combat.CombatTracker;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

public class ComboCounter extends HudModule {
    private final Setting timeout = num("timeout", "Reset after (s)", 3, 1, 10, 0.5);
    private final Setting zero = bool("zero", "Show at zero", false);
    private final Setting pop = bool("pop", "Pop animation", true);
    private final Setting scale = num("scale", "Scale", 1.2, 0.8, 2.5, 0.1);
    private final Setting word = bool("word", "Show 'COMBO' label", true);
    private final Setting timer = bool("timer", "Time-left bar", true);

    public ComboCounter() {
        super("combo", "Combo Counter", "Counts your consecutive hits.", 6, 200);
        enabled = true;
        w = 60;
        h = 28;
    }

    public double timeout() { return timeout.n; }

    @Override
    public void draw(DrawContext c, float td) {
        int combo = CombatTracker.combo;
        if (combo <= 0 && !zero.b) return;
        float s = (float) scale.n;
        String num = "x" + combo;
        String lab = "COMBO";
        int bw = Math.max(UI.w(num) + 16, word.b ? UI.w(lab) + 16 : 0);
        int bh = (word.b ? 30 : 20) + (timer.b ? 4 : 0);
        w = Math.round(bw * s);
        h = Math.round(bh * s);

        long age = System.currentTimeMillis() - CombatTracker.comboChanged;
        float boost = 1f;
        if (pop.b && age < 220) boost += 0.45f * (1f - UI.easeOutCubic(age / 220f));
        // colour tiers: accent -> gold -> hot orange -> red
        int col = combo >= 30 ? 0xFFFF4040 : combo >= 15 ? 0xFFFF8A2A : combo >= 8 ? 0xFFFFC83A : UI.accent(255);

        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(s, s, 1f);
        Modules.style.panel(c, 0, 0, bw, bh);
        ms.push();
        float cx = bw / 2f, cy = word.b ? 14f : 10f;
        ms.translate(cx, cy, 0);
        ms.scale(boost, boost, 1f);
        Modules.style.text(c, num, -UI.w(num) / 2, -4, col);
        ms.pop();
        if (word.b) Modules.style.text(c, lab, (bw - UI.w(lab)) / 2, 19, 0xFFBDBDC8);
        if (timer.b && combo > 0) {
            float f = MathHelper.clamp(1f - age / (float) (timeout.n * 1000.0), 0f, 1f);
            int by = bh - 6;
            UI.rrect(c, 5, by, bw - 10, 2, 1, 0x66000000);
            int fw = Math.round((bw - 10) * f);
            if (fw > 0) UI.rrect(c, 5, by, fw, 2, 1, col);
        }
        ms.pop();
    }
}
