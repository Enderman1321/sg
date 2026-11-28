package pl.visualsy.plus.sound;

import net.minecraft.entity.LivingEntity;
import pl.visualsy.plus.combat.CombatTracker;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.Sfx;

import java.util.concurrent.ThreadLocalRandom;

public class HitSounds extends Module {
    private static final String[] IDS = {
            "entity.experience_orb.pickup", "block.bell.use", "block.note_block.pling", "entity.player.attack.crit",
            "block.anvil.land", "block.amethyst_block.chime", "entity.arrow.hit_player", "block.note_block.bit"
    };

    private final Setting hit = mode("hit", "Hit sound", 0,
            "Ding", "Bell", "Pling", "Crit", "Anvil", "Chime", "Arrow hit", "Bit");
    private final Setting kill = mode("kill", "Kill sound", 0,
            "Off", "Level up", "Totem", "Thunder", "Explosion");
    private final Setting volume = num("vol", "Volume", 1.0, 0.1, 2.0, 0.1);
    private final Setting pitch = num("pitch", "Pitch", 1.0, 0.5, 2.0, 0.05);
    private final Setting random = bool("rand", "Random pitch", false);
    private final Setting combo = bool("combo", "Pitch rises with combo", true);

    public HitSounds() {
        super("hitsounds", "Hit Sounds", "Custom sound when you hit or kill something.", Category.SOUND);
    }

    @Override
    public void onHit(LivingEntity e) {
        float p = (float) pitch.n;
        if (random.b) p += (float) (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.3f;
        if (combo.b) p += Math.min(CombatTracker.combo, 12) * 0.05f;
        Sfx.play(IDS[hit.mode], Math.max(0.5f, Math.min(2.0f, p)), (float) volume.n);
    }

    @Override
    public void onKill(LivingEntity e) {
        String id = switch (kill.mode) {
            case 1 -> "entity.player.levelup";
            case 2 -> "item.totem.use";
            case 3 -> "entity.lightning_bolt.thunder";
            case 4 -> "entity.generic.explode";
            default -> null;
        };
        if (id != null) Sfx.play(id, 1.0f, (float) volume.n);
    }
}
