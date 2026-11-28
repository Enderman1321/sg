package pl.visualsy.plus.world;

import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Applied by GameRendererMixin (projection matrix). */
public class AspectRatio extends Module {
    public final Setting ratio = num("ratio", "Aspect ratio", 1.78, 0.5, 3.0, 0.01);

    public AspectRatio() {
        super("aspect", "Aspect Ratio", "Stretch or squeeze the 3D view (1.33 = 4:3, 1.78 = 16:9).", Category.WORLD);
    }
}
