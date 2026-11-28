package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ClockHud extends HudModule {
    private final Setting real = bool("real", "Real time", true);
    private final Setting game = bool("game", "In-game time", true);
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);

    public ClockHud() {
        super("clock", "Clock", "Real and in-game time.", 6, 108);
        w = 100;
        h = 18;
    }

    @Override
    public void draw(DrawContext c, float td) {
        StringBuilder sb = new StringBuilder();
        if (real.b) sb.append(LocalTime.now().format(F));
        if (game.b && mc().world != null) {
            long t = mc().world.getTimeOfDay() % 24000L;
            int hh = (int) ((t / 1000 + 6) % 24), mm = (int) ((t % 1000) * 60 / 1000);
            if (sb.length() > 0) sb.append("  |  ");
            sb.append(String.format(Locale.ROOT, "Day %02d:%02d", hh, mm));
        }
        if (sb.length() == 0) return;
        String s = sb.toString();
        w = UI.w(s) + 14;
        h = 18;
        Modules.style.panel(c, x, y, w, h);
        Modules.style.text(c, s, x + 7, y + 5, 0xFFE8E8F0);
    }
}
