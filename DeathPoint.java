package pl.visualsy.plus.world;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.Locale;

/** Remembers where you died: tells you the coordinates, draws a beam and shows the distance. */
public class DeathPoint extends Module {
    private final Setting chat = bool("chat", "Coordinates in chat", true);
    private final Setting beam = bool("beam", "Beam in the world", true);
    private final Setting hud = bool("hud", "Distance on screen", true);
    private final ColorSet color = color("color", "Colour", 0);

    private double x, y, z;
    private String dim;
    private boolean has, wasDead;

    public DeathPoint() {
        super("deathpoint", "Death Point", "Marks where you died so you can find your items.", Category.WORLD);
        enabled = true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        boolean dead = p.getHealth() <= 0f;
        if (enabled && dead && !wasDead) {
            x = p.getX();
            y = p.getY();
            z = p.getZ();
            dim = mc.world.getRegistryKey().getValue().toString();
            has = true;
            if (chat.b) {
                mc.inGameHud.getChatHud().addMessage(Text.literal(String.format(Locale.ROOT,
                        "[Aura] You died at %d %d %d", (int) x, (int) y, (int) z)).formatted(Formatting.RED));
            }
        }
        wasDead = dead;
        if (has && !dead && dim != null && dim.equals(mc.world.getRegistryKey().getValue().toString())
                && p.squaredDistanceTo(x, y, z) < 9) {
            has = false; // you got back to it
        }
    }

    private boolean active(MinecraftClient mc) {
        return has && mc.world != null && dim != null && dim.equals(mc.world.getRegistryKey().getValue().toString());
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!beam.b || !active(mc)) return;
        final long t = System.currentTimeMillis();
        final int col = color.argb(255);
        Lines.with(ctx, (vc, e) -> {
            for (int s = 0; s < 12; s++) {
                float f = 1f - s / 12f;
                double y1 = y + s * 6, y2 = y + (s + 1) * 6;
                int cc = Lines.alpha(col, f);
                Lines.line(vc, e, x, y1, z, x, y2, z, cc);
                Lines.line(vc, e, x + 0.12, y1, z, x + 0.12, y2, z, Lines.alpha(cc, 0.4f));
                Lines.line(vc, e, x - 0.12, y1, z, x - 0.12, y2, z, Lines.alpha(cc, 0.4f));
            }
            double pulse = 0.5 + 0.5 * Math.sin(t / 400.0);
            Lines.glowRing(vc, e, x, y + 0.05, z, 0.6 + 0.25 * pulse, 40, col);
            Lines.comet(vc, e, x, y + 0.08, z, 0.6, t / 500.0, 2.2, 20, 0xFFFFFFFF);
        });
    }

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!hud.b || mc.player == null || !active(mc)) return;
        String s = String.format(Locale.ROOT, "Death point  %dm", (int) Math.sqrt(mc.player.squaredDistanceTo(x, y, z)));
        int cx = c.getScaledWindowWidth() / 2;
        int w = UI.w(s) + 14;
        UI.rrect(c, cx - w / 2, 56, w, 16, 6, 0x88000000);
        UI.text(c, s, cx - UI.w(s) / 2, 60, color.argb(255), true);
    }
}
