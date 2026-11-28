package pl.visualsy.plus.world;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import pl.visualsy.plus.core.Module;

public class Fullbright extends Module {
    private boolean applied;

    public Fullbright() {
        super("fullbright", "Fullbright", "See everything bright (client-side night vision).", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) { applied = false; return; }
        if (enabled) {
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
                applied = true;
            }
        } else if (applied) {
            p.removeStatusEffect(StatusEffects.NIGHT_VISION);
            applied = false;
        }
    }
}
