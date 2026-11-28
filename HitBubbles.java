package pl.visualsy.plus.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.concurrent.ThreadLocalRandom;

public class HitBubbles extends Module {
    private static final ParticleEffect[] FX = { ParticleTypes.BUBBLE_POP, ParticleTypes.GLOW, ParticleTypes.SNOWFLAKE };

    private final Setting style = mode("style", "Style", 0, "Pop", "Glow", "Snow");
    private final Setting count = num("count", "Bubbles", 12, 3, 40, 1);
    private final Setting radius = num("radius", "Radius", 0.5, 0.2, 1.5, 0.05);
    private final Setting rise = num("rise", "Rise speed", 0.04, 0.0, 0.2, 0.01);

    public HitBubbles() {
        super("hitbubbles", "Hit Bubbles", "Bubbles drifting out of the target on every hit.", Category.COMBAT);
    }

    @Override
    public void onHit(LivingEntity e) {
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int n = (int) count.n;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + r.nextDouble() * 0.4;
            double y = e.getY() + e.getHeight() * (0.2 + r.nextDouble() * 0.7);
            w.addParticle(FX[style.mode],
                    e.getX() + Math.cos(a) * radius.n * 0.4, y, e.getZ() + Math.sin(a) * radius.n * 0.4,
                    Math.cos(a) * radius.n * 0.08, rise.n * (0.5 + r.nextDouble()), Math.sin(a) * radius.n * 0.08);
        }
    }
}
