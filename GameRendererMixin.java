package pl.visualsy.plus.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualsy.plus.core.Modules;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualsy$hurt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (Modules.hurtCam != null && Modules.hurtCam.enabled) {
            Modules.hurtCam.apply(matrices, tickDelta);
            ci.cancel();
        }
    }

    @ModifyArg(method = "getBasicProjectionMatrix",
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"),
            index = 1, require = 0)
    private float visualsy$aspect(float aspect) {
        return Modules.aspect != null && Modules.aspect.enabled ? (float) Modules.aspect.ratio.n : aspect;
    }
}
