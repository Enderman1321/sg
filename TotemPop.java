package pl.visualsy.plus.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.FloatingText;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class TotemPop extends Module {
    private final Setting label = bool("label", "Floating label", true);
    private final Setting burst = bool("burst", "Extra particle burst", true);
    private final Setting chat = bool("chat", "Chat message", false);
    private final Setting self = bool("self", "Include yourself", false);
    private final Setting size = num("size", "Label size", 1.4, 0.6, 3.0, 0.1);

    private final Map<UUID, long[]> pops = new HashMap<>(); // {count, lastMs}

    public TotemPop() {
        super("totempop", "Totem pop", "Effects when a player pops a totem of undying.", Category.COMBAT);
        enabled = true;
    }

    /** Called from the packet mixin (entity status 35). */
    public void pop(Entity e) {
        if (!enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player && !self.b) return;
        long now = System.currentTimeMillis();
        long[] st = pops.computeIfAbsent(e.getUuid(), k -> new long[]{0, now});
        if (now - st[1] > 60_000) st[0] = 0;
        st[0]++;
        st[1] = now;
        int n = (int) st[0];

        if (label.b) {
            FloatingText.add(e.getPos().add(0, e.getHeight() + 0.4, 0), "POP x" + n, 0xFFD54A,
                    1600, (float) size.n, 0.9f, true);
        }
        ClientWorld w = mc.world;
        if (burst.b && w != null) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            for (int i = 0; i < 24; i++) {
                w.addParticle(ParticleTypes.FIREWORK, e.getX(), e.getY() + e.getHeight() * 0.6, e.getZ(),
                        (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.5);
            }
        }
        if (chat.b) {
            mc.inGameHud.getChatHud().addMessage(Text.literal("[Aura] " + e.getName().getString()
                    + " popped " + n + (n == 1 ? " totem" : " totems")).formatted(Formatting.GOLD));
        }
    }
}
