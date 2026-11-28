package pl.visualsy.plus.world;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;

import java.util.concurrent.ThreadLocalRandom;

public class AmbientParticles extends Module {
    private static final ParticleEffect[] FX = {
            ParticleTypes.SNOWFLAKE, ParticleTypes.ASH, ParticleTypes.END_ROD, ParticleTypes.ENCHANT,
            ParticleTypes.CLOUD, ParticleTypes.SOUL, ParticleTypes.FIREWORK
    };

    private final Setting type = mode("type", "Particle", 0,
            "Snow", "Ash", "End rod", "Enchant", "Cloud", "Soul", "Sparkle");
    private final Setting amount = num("amount", "Per tick", 2, 1, 10, 1);
    private final Setting radius = num("radius", "Radius", 10, 3, 24, 1);
    private final Setting height = num("height", "Height", 6, 2, 16, 1);
    private final Setting fall = bool("fall", "Falling", true);

    public AmbientParticles() {
        super("ambient", "Ambient Particles", "Particles floating around you.", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.world == null) return;
        ClientWorld w = mc.world;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int n = (int) amount.n;
        if (Modules.perf != null && Modules.perf.enabled) n = Math.max(1, n / 2);
        ParticleEffect fx = FX[type.mode];
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * radius.n;
            double x = mc.player.getX() + Math.cos(a) * d;
            double z = mc.player.getZ() + Math.sin(a) * d;
            double y = mc.player.getY() + r.nextDouble() * height.n - 1;
            w.addParticle(fx, x, y, z, (r.nextDouble() - 0.5) * 0.02, fall.b ? -0.03 : 0.02, (r.nextDouble() - 0.5) * 0.02);
        }
    }
}
