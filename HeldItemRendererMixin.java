package pl.visualsy.plus.mixin;

import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualsy.plus.core.Modules;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualsy$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (Modules.swing != null && Modules.swing.enabled && Modules.swing.apply(matrices, arm, swingProgress)) ci.cancel();
    }
}
