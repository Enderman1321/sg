package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

/** Ring around the crosshair showing the attack cooldown. Not draggable (always centred). */
public class CooldownRing extends Module {
    private final Setting radius = num("radius", "Radius", 12, 6, 30, 1);
    private final Setting thick = num("thick", "Thickness", 2, 1, 4, 1);
    private final Setting colorMode = mode("colormode", "Colour", 0, "Gradient", "Accent");
    private final Setting always = bool("always", "Always visible", false);
    private final Setting glow = bool("glow", "Glow", true);

    public CooldownRing() {
        super("cooldownring", "Cooldown Ring", "Attack cooldown as a ring around the crosshair.", Category.HUD);
    }

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return;
        float pr = MathHelper.clamp(mc.player.getAttackCooldownProgress(0f), 0f, 1f);
        if (pr >= 1f && !always.b) return;
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        int r = (int) radius.n, th = (int) thick.n;
        int n = Math.max(64, r * 12);
        int base = colorMode.mode == 0 ? (0xFF000000 | MathHelper.hsvToRgb(0.33f * pr, 0.85f, 1f)) : UI.accent(255);
        int tip = (int) (pr * n);
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + Math.PI * 2 * i / n;
            int px = cx + (int) Math.round(Math.cos(a) * r) - th / 2;
            int py = cy + (int) Math.round(Math.sin(a) * r) - th / 2;
            if (i < tip) {
                int col = colorMode.mode == 0 ? base : UI.mix(UI.accent(255), UI.accent2(255), i / (float) n);
                if (glow.b) c.fill(px - 1, py - 1, px + th + 1, py + th + 1, UI.alpha(col, 0.14f));
                c.fill(px, py, px + th, py + th, col);
            } else {
                c.fill(px, py, px + th, py + th, 0x2CFFFFFF);
            }
        }
        // bright dot at the leading edge
        if (tip > 0 && tip < n) {
            double a = -Math.PI / 2 + Math.PI * 2 * tip / n;
            int px = cx + (int) Math.round(Math.cos(a) * r) - th / 2;
            int py = cy + (int) Math.round(Math.sin(a) * r) - th / 2;
            c.fill(px - 1, py - 1, px + th + 1, py + th + 1, 0xFFFFFFFF);
        }
    }
}
