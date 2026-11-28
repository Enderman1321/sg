package pl.visualsy.plus.anim;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Applied by HeldItemRendererMixin. */
public class SwingAnimations extends Module {
    private final Setting style = mode("style", "Style", 0, "Smooth", "Spin", "Poke", "Slash", "Chop");
    private final Setting power = num("power", "Intensity", 1.0, 0.2, 2.0, 0.1);

    public SwingAnimations() {
        super("swing", "Swing Animations", "Custom first-person swing animations.", Category.ANIMATIONS);
    }

    /** Returns true if it replaced the vanilla swing transform. */
    public boolean apply(MatrixStack m, Arm arm, float p) {
        int i = arm == Arm.RIGHT ? 1 : -1;
        float k = (float) power.n;
        float f = MathHelper.sin(p * p * (float) Math.PI);
        float g = MathHelper.sin(MathHelper.sqrt(p) * (float) Math.PI);
        switch (style.mode) {
            case 0 -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * (45f + f * -20f * k)));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * g * -20f * k));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -80f * k));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case 1 -> m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360f * p * k));
            case 2 -> m.translate(0.0, 0.0, -0.9 * g * k);
            case 3 -> {
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * -70f * g * k));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 30f * g * k));
            }
            default -> {
                m.translate(0.0, -0.2 * g * k, 0.0);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-100f * g * k));
            }
        }
        return true;
    }
}
