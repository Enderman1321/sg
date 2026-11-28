package pl.visualsy.plus.combat;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Lines;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

public class HitboxCustomizer extends Module {
    private final Setting players = bool("players", "Players only", true);
    private final Setting self = bool("self", "Include yourself", false);
    private final Setting onlyTarget = bool("target", "Only current target", false);
    private final Setting range = num("range", "Range (m)", 32, 4, 128, 2);
    private final Setting expand = num("expand", "Expand", 0.0, 0.0, 0.4, 0.02);
    private final Setting eye = bool("eye", "Eye-height line", true);
    private final Setting look = bool("look", "View direction", false);
    private final Setting hurt = bool("hurt", "Red when hurt", true);
    private final ColorSet color = color("color", "Colour", 190);

    public HitboxCustomizer() {
        super("hitbox", "Hitbox Customizer", "Draws custom coloured hitboxes around entities.", Category.COMBAT);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;

        Vec3d cp = ctx.camera().getPos();
        ms.push();
        ms.translate(-cp.x, -cp.y, -cp.z);
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLines());
        MatrixStack.Entry e = ms.peek();
        int base = color.argb(255);

        for (Entity en : mc.world.getEntities()) {
            if (!(en instanceof LivingEntity le) || !le.isAlive()) continue;
            if (en == mc.player && (!self.b || mc.options.getPerspective().isFirstPerson())) continue;
            if (players.b && !(en instanceof PlayerEntity)) continue;
            if (onlyTarget.b && en != CombatTracker.target) continue;
            if (mc.player.distanceTo(en) > range.n) continue;

            Vec3d lp = en.getLerpedPos(td);
            Box b = en.getBoundingBox().offset(lp.x - en.getX(), lp.y - en.getY(), lp.z - en.getZ()).expand(expand.n);
            int col = (hurt.b && le.hurtTime > 0) ? 0xFFFF3030 : base;
            Lines.box(vc, e, b, col);
            if (eye.b) {
                double ey = lp.y + le.getStandingEyeHeight();
                Lines.line(vc, e, b.minX, ey, b.minZ, b.maxX, ey, b.minZ, 0xFFFF2020);
                Lines.line(vc, e, b.maxX, ey, b.minZ, b.maxX, ey, b.maxZ, 0xFFFF2020);
                Lines.line(vc, e, b.maxX, ey, b.maxZ, b.minX, ey, b.maxZ, 0xFFFF2020);
                Lines.line(vc, e, b.minX, ey, b.maxZ, b.minX, ey, b.minZ, 0xFFFF2020);
            }
            if (look.b) {
                double ey = lp.y + le.getStandingEyeHeight();
                Vec3d dir = le.getRotationVec(td);
                Lines.line(vc, e, lp.x, ey, lp.z, lp.x + dir.x * 2, ey + dir.y * 2, lp.z + dir.z * 2, 0xFF3A7BFF);
            }
        }
        ms.pop();
    }
}
