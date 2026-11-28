package pl.visualsy.plus.anim;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Applied by GameRendererMixin (replaces vanilla hurt tilt). */
public class HurtCam extends Module {
    private final Setting style = mode("style", "Style", 0, "Roll", "Nod", "Off");
    private final Setting power = num("power", "Strength", 0.5, 0.0, 2.0, 0.1);

    public HurtCam() {
        super("hurtcam", "Hurt Cam", "Customise the camera shake when you take damage.", Category.ANIMATIONS);
    }

    public void apply(MatrixStack m, float td) {
        if (!(MinecraftClient.getInstance().getCameraEntity() instanceof LivingEntity le)) return;
        if (le.isDead()) {
            float g = Math.min(le.deathTime + td, 20.0f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(40.0f - 8000.0f / (g + 200.0f)));
        }
        if (style.mode == 2) return;
        float f = le.hurtTime - td;
        if (f < 0.0f) return;
        f /= Math.max(1, le.maxHurtTime);
        f = MathHelper.sin(f * f * f * f * (float) Math.PI);
        float amp = (float) (-f * 14.0 * power.n);
        if (style.mode == 0) {
            float h = le.getDamageTiltYaw();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-h));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(amp));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(h));
        } else {
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-amp * 0.6f));
        }
    }
}
