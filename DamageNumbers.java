package pl.visualsy.plus.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.FloatingText;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class DamageNumbers extends Module {
    private final Setting size = num("size", "Size", 1.0, 0.5, 2.5, 0.1);
    private final Setting dur = num("dur", "Duration (ms)", 1000, 400, 2500, 100);
    private final Setting rise = num("rise", "Rise height", 0.8, 0.2, 2.0, 0.1);
    private final Setting decimals = bool("dec", "Show decimals", true);
    private final Setting byDamage = bool("bydmg", "Colour by damage", true);
    private final Setting shadow = bool("shadow", "Shadow", true);
    private final ColorSet color = color("color", "Colour", 0);

    public DamageNumbers() {
        super("damagenumbers", "Damage Numbers", "Floating numbers showing the damage you deal.", Category.COMBAT);
        enabled = true;
    }

    @Override
    public void onDamage(LivingEntity e, float dmg) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Vec3d p = e.getPos().add((r.nextDouble() - 0.5) * 0.6, e.getHeight() * 0.9, (r.nextDouble() - 0.5) * 0.6);
        int rgb = byDamage.b
                ? MathHelper.hsvToRgb(Math.max(0f, 0.33f - Math.min(dmg, 20f) / 20f * 0.33f), 0.85f, 1f)
                : color.rgb();
        String s = decimals.b ? String.format(Locale.ROOT, "-%.1f", dmg) : "-" + Math.round(dmg);
        float big = 0.85f + Math.min(dmg, 20f) / 20f * 0.8f;
        FloatingText.add(p, s, rgb, (long) dur.n, (float) size.n * big, (float) rise.n, shadow.b);
    }
}
