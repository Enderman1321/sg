package pl.visualsy.plus;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.plus.combat.CombatTracker;
import pl.visualsy.plus.core.Commands;
import pl.visualsy.plus.core.ConfigManager;
import pl.visualsy.plus.core.FloatingText;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.gui.ClickGui;
import pl.visualsy.plus.gui.EmoteWheel;

public class VisualsyPlus implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Modules.init();
        ConfigManager.loadCurrent();
        CombatTracker.init();
        Commands.init();

        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualsy_plus.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.visualsy_plus"));

        KeyBinding emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualsy_plus.emotes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.visualsy_plus"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new ClickGui());
            }
            while (emoteKey.wasPressed()) {
                if (mc.currentScreen != null || mc.player == null) continue;
                if (Modules.emotes != null && Modules.emotes.enabled) mc.setScreen(new EmoteWheel());
                else mc.player.sendMessage(Text.literal("[Aura] Enable the Emotes module first (Cosmetics tab)."), true);
            }
            pl.visualsy.plus.core.Tasks.tick();
            CombatTracker.tick(mc);
            for (Module m : Modules.ALL) m.onTick(mc); // modules check their own enabled state
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            float td = tickCounter.getTickDelta(false);
            for (Module m : Modules.ALL) if (m.enabled) m.onHud(ctx, td);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            float td = ctx.tickCounter().getTickDelta(false);
            for (Module m : Modules.ALL) if (m.enabled) m.onWorld(ctx, td);
            FloatingText.render(ctx);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> ConfigManager.saveCurrent());
    }
}
