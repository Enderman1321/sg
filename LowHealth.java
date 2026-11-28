package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

/** Pulsing red screen edges when your health is low. */
public class LowHealth extends Module {
    private final Setting threshold = num("threshold", "Below HP", 8, 2, 20, 1);
    private final Setting strength = num("strength", "Intensity %", 60, 10, 100, 5);

    public LowHealth() {
        super("lowhealth", "Low Health Warning", "Pulsing red edges when your HP is low.", Category.HUD);
        enabled = true;
    }

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (hp > threshold.n || hp <= 0) return;
        float sev = 1f - (float) (hp / threshold.n);
        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / (260.0 - 120.0 * sev));
        int a = (int) (Math.min(1f, 0.35f + sev) * pulse * strength.n / 100.0 * 200);
        if (a < 4) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int edge = (a << 24) | 0xE01010;
        int eh = h / 4, ew = w / 5;
        c.fillGradient(0, 0, w, eh, edge, 0x00E01010);
        c.fillGradient(0, h - eh, w, h, 0x00E01010, edge);
        UI.hgrad(c, 0, eh, ew, h - 2 * eh, edge, 0x00E01010);
        UI.hgrad(c, w - ew, eh, ew, h - 2 * eh, 0x00E01010, edge);
    }
}
