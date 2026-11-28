package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.combat.CombatTracker;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.Locale;

public class TargetHud extends HudModule {
    private final Setting layout = mode("layout", "Layout", 0, "Classic", "Compact", "Modern");
    private final Setting head = bool("head", "Show head", true);
    private final Setting armor = bool("armor", "Show armor & hand item", true);
    private final Setting dist = bool("dist", "Show distance", true);
    private final Setting hpText = bool("hptext", "Show HP number", true);
    private final Setting absorb = bool("absorb", "Show absorption", true);
    private final Setting hpColor = mode("hpcolor", "Bar colour", 0, "Gradient", "Accent");
    private final Setting anim = bool("anim", "Animated bar + pop-in", true);
    private final Setting trail = bool("trail", "Damage trail", true);
    private final Setting onLook = bool("look", "Show when looking at someone", true);
    private final Setting playersOnly = bool("players", "Players only", false);
    private final Setting hold = num("hold", "Hold time (s)", 3, 0.5, 10, 0.5);
    private final Setting range = num("range", "Range (m)", 12, 3, 64, 1);
    private final Setting scale = num("scale", "Scale", 1.0, 0.6, 1.6, 0.1);

    private float shownHp = -1, trailHp = -1, appear;
    private LivingEntity lastT;
    private long lastNs;

    public TargetHud() {
        super("targethud", "Target HUD", "Health, armor and distance of your current target.", 10000, 120);
        enabled = true;
        w = 150;
        h = 50;
    }

