package pl.visualsy.plus.combat;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.FloatingText;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.Sfx;
import pl.visualsy.plus.core.Tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Every effect has its own switch, so any combination can be on at once. */
public class KillEffect extends Module {
    private final Setting explosion = bool("explosion", "Explosion", true);
    private final Setting lightning = bool("lightning", "Lightning", false);
    private final Setting souls = bool("souls", "Souls", false);
    private final Setting fireworks = bool("fireworks", "Fireworks", false);
    private final Setting hearts = bool("hearts", "Hearts", false);
    private final Setting totem = bool("totem", "Totem burst", false);
    private final Setting flames = bool("flames", "Flames", false);
    private final Setting smoke = bool("smoke", "Smoke", false);
    private final Setting slash = bool("slash", "Slash", false);
    private final Setting snow = bool("snow", "Snow burst", false);
    private final Setting sahur = bool("sahur", "Tung Tung Sahur", false);
    private final Setting players = bool("players", "Players only", false);
    private final Setting sound = bool("sound", "Sounds", true);
    private final Setting text = bool("text", "Floating text", true);
    private final Setting size = num("size", "Text size", 1.6, 0.6, 3.0, 0.1);
    private final Setting amount = num("amount", "Particle amount", 30, 5, 100, 5);
    private final Setting shock = bool("shock", "Shockwave rings", true);
    private final ColorSet shockColor = color("shockcolor", "Shockwave", 20);

    private record Wave(double x, double y, double z, long t) {}

    private final List<Wave> waves = new ArrayList<>();

    private int li;

    public KillEffect() {
        super("killeffect", "Kill Effect", "Effects when you kill something. Switch each effect on/off separately.", Category.COMBAT);
        enabled = true;
    }

