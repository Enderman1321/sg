package pl.visualsy.plus.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Applies lighter video options while enabled and restores the originals afterwards. */
public class Performance extends Module {
    private final Setting fast = bool("fast", "Fast graphics", true);
    private final Setting shadows = bool("shadows", "Disable entity shadows", true);
    private final Setting scale = num("scale", "Entity distance", 0.75, 0.5, 1.0, 0.05);
    private final Setting blend = num("blend", "Biome blend", 1, 0, 7, 1);

    private boolean applied;
    private GraphicsMode oGfx;
    private boolean oShadow;
    private double oScale;
    private int oBlend;

    public Performance() {
        super("performance", "Performance", "Lighter video settings for more FPS (restored when disabled).", Category.CLIENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        GameOptions o = mc.options;
        if (o == null) return;
        if (enabled && !applied) {
            oGfx = o.getGraphicsMode().getValue();
            oShadow = o.getEntityShadows().getValue();
            oScale = o.getEntityDistanceScaling().getValue();
            oBlend = o.getBiomeBlendRadius().getValue();
            applied = true;
        }
        if (enabled) {
            if (fast.b) o.getGraphicsMode().setValue(GraphicsMode.FAST);
            if (shadows.b) o.getEntityShadows().setValue(false);
            o.getEntityDistanceScaling().setValue(scale.n);
            o.getBiomeBlendRadius().setValue((int) blend.n);
        } else if (applied) {
            o.getGraphicsMode().setValue(oGfx);
            o.getEntityShadows().setValue(oShadow);
            o.getEntityDistanceScaling().setValue(oScale);
            o.getBiomeBlendRadius().setValue(oBlend);
            applied = false;
        }
    }
}