    private LivingEntity pick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        LivingEntity t = CombatTracker.target;
        if (t != null && (!t.isAlive() || t.isRemoved() || now - CombatTracker.targetTime > hold.n * 1000
                || mc.player.distanceTo(t) > range.n)) t = null;
        if (t == null && onLook.b && mc.targetedEntity instanceof LivingEntity le
                && mc.player.distanceTo(le) <= range.n) t = le;
        if (t != null && playersOnly.b && !(t instanceof PlayerEntity)) t = null;
        return t;
    }

    private static int hpRgb(float frac) {
        return 0xFF000000 | MathHelper.hsvToRgb(0.33f * MathHelper.clamp(frac, 0f, 1f), 0.75f, 1f);
    }

    @Override
    public void draw(DrawContext c, float td) {
        MinecraftClient mc = mc();
        long ns = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (ns - lastNs) / 1.0e9f);
        lastNs = ns;

        LivingEntity t = pick(mc);
        if (t == null) {
            shownHp = -1;
            trailHp = -1;
            lastT = null;
            appear = 0f;
            return;
        }
        if (t != lastT) {
            lastT = t;
            appear = 0f;
            shownHp = -1;
            trailHp = -1;
        }
        appear = Math.min(1f, appear + dt * 5.5f);

        float s = (float) scale.n;
        int pad = 6;
        boolean hd = head.b && t instanceof AbstractClientPlayerEntity;
        int hs = hd ? 32 : 0;
        int tx = pad + (hd ? hs + 6 : 0);
        int lay = layout.mode;
        int cw = lay == 1 ? 84 : 112;
        int bw = tx + cw + pad;
        int barH = lay == 2 ? 8 : lay == 1 ? 4 : 6;
        int ny = 6, by = ny + 11, iy = by + barH + 3;
        boolean info = lay != 1 && (hpText.b || dist.b);
        int bh = Math.max(hs + pad * 2, (info ? iy + 9 : by + barH) + pad);
        int armorY = bh;
        if (armor.b) bh += 20;
        w = Math.round(bw * s);
        h = Math.round(bh * s);

        float max = Math.max(1f, t.getMaxHealth());
        float hp = MathHelper.clamp(t.getHealth(), 0f, max);
        if (shownHp < 0 || !anim.b) {
            shownHp = hp;
            trailHp = hp;
        } else {
            shownHp += (hp - shownHp) * (1f - (float) Math.exp(-dt * 14f));
            if (trailHp < shownHp) trailHp = shownHp;
            else trailHp += (shownHp - trailHp) * (1f - (float) Math.exp(-dt * 2.2f));
        }
        float frac = MathHelper.clamp(shownHp / max, 0f, 1f);
        float tfrac = MathHelper.clamp(trailHp / max, 0f, 1f);

        float pop = anim.b ? 0.75f + 0.25f * UI.easeOutBack(appear) : 1f;

        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(s, s, 1f);
        ms.translate(bw / 2f, bh / 2f, 0);
        ms.scale(pop, pop, 1f);
        ms.translate(-bw / 2f, -bh / 2f, 0);

        Modules.style.panel(c, 0, 0, bw, bh);
        if (hd) {
            UI.rrect(c, pad - 1, pad - 1, hs + 2, hs + 2, 3, UI.accent(210));
            PlayerSkinDrawer.draw(c, ((AbstractClientPlayerEntity) t).getSkinTextures(), pad, pad, 32);
        }

        String name = t.getName().getString();
        if (name.length() > 16) name = name.substring(0, 16);
        Modules.style.text(c, name, tx, ny, 0xFFFFFFFF);
        if (lay == 1 && hpText.b) {
            String r = String.format(Locale.ROOT, "%.1f", shownHp);
            Modules.style.text(c, r, tx + cw - UI.w(r), ny, hpRgb(frac));
        }

        int rr = Math.min(2, barH / 2);
        UI.rrect(c, tx, by, cw, barH, rr, 0x99000000);
        int fw = Math.round(cw * frac);
        int tw = Math.round(cw * tfrac);
        int col = hpColor.mode == 0 ? hpRgb(frac) : UI.accent(255);
        if (trail.b && tw > fw) UI.rrect(c, tx, by, tw, barH, rr, UI.alpha(UI.mix(col, 0xFFFFFFFF, 0.65f), 0.75f));
        if (fw > 0) {
            if (hpColor.mode == 0) {
                UI.rrectGrad(c, tx, by, fw, barH, rr, UI.mix(col, 0xFFFFFFFF, 0.25f), UI.mix(col, 0xFF000000, 0.25f));
            } else {
                UI.rrectGrad(c, tx, by, fw, barH, rr, UI.accent(255), UI.accent2(255));
            }
            if (fw > 2 * rr + 1) c.fill(tx + rr, by, tx + fw - rr, by + 1, 0x44FFFFFF);
        }
        for (int k = 1; k <= 3; k++) c.fill(tx + cw * k / 4, by, tx + cw * k / 4 + 1, by + barH, 0x38000000);
        float ab = t.getAbsorptionAmount();
        if (absorb.b && ab > 0) {
            int aw = Math.round(cw * Math.min(1f, ab / max));
            UI.rrect(c, tx + cw - aw, by, aw, barH, 1, 0xDDFFD42A);
        }

        if (info) {
            int ix = tx;
            if (hpText.b) {
                String hs2 = String.format(Locale.ROOT, "%.1f HP", shownHp);
                Modules.style.text(c, hs2, ix, iy, hpRgb(frac));
                ix += UI.w(hs2);
            }
            if (dist.b) {
                String d = (hpText.b ? "  |  " : "") + String.format(Locale.ROOT, "%.1fm", mc.player.distanceTo(t));
                Modules.style.text(c, d, ix, iy, 0xFFBDBDC8);
            }
        }

        if (armor.b) {
            ItemStack[] items = {
                    t.getEquippedStack(EquipmentSlot.HEAD), t.getEquippedStack(EquipmentSlot.CHEST),
                    t.getEquippedStack(EquipmentSlot.LEGS), t.getEquippedStack(EquipmentSlot.FEET),
                    t.getMainHandStack()
            };
            for (int i = 0; i < items.length; i++) {
                int ix = pad + i * 18;
                UI.rrect(c, ix - 1, armorY, 18, 18, 3, items[i].isEmpty() ? 0x14FFFFFF : 0x26FFFFFF);
                if (items[i].isEmpty()) continue;
                c.drawItem(items[i], ix, armorY + 1);
                c.drawStackOverlay(mc.textRenderer, items[i], ix, armorY + 1);
            }
        }
        ms.pop();
    }
}
