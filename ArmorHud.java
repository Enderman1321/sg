package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

public class ArmorHud extends HudModule {
    private final Setting percent = bool("percent", "Show durability %", true);
    private final Setting offhand = bool("offhand", "Show offhand item", true);

    public ArmorHud() {
        super("armorhud", "Armor HUD", "Your armor with durability.", 6, 72);
        enabled = true;
        w = 90;
        h = 30;
    }

    @Override
    public void draw(DrawContext c, float td) {
        var p = mc().player;
        ItemStack[] items = {
                p.getEquippedStack(EquipmentSlot.HEAD), p.getEquippedStack(EquipmentSlot.CHEST),
                p.getEquippedStack(EquipmentSlot.LEGS), p.getEquippedStack(EquipmentSlot.FEET),
                p.getOffHandStack()
        };
        int n = offhand.b ? 5 : 4;
        w = 8 + n * 22;
        h = percent.b ? 32 : 24;
        Modules.style.panel(c, x, y, w, h);
        for (int i = 0; i < n; i++) {
            int ix = x + 6 + i * 22;
            UI.rrect(c, ix - 1, y + 3, 18, 18, 3, 0x22FFFFFF);
            ItemStack s = items[i];
            if (s.isEmpty()) continue;
            c.drawItem(s, ix, y + 4);
            c.drawStackOverlay(mc().textRenderer, s, ix, y + 4);
            if (percent.b && s.isDamageable() && s.getMaxDamage() > 0) {
                int pct = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
                String t = pct + "%";
                int col = 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(pct / 100f * 0.33f, 0.75f, 1f);
                Modules.style.text(c, t, ix + 8 - UI.w(t) / 2, y + 22, col);
            }
        }
    }
}
