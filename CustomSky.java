package pl.visualsy.plus.world;

import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;

/** Applied by ClientWorldMixin (sky colour). */
public class CustomSky extends Module {
    public final ColorSet color = color("color", "Sky colour", 280, 70);

    public CustomSky() {
        super("customsky", "Custom Sky", "Change the sky colour (use rainbow for a cycling sky).", Category.WORLD);
    }
}
