package pl.visualsy.plus.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.plus.core.ConfigManager;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;
import pl.visualsy.plus.hud.HudModule;
import pl.visualsy.plus.music.MediaBridge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;

public class ClickGui extends Screen {
    private static final int MAX_W = 600, MAX_H = 350, SIDE = 46;
    private static final String[] TABS = {"Combat", "HUD", "Animations", "Sound", "World", "Client", "Cosmetics", "Music", "Configs", "Click GUI"};
    private static final String[] ICON = {"C", "H", "A", "S", "W", "L", "K", "M", "F", "G"};
    private static final String[] SUB = {
            "Hit effects, kills, target marks", "On-screen elements", "Swing and camera",
            "Hit and kill sounds", "Particles, sky and light", "Performance",
            "Wings, capes, ears, tails, emotes", "Now playing from Spotify", "Save, load and share", "GUI font and colour"};
    private static final int MUSIC_TAB = 7, CONFIG_TAB = 8;
    private int W = MAX_W, H = MAX_H;

    private static class Row {
        int x, y, w, h;
        boolean content;
        String tip;
        Runnable left, right;
        DoubleConsumer drag, wheel;

        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Set<Module> open = new HashSet<>();
    private final Map<Object, Float> anim = new HashMap<>();
    private long lastNs;
    private float dt = 0.016f;
    private int tab = 0;
    private double scroll = 0, scrollTarget = 0;
    private float openAnim = 0f;
    private String query = "";
    private int contentH, cTop, cBottom;
    private Row dragging;
    private String status = "";
    private long statusAt;
    private float spin = 0f;
    private int tipTab = -1, tipY = 0;

    public ClickGui() {
        super(Text.literal("Visualsy+"));
    }

    @Override
    public boolean shouldPause() { return false; }

