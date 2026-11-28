package pl.visualsy.plus.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.mixin.OverlayTextureAccessor;

/** Recolours the red "I was hurt" tint on entities by rewriting the overlay texture. */
public class HitColor extends Module {
    private static final int VANILLA = 0xB2FF0000;

    private final Setting opacity = num("opacity", "Opacity", 178, 40, 255, 1);
    private final ColorSet color = color("color", "Colour", 210);
    private int applied = VANILLA;

    public HitColor() {
        super("hitcolor", "Hit Color", "Custom colour for the damage tint on hit entities.", Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.gameRenderer == null) return;
        int want = enabled ? color.argb((int) opacity.n) : VANILLA;
        if (want == applied) return;
        OverlayTexture ot = mc.gameRenderer.getOverlayTexture();
        NativeImageBackedTexture tex = ((OverlayTextureAccessor) ot).visualsy$getTexture();
        NativeImage img = tex == null ? null : tex.getImage();
        if (img == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) img.setColorArgb(x, y, want);
        }
        tex.upload();
        applied = want;
    }
}
