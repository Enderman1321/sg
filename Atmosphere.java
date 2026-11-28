package pl.visualsy.plus.world;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

public class Atmosphere extends Module {
    private final Setting custom = bool("custom", "Custom time", true);
    private final Setting time = num("time", "Time of day", 6000, 0, 24000, 500);
    private final Setting clear = bool("clear", "Clear weather", true);

    public Atmosphere() {
        super("atmosphere", "Atmosphere", "Force the time of day and clear weather (client-side).", Category.WORLD);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        if (!enabled || w == null) return;
        if (custom.b) w.getLevelProperties().setTimeOfDay((long) time.n);
        if (clear.b) {
            w.setRainGradient(0f);
            w.setThunderGradient(0f);
        }
    }
}