    private Row add(int x, int y, int w, int h, boolean content) {
        Row r = new Row();
        r.x = x; r.y = y; r.w = w; r.h = h; r.content = content;
        rows.add(r);
        return r;
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean inView(int mx, int my, int x, int y, int w, int h) {
        return over(mx, my, x, y, w, h) && my >= cTop && my <= cBottom;
    }

    private void status(String s) {
        status = s;
        statusAt = System.currentTimeMillis();
    }

    /** Smooth 0..1 value that eases towards the target state. */
    private float an(Object key, boolean on) {
        float v = anim.getOrDefault(key, on ? 1f : 0f);
        v = MathHelper.clamp(v + (on ? dt : -dt) * 9f, 0f, 1f);
        anim.put(key, v);
        return v;
    }

    private static int mix(int a, int b, float t) {
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    private boolean matches(Module m) {
        String q = query.toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q)) return true;
        for (Setting st : m.settings) if (st.label.toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    private static String tail(String s, int maxW) {
        while (s.length() > 1 && UI.w(s) > maxW) s = s.substring(1);
        return s;
    }

    private static String fit(String s, int maxW) {
        if (UI.w(s) <= maxW) return s;
        while (s.length() > 1 && UI.w(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    /** Transparent look: no blur / heavy darkening, only a light dim so the game stays visible. */
    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x38000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long ns = System.nanoTime();
        dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (ns - lastNs) / 1.0e9f);
        lastNs = ns;

        super.render(c, mx, my, delta);
        rows.clear();
        tipTab = -1;
        W = Math.min(MAX_W, width - 12);
        H = Math.min(MAX_H, height - 12);
        openAnim = Math.min(1f, openAnim + dt * 5.5f);
        float oe = UI.easeOutCubic(openAnim);
        int x0 = (width - W) / 2, y0 = (height - H) / 2 + (int) ((1f - oe) * 16f);

        // ---- window: black glass
        UI.shadow(c, x0, y0, W, H, 8, 4, 46);
        UI.rrect(c, x0, y0, W, H, 8, 0x9E000000);
        c.fillGradient(x0 + 2, y0 + 2, x0 + W - 2, y0 + 70, UI.accent(18), 0x00000000);
        UI.outline(c, x0, y0, W, H, 8, 0x30FFFFFF);
        UI.rect(c, x0 + SIDE, y0 + 10, 1, H - 20, 0x20FFFFFF);

        // ---- sidebar: logo + icon tabs
        UI.rrectGrad(c, x0 + 11, y0 + 10, 24, 24, 7, UI.accent(255), UI.accent2(255));
        UI.text(c, "V+", x0 + 11 + (24 - UI.w("V+")) / 2, y0 + 18, 0xFFFFFFFF, true);

        int n = TABS.length;
        int step = Math.max(18, Math.min(28, (H - 52 - 40) / n));
        int ty = y0 + 46;
        for (int i = 0; i < n; i++) {
            if (i == MUSIC_TAB || i == CONFIG_TAB) ty += 4;
            int bx = x0 + 6, bw = SIDE - 12, bh = step - 2;
            boolean sel = i == tab, hov = over(mx, my, bx, ty, bw, bh);
            float se = an("tab" + i, sel), he = an("tabh" + i, hov);
            UI.rrect(c, bx, ty, bw, bh, 6, mix(mix(0x00FFFFFF, 0x18FFFFFF, he), 0x30FFFFFF, se));
            UI.rect(c, bx, ty + bh / 2 - (int) (5 * se), 2, (int) (10 * se), UI.accent(255));
            UI.text(c, ICON[i], bx + (bw - UI.w(ICON[i])) / 2, ty + (bh - 8) / 2,
                    mix(0xFF8C8C96, 0xFFFFFFFF, Math.max(se, he * 0.7f)), false);
            final int idx = i;
            add(bx, ty, bw, bh, false).left = () -> { tab = idx; scroll = 0; scrollTarget = 0; };
            if (hov) { tipTab = i; tipY = ty + bh / 2; }
            ty += step;
        }

        // ---- header
        int cx = x0 + SIDE + 14, cw = W - SIDE - 28;
        var ms = c.getMatrices();
        ms.push();
        ms.translate(cx, y0 + 11, 0);
        ms.scale(1.3f, 1.3f, 1f);
        UI.text(c, TABS[tab], 0, 0, 0xFFFFFFFF, true);
        ms.pop();
        UI.text(c, SUB[tab], cx, y0 + 28, 0xFF7E7E88, false);

        // close button
        int clx = x0 + W - 26, cly = y0 + 10;
        boolean clh = over(mx, my, clx, cly, 16, 16);
        UI.rrect(c, clx, cly, 16, 16, 8, mix(0x22FFFFFF, 0x44FFFFFF, an("close", clh)));
        UI.text(c, "x", clx + 5, cly + 4, 0xFFFFFFFF, false);
        add(clx, cly, 16, 16, false).left = this::close;

        if (tab <= 6) {
            Module.Category cat = Module.Category.values()[tab];
            int on = 0, tot = 0;
            String b;
            if (query.isEmpty()) {
                for (Module m : Modules.ALL) if (m.cat == cat) { tot++; if (m.enabled) on++; }
                b = on + "/" + tot;
            } else {
                for (Module m : Modules.ALL) if (m.cat != Module.Category.SETTINGS && matches(m)) tot++;
                b = tot + (tot == 1 ? " result" : " results");
            }
            int tw = (int) (UI.w(TABS[tab]) * 1.3f);
            int bw = UI.w(b) + 12;
            UI.rrect(c, cx + tw + 8, y0 + 11, bw, 14, 7, 0x2AFFFFFF);
            UI.text(c, b, cx + tw + 14, y0 + 14, 0xFFC8C8D0, false);

            int sbw = Math.min(140, cw - tw - bw - 60), sbx = clx - 8 - sbw, sby = y0 + 10;
            if (sbw > 50) {
                boolean typing = !query.isEmpty();
                UI.rrect(c, sbx, sby, sbw, 16, 8, typing ? 0x40FFFFFF : 0x22FFFFFF);
                if (typing) UI.outline(c, sbx, sby, sbw, 16, 8, UI.accent(170));
                String shown = typing ? tail(query, sbw - 28) + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : " ") : "Search";
                UI.text(c, shown, sbx + 9, sby + 4, typing ? 0xFFFFFFFF : 0xFF7A7A84, false);
                if (typing) {
                    UI.text(c, "x", sbx + sbw - 13, sby + 4, 0xFFB0B0C0, false);
                    add(sbx + sbw - 18, sby, 18, 16, false).left = () -> { query = ""; scroll = 0; scrollTarget = 0; };
                }
            }
        }
        UI.rect(c, cx, y0 + 40, cw, 1, 0x18FFFFFF);

        // ---- content
        cTop = y0 + 46;
        cBottom = y0 + H - 30;
        c.enableScissor(cx - 2, cTop, cx + cw + 2, cBottom);
        int y = cTop - (int) scroll;
        switch (tab) {
            case 0, 1, 2, 3, 4, 5, 6 -> y = modules(c, query.isEmpty() ? Module.Category.values()[tab] : null, cx, y, cw, mx, my);
            case MUSIC_TAB -> y = music(c, cx, y, cw, mx, my);
            case CONFIG_TAB -> y = configs(c, cx, y, cw, mx, my);
            default -> y = settingsTab(c, cx, y, cw, mx, my);
        }
        c.disableScissor();
        contentH = y + (int) scroll - cTop;
        double maxScroll = Math.max(0, contentH - (cBottom - cTop));
        scrollTarget = MathHelper.clamp(scrollTarget, 0, maxScroll);
        scroll += (scrollTarget - scroll) * Math.min(1.0, dt * 16.0);
        if (Math.abs(scrollTarget - scroll) < 0.4) scroll = scrollTarget;
        scroll = MathHelper.clamp(scroll, 0, maxScroll);
        int viewH = cBottom - cTop;
        if (contentH > viewH) {
            int bh = Math.max(20, viewH * viewH / contentH);
            int by = cTop + (int) ((viewH - bh) * (scroll / (double) (contentH - viewH)));
            UI.rrect(c, cx + cw + 6, cTop, 3, viewH, 1, 0x18FFFFFF);
            UI.rrect(c, cx + cw + 6, by, 3, bh, 1, 0xB0FFFFFF);
        }

        // ---- footer
        UI.rect(c, x0 + SIDE + 1, y0 + H - 26, W - SIDE - 2, 1, 0x14FFFFFF);
        String tip = null;
        for (Row r : rows) {
            if (r.tip != null && r.hit(mx, my) && (!r.content || (my >= cTop && my <= cBottom))) tip = r.tip;
        }
        if (tip == null && System.currentTimeMillis() - statusAt < 4000) tip = status;
        if (tip == null) tip = "LMB toggle  |  RMB / > settings  |  just type to search  |  ESC to close";
        UI.text(c, fit(tip, cw), cx, y0 + H - 17, 0xFF8C8C96, false);

        // ---- sidebar tooltip (drawn last so the content never covers it)
        if (tipTab >= 0) {
            String lab = TABS[tipTab];
            int lw = UI.w(lab) + 12;
            UI.rrect(c, x0 + SIDE + 4, tipY - 8, lw, 16, 6, 0xE6000000);
            UI.outline(c, x0 + SIDE + 4, tipY - 8, lw, 16, 6, 0x30FFFFFF);
            UI.text(c, lab, x0 + SIDE + 10, tipY - 4, 0xFFFFFFFF, false);
        }

        if (openAnim < 1f) UI.rrect(c, x0 - 8, y0 - 8, W + 16, H + 16, 12, ((int) ((1f - oe) * 200) << 24));
    }

    // ------------------------------------------------------------------ module grid

    private void toggle(DrawContext c, int x, int y, float en) {
        UI.rrect(c, x, y, 26, 12, 6, mix(0xFF2A2A30, 0xFFF2F2F5, en));
        UI.rrect(c, x + 2 + (int) (14 * en), y + 2, 8, 8, 4, mix(0xFF8A8A92, 0xFF15151A, en));
    }

    private int modules(DrawContext c, Module.Category cat, int x, int y, int w, int mx, int my) {
        if (cat == Module.Category.HUD) {
            y = button(c, "Edit HUD positions", x, y, w, mx, my, () -> client.setScreen(new HudEditor()));
            y = button(c, "Reset HUD layout to defaults", x, y, w, mx, my, () -> {
                for (Module hm : Modules.ALL) if (hm instanceof HudModule hh) hh.resetPos();
                ConfigManager.saveCurrent();
                status("HUD layout reset");
            });
        }
        List<Module> list = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (cat != null ? m.cat != cat : (m.cat == Module.Category.SETTINGS || !matches(m))) continue;
            list.add(m);
        }
        int cols = w >= 380 ? 2 : 1, gap = 8, cardW = (w - gap * (cols - 1)) / cols;
        for (int i = 0; i < list.size(); i += cols) {
            int end = Math.min(list.size(), i + cols);
            for (int j = i; j < end; j++) card(c, list.get(j), x + (j - i) * (cardW + gap), y, cardW, cat == null, mx, my);
            y += 40;
            for (int j = i; j < end; j++) {
                Module m = list.get(j);
                if (open.contains(m)) y = settingsBlock(c, m, x, y, w, mx, my);
            }
        }
        if (list.isEmpty()) UI.text(c, "No modules match \"" + query + "\"", x + 6, y + 6, 0xFF8C8CA2, false);
        return y;
    }

    private void card(DrawContext c, Module m, int x, int y, int w, boolean showCat, int mx, int my) {
        boolean hov = inView(mx, my, x, y, w, 36);
        float he = an(List.of(m, "h"), hov), en = an(m, m.enabled);
        UI.rrect(c, x, y, w, 36, 7, mix(mix(0x1AFFFFFF, 0x2AFFFFFF, he), 0x30FFFFFF, en * 0.7f));
        if (en > 0.02f) UI.outline(c, x, y, w, 36, 7, UI.accent((int) (110 * en)));

        // four-dot diamond icon
        int ix = x + 15, iy = y + 18;
        int ic = mix(0xFF8C8C96, 0xFFFFFFFF, Math.max(en, he * 0.6f));
        UI.rect(c, ix - 1, iy - 6, 3, 3, ic);
        UI.rect(c, ix - 1, iy + 3, 3, 3, ic);
        UI.rect(c, ix - 6, iy - 1, 3, 3, ic);
        UI.rect(c, ix + 4, iy - 1, 3, 3, ic);

        int tx = x + 30;
        UI.text(c, m.name, tx, y + 8, mix(0xFFC4C4CE, 0xFFFFFFFF, Math.max(en, he)), false);
        String dsc = showCat ? m.cat.label + "  -  " + m.desc : m.desc;
        UI.text(c, fit(dsc, w - 30 - (m.settings.isEmpty() ? 46 : 66)), tx, y + 20, 0xFF7E7E88, false);

        Row r = add(x, y, w, 36, true);
        r.tip = m.desc + "  (LMB toggle, RMB settings)";
        r.left = m::toggle;
        r.right = () -> { if (!open.remove(m)) open.add(m); };

        if (!m.settings.isEmpty()) {
            boolean oh = inView(mx, my, x + w - 62, y, 24, 36);
            UI.text(c, open.contains(m) ? "v" : ">", x + w - 53, y + 14, oh ? 0xFFFFFFFF : 0xFF9A9AA6, false);
            Row ar = add(x + w - 62, y, 24, 36, true);
            ar.tip = "Settings of " + m.name;
            ar.left = () -> { if (!open.remove(m)) open.add(m); };
        }
        toggle(c, x + w - 34, y + 12, en);
    }

    private int settingsBlock(DrawContext c, Module m, int x, int y, int w, int mx, int my) {
        int top = y;
        for (Setting s : m.settings) y = setting(c, s, x + 12, y, w - 12, mx, my);
        boolean rh = inView(mx, my, x + 12, y, w - 12, 18);
        UI.rrect(c, x + 12, y, w - 12, 18, 5, rh ? 0x44FF5555 : 0x22FF5555);
        UI.text(c, "Reset " + m.name + " to defaults", x + 20, y + 5, 0xFFFFB0B0, false);
        add(x + 12, y, w - 12, 18, true).left = m::resetAll;
        y += 22;
        UI.rect(c, x + 5, top, 1, y - top - 4, UI.accent(120));
        return y + 4;
    }

    // ------------------------------------------------------------------ music tab

    private void disc(DrawContext c, int cx, int cy, int r, boolean playing) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            UI.rect(c, cx - half, cy + dy, half * 2, 1, 0xF0060608);
        }
        for (int g = 0; g < 3; g++) {
            int gr = r - 4 - g * 5;
            if (gr < r / 3 + 2) break;
            for (int a = 0; a < 360; a += 3) {
                double ar = Math.toRadians(a);
                UI.rect(c, cx + (int) Math.round(Math.cos(ar) * gr), cy + (int) Math.round(Math.sin(ar) * gr), 1, 1, 0x1CFFFFFF);
            }
        }
        int lr = r / 3;
        for (int dy = -lr; dy <= lr; dy++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, lr * lr - dy * dy)));
            UI.rect(c, cx - half, cy + dy, half * 2, 1, mix(UI.accent(255), UI.accent2(255), (dy + lr) / (float) (2 * lr)));
        }
        UI.rect(c, cx - 1, cy - 1, 3, 3, 0xFF0A0A0D);
        double ang = spin;
        int mxp = cx + (int) Math.round(Math.cos(ang) * (r * 0.62)), myp = cy + (int) Math.round(Math.sin(ang) * (r * 0.62));
        UI.rect(c, mxp - 1, myp - 1, 3, 3, playing ? 0xFFFFFFFF : 0x66FFFFFF);
    }

    private void tri(DrawContext c, int px, int py, int ih, int tw, boolean right, int color) {
        for (int i = 0; i < ih; i++) {
            int wd = Math.max(1, (int) Math.ceil(tw * (1.0 - Math.abs((i + 0.5) / ih * 2 - 1))));
            if (right) UI.rect(c, px, py + i, wd, 1, color);
            else UI.rect(c, px + tw - wd, py + i, wd, 1, color);
        }
    }

    /** kind: 0 = previous, 1 = play / pause, 2 = next. */
    private void ctl(DrawContext c, int cx, int cy, int size, int kind, boolean playing, int mx, int my, Runnable act) {
        int x = cx - size / 2, y = cy - size / 2;
        boolean hov = inView(mx, my, x, y, size, size);
        float he = an(List.of("ctl", kind), hov);
        int bg = kind == 1 ? mix(0xFFE4E4EA, 0xFFFFFFFF, he) : mix(0x26FFFFFF, 0x48FFFFFF, he);
        int fg = kind == 1 ? 0xFF111116 : 0xFFFFFFFF;
        UI.rrect(c, x, y, size, size, size / 2, bg);
        int ih = (size / 2) & ~1, py = cy - ih / 2;
        if (kind == 1) {
            if (playing) {
                int bw = Math.max(2, ih / 4);
                UI.rect(c, cx - bw - 1, py, bw, ih, fg);
                UI.rect(c, cx + 1, py, bw, ih, fg);
            } else {
                int tw = (int) (ih * 0.8);
                tri(c, cx - tw / 2 + 1, py, ih, tw, true, fg);
            }
        } else {
            int tw = (int) (ih * 0.6);
            if (kind == 2) {
                int px = cx - tw / 2 - 1;
                tri(c, px, py, ih, tw, true, fg);
                UI.rect(c, px + tw + 1, py, 2, ih, fg);
            } else {
                int px = cx - tw / 2 + 1;
                UI.rect(c, px - 3, py, 2, ih, fg);
                tri(c, px, py, ih, tw, false, fg);
            }
        }
        add(x, y, size, size, true).left = act;
    }

    private int music(DrawContext c, int x, int y, int w, int mx, int my) {
        MediaBridge.start();
        MediaBridge.Track t = MediaBridge.track();
        boolean playing = t != null && t.playing();
        spin += dt * (playing ? 1.6f : 0f);

        int ch = 108;
        UI.rrect(c, x, y, w, ch, 8, 0x22FFFFFF);
        UI.outline(c, x, y, w, ch, 8, 0x16FFFFFF);
        int ds = 80;
        disc(c, x + 14 + ds / 2, y + ch / 2, ds / 2, playing);

        int tx = x + 14 + ds + 16, tw = w - (tx - x) - 16;
        String label = t == null ? "NOT PLAYING" : playing ? "NOW PLAYING" : "PAUSED";
        UI.text(c, label + (t != null ? "  -  " + t.app() : ""), tx, y + 11, UI.accent(255), false);
        String title = t == null ? "Nothing playing" : t.title();
        String artist = t == null ? MediaBridge.hint() : (t.artist().isEmpty() ? "" : t.artist());
        UI.text(c, fit(title, tw), tx, y + 24, 0xFFFFFFFF, true);
        UI.text(c, fit(artist, tw), tx, y + 36, 0xFF9A9AA6, false);

        // progress
        String l = t == null ? "0:00" : MediaBridge.fmt(t.position());
        String rr = t == null || t.dur() <= 0 ? "-:--" : MediaBridge.fmt(t.dur());
        int barX = tx + UI.w("0:00") + 8, barW = tw - UI.w("0:00") - UI.w(rr) - 16;
        UI.text(c, l, tx, y + 54, 0xFF8C8C96, false);
        UI.text(c, rr, tx + tw - UI.w(rr), y + 54, 0xFF8C8C96, false);
        if (barW > 10) {
            UI.rrect(c, barX, y + 56, barW, 3, 1, 0x30FFFFFF);
            if (t != null) {
                int fw = Math.max(0, (int) (barW * t.fraction()));
                if (fw > 0) UI.hgrad(c, barX, y + 56, fw, 3, UI.accent(255), UI.accent2(255));
                UI.rrect(c, barX + fw - 2, y + 54, 5, 7, 2, 0xFFFFFFFF);
            }
        }

        // controls
        int mid = tx + tw / 2, cy = y + 83;
        ctl(c, mid - 38, cy, 24, 0, playing, mx, my, MediaBridge::prev);
        ctl(c, mid, cy, 28, 1, playing, mx, my, MediaBridge::playPause);
        ctl(c, mid + 38, cy, 24, 2, playing, mx, my, MediaBridge::next);

        y += ch + 8;
        Module m = Modules.music;
        if (m != null) {
            boolean hov = inView(mx, my, x, y, w, 26);
            float he = an(List.of(m, "mh"), hov), en = an(m, m.enabled);
            UI.rrect(c, x, y, w, 26, 6, mix(0x1CFFFFFF, 0x2CFFFFFF, he));
            UI.text(c, "Show now-playing bar on screen", x + 10, y + 9, 0xFFFFFFFF, false);
            toggle(c, x + w - 36, y + 7, en);
            add(x, y, w, 26, true).left = m::toggle;
            y += 30;
            for (Setting s : m.settings) y = setting(c, s, x, y, w, mx, my);
            y += 4;
        }
        UI.text(c, "Reads Spotify automatically (Windows / macOS / Linux with playerctl).", x, y + 2, 0xFF6A6A74, false);
        UI.text(c, "Drag the bar: HUD tab -> Edit HUD positions.  Commands: /aura music playpause|next|prev", x, y + 13, 0xFF6A6A74, false);
        return y + 26;
    }

    private int setting(DrawContext c, Setting s, int x, int y, int w, int mx, int my) {
        boolean hov = inView(mx, my, x, y, w, 20);
        float he = an(List.of(s, "h"), hov);
        UI.rrect(c, x, y, w, 20, 4, mix(0x14FFFFFF, 0x26FFFFFF, he));
        Row r = add(x, y, w, 20, true);
        switch (s.type) {
            case BOOL -> {
                float e = an(s, s.b);
                UI.text(c, s.label, x + 8, y + 6, 0xFFD8D8E4, false);
                toggle(c, x + w - 34, y + 4, e);
                r.left = () -> s.b = !s.b;
                r.right = s::reset;
            }
            case NUM -> {
                int fw = Math.max(0, (int) (w * s.fraction()));
                int fillCol = s.id.endsWith("_h")
                        ? (0xAA000000 | MathHelper.hsvToRgb((float) (s.n / 360.0), 1f, 1f)) : UI.accent(100);
                UI.rrect(c, x, y, fw, 20, 4, fillCol);
                UI.rrect(c, x + Math.max(0, Math.min(w - 4, fw - 2)), y + 3, 4, 14, 2, 0xFFFFFFFF);
                UI.text(c, s.label, x + 8, y + 6, 0xFFE4E4F0, false);
                String v = s.display();
                UI.text(c, v, x + w - 8 - UI.w(v), y + 6, 0xFFFFFFFF, false);
                r.drag = mxv -> s.setFraction((mxv - x) / (double) w);
                r.right = s::reset;
                r.wheel = d -> s.setFraction(s.fraction() + d * Math.max(s.step, (s.max - s.min) / 100.0) / (s.max - s.min));
            }
            case MODE -> {
                UI.text(c, s.label, x + 8, y + 6, 0xFFD8D8E4, false);
                String v = "<  " + s.modeName() + "  >";
                UI.text(c, v, x + w - 8 - UI.w(v), y + 6, UI.accent(255), false);
                r.left = () -> s.mode = (s.mode + 1) % s.modes.length;
                r.right = () -> s.mode = (s.mode + s.modes.length - 1) % s.modes.length;
            }
        }
        return y + 22;
    }

    private int button(DrawContext c, String label, int x, int y, int w, int mx, int my, Runnable act) {
        boolean hov = inView(mx, my, x, y, w, 24);
        float he = an("b" + label, hov);
        UI.rrect(c, x, y, w, 24, 6, mix(0x24FFFFFF, 0x44FFFFFF, he));
        UI.text(c, label, x + 10, y + 8, 0xFFFFFFFF, false);
        add(x, y, w, 24, true).left = act;
        return y + 28;
    }

    private int configs(DrawContext c, int x, int y, int w, int mx, int my) {
        y = button(c, "Save current settings as new config", x, y, w, mx, my, () -> {
            int i = 1;
            while (ConfigManager.list().contains("config" + i)) i++;
            ConfigManager.saveNamed("config" + i);
            status("Saved as config" + i);
        });
        y = button(c, "Export share code to clipboard  (/aura config share)", x, y, w, mx, my, () -> {
            String code = ConfigManager.export();
            client.keyboard.setClipboard(code);
            status("Share code copied (" + code.length() + " chars)");
        });
        y = button(c, "Import share code from clipboard  (/aura config load)", x, y, w, mx, my, () ->
                status(ConfigManager.importCode(client.keyboard.getClipboard()) ? "Config imported" : "Clipboard does not hold a valid code"));
        y = button(c, "Reset everything to defaults", x, y, w, mx, my, () -> {
            ConfigManager.resetAll();
            status("All settings reset");
        });
        y += 4;
        UI.text(c, "SAVED CONFIGS   (LMB load, RMB delete)", x, y, 0xFF6A6A80, false);
        y += 14;
        List<String> names = ConfigManager.list();
        if (names.isEmpty()) UI.text(c, "none yet", x + 6, y, 0xFF666676, false);
        for (String n : names) {
            boolean hov = inView(mx, my, x, y, w, 24);
            float he = an(List.of("cfg", n), hov);
            UI.rrect(c, x, y, w, 24, 6, mix(0x1AFFFFFF, 0x2EFFFFFF, he));
            UI.rect(c, x, y + 5, 2, 14, UI.accent(255));
            UI.text(c, n, x + 10, y + 8, 0xFFFFFFFF, false);
            Row r = add(x, y, w, 24, true);
            r.tip = "LMB load '" + n + "', RMB delete";
            r.left = () -> status(ConfigManager.loadNamed(n) ? "Loaded " + n : "Could not load " + n);
            r.right = () -> status(ConfigManager.deleteNamed(n) ? "Deleted " + n : "Could not delete " + n);
            y += 27;
        }
        return y;
    }

    private int settingsTab(DrawContext c, int x, int y, int w, int mx, int my) {
        for (Setting s : Modules.gui.settings) y = setting(c, s, x, y, w, mx, my);
        y += 6;
        y = button(c, "Edit HUD positions", x, y, w, mx, my, () -> client.setScreen(new HudEditor()));
        y += 4;
        UI.text(c, "Custom font: put a font provider (e.g. your .ttf) in a", x, y, 0xFF777788, false);
        UI.text(c, "resource pack at assets/visualsy_plus/font/custom.json", x, y + 11, 0xFF777788, false);
        return y + 26;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            if (!r.hit(mx, my)) continue;
            if (r.content && (my < cTop || my > cBottom)) continue;
            if (btn == 0) {
                if (r.drag != null) {
                    dragging = r;
                    r.drag.accept(mx);
                }
                if (r.left != null) r.left.run();
            } else if (btn == 1 && r.right != null) {
                r.right.run();
            }
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (dragging != null && btn == 0) {
            dragging.drag.accept(mx);
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        dragging = null;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        for (Row r : rows) {
            if (r.wheel != null && r.hit(mx, my) && my >= cTop && my <= cBottom) {
                r.wheel.accept(v);
                return true;
            }
        }
        scrollTarget -= v * 30;
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (tab <= 6 && chr >= 32 && chr != 127 && query.length() < 24) {
            query += chr;
            scroll = 0;
            scrollTarget = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scroll = 0;
            scrollTarget = 0;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
            query = "";
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() {
        ConfigManager.saveCurrent();
        super.close();
    }
}
