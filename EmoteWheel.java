package pl.visualsy.plus.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.UI;
import pl.visualsy.plus.cosmetics.Emotes;

import java.util.List;

/** Radial emote picker. Click an emote (or press 1-9, 0, -, =). ESC closes. */
public class EmoteWheel extends Screen {
    private static final int SLOT = 36;
    private final int n = Emotes.LIST.size();
    private final int[] sx = new int[Emotes.LIST.size()], sy = new int[Emotes.LIST.size()];
    private long openedNs = System.nanoTime();

    public EmoteWheel() {
        super(Text.literal("Emotes"));
    }

    @Override
    public boolean shouldPause() { return false; }

    private int hovered(int mx, int my) {
        for (int i = 0; i < n; i++) {
            if (mx >= sx[i] && mx < sx[i] + SLOT && my >= sy[i] && my < sy[i] + SLOT) return i;
        }
        return -1;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        float open = UI.easeOutCubic(MathHelper.clamp((System.nanoTime() - openedNs) / 1.8e8f, 0f, 1f));
        int cx = width / 2, cy = height / 2;
        double radius = 78 * open;
        List<Emotes.Emote> list = Emotes.LIST;
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + Math.PI * 2 * i / n;
            sx[i] = (int) (cx + Math.cos(a) * radius) - SLOT / 2;
            sy[i] = (int) (cy + Math.sin(a) * radius) - SLOT / 2;
        }
        int hov = hovered(mx, my);
        UI.rrect(c, cx - 44, cy - 20, 88, 40, 10, 0xB00D0D14);
        String title = hov >= 0 ? list.get(hov).name() : "Emotes";
        UI.text(c, title, cx - UI.w(title) / 2, cy - 12, 0xFFFFFFFF, true);
        String sub = hov >= 0 ? "click to play" : "pick one";
        UI.text(c, sub, cx - UI.w(sub) / 2, cy + 2, 0xFF8C8CA2, false);
        for (int i = 0; i < n; i++) {
            Emotes.Emote e = list.get(i);
            boolean h = i == hov;
            int pad = h ? 0 : 2;
            UI.rrect(c, sx[i] + pad, sy[i] + pad, SLOT - 2 * pad, SLOT - 2 * pad, 8, h ? UI.accent(150) : 0xB0141420);
            UI.outline(c, sx[i] + pad, sy[i] + pad, SLOT - 2 * pad, SLOT - 2 * pad, 8, h ? UI.accent(255) : 0x33FFFFFF);
            float k = h ? 2.2f : 1.8f;
            int gw = (int) (UI.w(e.glyph()) * k);
            var ms = c.getMatrices();
            ms.push();
            ms.translate(sx[i] + (SLOT - gw) / 2f, sy[i] + SLOT / 2f - 4f * k, 0);
            ms.scale(k, k, 1f);
            UI.text(c, e.glyph(), 0, 0, 0xFF000000 | e.rgb(), true);
            ms.pop();
            if (i < 12) {
                String num = i < 9 ? String.valueOf(i + 1) : i == 9 ? "0" : i == 10 ? "-" : "=";
                UI.text(c, num, sx[i] + 4, sy[i] + 3, 0x88FFFFFF, false);
            }
        }
    }

    private void pick(int i) {
        if (i < 0 || i >= n) return;
        if (Modules.emotes != null) Modules.emotes.play(Emotes.LIST.get(i));
        close();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            int h = hovered((int) mx, (int) my);
            if (h >= 0) {
                pick(h);
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int idx = switch (key) {
            case GLFW.GLFW_KEY_1 -> 0;
            case GLFW.GLFW_KEY_2 -> 1;
            case GLFW.GLFW_KEY_3 -> 2;
            case GLFW.GLFW_KEY_4 -> 3;
            case GLFW.GLFW_KEY_5 -> 4;
            case GLFW.GLFW_KEY_6 -> 5;
            case GLFW.GLFW_KEY_7 -> 6;
            case GLFW.GLFW_KEY_8 -> 7;
            case GLFW.GLFW_KEY_9 -> 8;
            case GLFW.GLFW_KEY_0 -> 9;
            case GLFW.GLFW_KEY_MINUS -> 10;
            case GLFW.GLFW_KEY_EQUAL -> 11;
            default -> -1;
        };
        if (idx >= 0) {
            pick(idx);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
