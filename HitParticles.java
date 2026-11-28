package pl.visualsy.plus.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.concurrent.ThreadLocalRandom;

public class HitParticles extends Module {
    private static final ParticleEffect[] FX = {
            ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.HEART, ParticleTypes.FLAME,
            ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.END_ROD, ParticleTypes.CLOUD
    };

    private final Setting type = mode("type", "Particle", 0,
            "Crit", "Magic crit", "Heart", "Flame", "Soul flame", "End rod", "Cloud");
    private final Setting count = num("count", "Amount", 10, 1, 40, 1);
    private final Setting spread = num("spread", "Spread", 0.4, 0.1, 1.5, 0.05);
    private final Setting speed = num("speed", "Speed", 0.15, 0.0, 0.6, 0.01);
    private final Setting players = bool("players", "Players only", false);

    public HitParticles() {
        super("hitparticles", "Hit particles", "Particle burst on the target when you hit it.", Category.COMBAT);
    }

    @Override
    public void onHit(LivingEntity e) {
        if (players.b && !(e instanceof PlayerEntity)) return;
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        ParticleEffect fx = FX[type.mode];
        for (int i = 0; i < (int) count.n; i++) {
            double ox = (r.nextDouble() - 0.5) * spread.n * 2, oz = (r.nextDouble() - 0.5) * spread.n * 2;
            double oy = r.nextDouble() * e.getHeight();
            w.addParticle(fx, e.getX() + ox, e.getY() + oy, e.getZ() + oz,
                    ox * speed.n * 3, (r.nextDouble() - 0.2) * speed.n, oz * speed.n * 3);
        }
    }
}
