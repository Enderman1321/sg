package pl.visualsy.plus.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class Sfx {
    private Sfx() {}

    /** Plays a vanilla sound by id, e.g. "entity.experience_orb.pickup". */
    public static void play(String id, float pitch, float volume) {
        try {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.master(SoundEvent.of(Identifier.ofVanilla(id)), pitch, volume));
        } catch (Exception ignored) {
        }
    }
}
