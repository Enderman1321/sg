package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;
import pl.visualsy.plus.gui.HudEditor;
import pl.visualsy.plus.music.MediaBridge;

/** Black glass "now playing" pill at the top of the screen - slides in when Spotify starts playing. */
public class MusicHud extends HudModule {
    private final Setting spotifyOnly = bool("spotify_only", "Spotify only", true);
    private final Setting center = bool("center", "Center on screen", true);
    private final Setting bars = bool("bars", "Equalizer", true);
    private final Setting time = bool("time", "Show time", true);
    private final Setting progress = bool("progress", "Progress bar", true);
    private final Setting hideAfter = num("hide_after", "Hide after pause (s, 0 = never)", 5, 0, 60, 1);

    private float vis = 0f;
    private long lastNs = 0L;
    private long lastPlaying = 0L;

    public MusicHud() {
        super("music", "Music", "Now playing bar for Spotify (slides in at the top).", 6, 6);
        enabled = true;
        w = 150;
        h = 20;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled) return;
        MediaBridge.start();
        MediaBridge.setSpotifyOnly(spotifyOnly.b);
    }

    private static String fit(String s, int maxW) {
        if (UI.w(s) <= maxW) return s;
        while (s.length() > 1 && UI.w(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    @Override
    public void draw(DrawContext c, float td) {
        long ns = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (ns - lastNs) / 1.0e9f);
        lastNs = ns;
        long now = System.currentTimeMillis();

        MediaBridge.Track t = MediaBridge.track();
        boolean preview = mc().currentScreen instanceof HudEditor;
        if (preview && t == null) t = new MediaBridge.Track(true, "Song title", "Artist", "Spotify", 62, 191, now);

        if (t != null && t.playing()) lastPlaying = now;
        boolean want = t != null && (t.playing() || hideAfter.n <= 0 || now - lastPlaying < hideAfter.n * 1000L);
        vis = MathHelper.clamp(vis + (want ? dt : -dt) * 4.5f, 0f, 1f);
        if (t == null || vis <= 0.04f) return;

        float e = UI.easeOutCubic(vis);
        String name = t.artist().isEmpty() ? t.title() : t.title() + "  -  " + t.artist();
        name = fit(name, 190);
        String tm = MediaBridge.fmt(t.position()) + " / " + MediaBridge.fmt(t.dur());
        int tw = UI.w(name);
        int barsW = bars.b ? 14 : 0;
        int timeW = time.b && t.dur() > 0 ? UI.w(tm) + 12 : 0;
        w = 10 + barsW + tw + timeW + 10;
        h = 20;
        if (center.b) x = (c.getScaledWindowWidth() - w) / 2;

        var ms = c.getMatrices();
        ms.push();
        ms.translate(0, -(1f - e) * (h + 8), 0);

        UI.rrect(c, x - 1, y - 1, w + 2, h + 2, 11, UI.alpha(0x30000000, e));
        UI.rrect(c, x, y, w, h, 10, UI.alpha(0xD0000000, e));
        UI.outline(c, x, y, w, h, 10, UI.alpha(0x30FFFFFF, e));

        int tx = x + 10;
        if (bars.b) {
            double ph = now / 160.0;
            for (int i = 0; i < 3; i++) {
                int bh = t.playing() ? 3 + (int) ((Math.sin(ph + i * 1.9) * 0.5 + 0.5) * 7) : 3;
                UI.rect(c, tx + i * 4, y + 14 - bh, 2, bh, UI.alpha(UI.accent(255), e));
            }
            tx += barsW;
        }
        UI.text(c, name, tx, y + 6, UI.alpha(0xFFFFFFFF, e), false);
        if (timeW > 0) UI.text(c, tm, x + w - 10 - UI.w(tm), y + 6, UI.alpha(0xFF8C8C96, e), false);

        if (progress.b && t.dur() > 0) {
            int bx = x + 10, bw = w - 20, by = y + h - 3;
            UI.rect(c, bx, by, bw, 1, UI.alpha(0x30FFFFFF, e));
            UI.hgrad(c, bx, by, Math.max(1, (int) (bw * t.fraction())), 1, UI.alpha(UI.accent(255), e), UI.alpha(UI.accent2(255), e));
        }
        ms.pop();
    }
}