    private void burst(ParticleEffect fx, Vec3d p, int n, double spread, double up) {
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < n; i++) {
            w.addParticle(fx, p.x, p.y, p.z,
                    (r.nextDouble() - 0.5) * spread, r.nextDouble() * up, (r.nextDouble() - 0.5) * spread);
        }
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        if (waves.isEmpty()) return;
        final long now = System.currentTimeMillis();
        waves.removeIf(wv -> now - wv.t() > 1100);
        Lines.with(ctx, (vc, en) -> {
            for (Wave wv : waves) {
                float age = (now - wv.t()) / 1100f;
                double ease = 1 - Math.pow(1 - age, 3);
                int a = Math.max(6, (int) (255 * Math.pow(1 - age, 1.3)));
                int c1 = shockColor.argb(a);
                int c2 = shockColor.argbShift((int) (a * 0.7f), 50);
                Lines.ring(vc, en, wv.x(), wv.y(), wv.z(), 3.4 * ease, 64, c1, 0, 0);
                Lines.ring(vc, en, wv.x(), wv.y(), wv.z(), 3.4 * ease + 0.06, 64, Lines.alpha(c1, 0.3f), 0, 0);
                double e2 = 1 - Math.pow(1 - Math.max(0f, age - 0.1f) / 0.9f, 3);
                Lines.ring(vc, en, wv.x(), wv.y() + 0.01, wv.z(), 2.2 * e2, 48, c2, 0, 0);
            }
        });
    }

    private void sfx(String id, float pitch, float vol) {
        if (sound.b) Sfx.play(id, pitch, vol);
    }

    private void label(Vec3d p, LivingEntity e, String s, int rgb) {
        if (text.b) {
            FloatingText.add(p.add(0, e.getHeight() * 0.5 + 0.3 + li * 0.4, 0), s, rgb, 1500, (float) size.n, 0.8f, true);
            li++;
        }
    }

    @Override
    public void onKill(LivingEntity e) {
        if (players.b && !(e instanceof PlayerEntity)) return;
        if (MinecraftClient.getInstance().world == null) return;
        li = 0;
        if (shock.b) {
            waves.add(new Wave(e.getX(), e.getY() + 0.05, e.getZ(), System.currentTimeMillis()));
            if (waves.size() > 8) waves.remove(0);
        }
        Vec3d p = e.getPos().add(0, e.getHeight() * 0.5, 0);
        int n = (int) amount.n;

        if (explosion.b) {
            burst(ParticleTypes.EXPLOSION_EMITTER, p, 1, 0, 0);
            burst(ParticleTypes.CLOUD, p, n, 0.8, 0.4);
            sfx("entity.generic.explode", 1.2f, 0.8f);
            label(p, e, "BOOM", 0xFF7A30);
        }
        if (lightning.b) {
            burst(ParticleTypes.FLASH, p, 1, 0, 0);
            for (int i = 0; i < 12; i++) burst(ParticleTypes.ELECTRIC_SPARK, p.add(0, i * 0.35, 0), n / 6 + 1, 0.5, 0.2);
            sfx("entity.lightning_bolt.thunder", 1.0f, 0.7f);
            label(p, e, "ZAP", 0x9ED8FF);
        }
        if (souls.b) {
            burst(ParticleTypes.SOUL, p, n, 0.5, 0.4);
            burst(ParticleTypes.SOUL_FIRE_FLAME, p, n / 2, 0.4, 0.3);
            sfx("entity.allay.death", 1.0f, 0.6f);
            label(p, e, "SOUL", 0x6FE6FF);
        }
        if (fireworks.b) {
            burst(ParticleTypes.FIREWORK, p, n, 0.7, 0.5);
            sfx("entity.firework_rocket.blast", 1.0f, 1.0f);
            label(p, e, "KILL", 0xFFD54A);
        }
        if (hearts.b) {
            burst(ParticleTypes.HEART, p, n / 2, 0.8, 0.4);
            sfx("entity.player.levelup", 1.0f, 1.2f);
            label(p, e, "<3", 0xFF6FA8);
        }
        if (totem.b) {
            burst(ParticleTypes.TOTEM_OF_UNDYING, p, n * 2, 1.2, 0.8);
            sfx("item.totem.use", 1.0f, 0.8f);
            label(p, e, "TOTEM", 0xB6E34A);
        }
        if (flames.b) {
            burst(ParticleTypes.FLAME, p, n, 0.6, 0.5);
            burst(ParticleTypes.LAVA, p, n / 3, 0.5, 0.3);
            sfx("item.firecharge.use", 1.0f, 1.0f);
            label(p, e, "BURN", 0xFF8A2A);
        }
        if (smoke.b) {
            burst(ParticleTypes.LARGE_SMOKE, p, n, 0.7, 0.3);
            sfx("block.fire.extinguish", 1.0f, 0.8f);
        }
        if (slash.b) {
            burst(ParticleTypes.SWEEP_ATTACK, p, 4, 0.8, 0.3);
            burst(ParticleTypes.DAMAGE_INDICATOR, p, n / 3, 0.6, 0.4);
            sfx("entity.player.attack.sweep", 1.0f, 1.0f);
            label(p, e, "SLASH", 0xFF4040);
        }
        if (snow.b) {
            burst(ParticleTypes.SNOWFLAKE, p, n * 2, 0.9, 0.5);
            sfx("block.glass.break", 1.0f, 1.4f);
            label(p, e, "FROZEN", 0xA8E6FF);
        }
        if (sahur.b) sahur(p, e.getHeight());
    }

    /** Four beats: TUNG TUNG TUNG SAHUR (drum hits + note particles). */
    private void sahur(Vec3d p, float h) {
        final Vec3d top = p.add(0, h * 0.5 + 0.3 + li * 0.4, 0);
        final String[] words = {"TUNG", "TUNG", "TUNG", "SAHUR!"};
        for (int i = 0; i < words.length; i++) {
            final int k = i;
            Tasks.later(i * 5, () -> {
                if (text.b) {
                    FloatingText.add(top.add(0, k * 0.4, 0), words[k], k == 3 ? 0xFFD54A : 0xFFFFFF, 1500,
                            (float) size.n * (k == 3 ? 1.5f : 1.0f), 0.5f, true);
                }
                if (sound.b) {
                    Sfx.play(k == 3 ? "block.note_block.bass" : "block.note_block.basedrum", k == 3 ? 0.7f : 1.0f, 1.5f);
                    Sfx.play(k == 3 ? "block.note_block.snare" : "block.wooden_door.close", 1.0f, 1.0f);
                }
                burst(ParticleTypes.NOTE, p, 5, 1.0, 0.3);
            });
        }
    }
}
