package pl.visualsy.plus.world;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.concurrent.ThreadLocalRandom;

public class JumpParticles extends Module {
    private static final ParticleEffect[] FX = {
            ParticleTypes.CLOUD, ParticleTypes.CRIT, ParticleTypes.END_ROD, ParticleTypes.FLAME,
            ParticleTypes.SNOWFLAKE, ParticleTypes.NOTE, ParticleTypes.HEART
    };

    private final Setting type = mode("type", "Particle", 0,
            "Cloud", "Crit", "End rod", "Flame", "Snowflake", "Note", "Heart");
    private final Setting count = num("count", "Amount", 12, 2, 40, 1);
    private final Setting spread = num("spread", "Spread", 0.5, 0.1, 1.5, 0.05);
    private final Setting landing = bool("landing", "Also on landing", true);

    private boolean wasGround = true;
    private double lastVy;

    public JumpParticles() {
        super("jumpparticles", "Jump Particles", "Particles at your feet when you jump or land.", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null) return;
        boolean g = p.isOnGround();
        if (enabled) {
            if (wasGround && !g && p.getVelocity().y > 0.2) spawn(w, p.getX(), p.getY(), p.getZ());
            else if (landing.b && !wasGround && g && lastVy < -0.4) spawn(w, p.getX(), p.getY(), p.getZ());
        }
        wasGround = g;
        lastVy = p.getVelocity().y;
    }

    private void spawn(ClientWorld w, double x, double y, double z) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        ParticleEffect fx = FX[type.mode];
        for (int i = 0; i < (int) count.n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * spread.n;
            w.addParticle(fx, x + Math.cos(a) * d, y + 0.05, z + Math.sin(a) * d,
                    Math.cos(a) * 0.05, 0.03 + r.nextDouble() * 0.05, Math.sin(a) * 0.05);
        }
    }
}
