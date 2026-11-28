package pl.visualsy.plus.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.visualsy.plus.cosmetics.Emotes;
import pl.visualsy.plus.gui.ClickGui;
import pl.visualsy.plus.music.MediaBridge;

import com.mojang.brigadier.context.CommandContext;

public final class Commands {
    private Commands() {}

    private static int say(CommandContext<FabricClientCommandSource> ctx, String msg, boolean ok) {
        ctx.getSource().sendFeedback(Text.literal("[Aura] " + msg).formatted(ok ? Formatting.GREEN : Formatting.RED));
        return ok ? 1 : 0;
    }

    private static int share(CommandContext<FabricClientCommandSource> ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String code = ConfigManager.export();
        mc.keyboard.setClipboard(code);
        MutableText msg = Text.literal("[Aura] Config code copied to clipboard (" + code.length() + " chars). ")
                .formatted(Formatting.AQUA);
        msg.append(Text.literal("[copy again]").setStyle(Style.EMPTY
                .withColor(Formatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, code))));
        ctx.getSource().sendFeedback(msg);
        if (code.length() <= 200) ctx.getSource().sendFeedback(Text.literal(code).formatted(Formatting.GRAY));
        return 1;
    }

    private static int load(CommandContext<FabricClientCommandSource> ctx, String code) {
        boolean ok = ConfigManager.importCode(code);
        return say(ctx, ok ? "Config loaded." : "Invalid config code.", ok);
    }

    public static void init() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("aura")
                        .then(ClientCommandManager.literal("gui").executes(ctx -> {
                            MinecraftClient mc = MinecraftClient.getInstance();
                            mc.send(() -> mc.setScreen(new ClickGui()));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("cinematic")
                                .then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            if (Modules.cinematic == null || !Modules.cinematic.enabled)
                                                return say(ctx, "Enable the Cinematic Text module first.", false);
                                            Modules.cinematic.show(StringArgumentType.getString(ctx, "text"), "");
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("emote")
                                .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                        .suggests((c, b) -> CommandSource.suggestMatching(Emotes.ids(), b))
                                        .executes(ctx -> {
                                            if (Modules.emotes == null || !Modules.emotes.enabled)
                                                return say(ctx, "Enable the Emotes module first.", false);
                                            boolean ok = Modules.emotes.playById(StringArgumentType.getString(ctx, "name"));
                                            return say(ctx, ok ? "Emote played." : "Unknown emote. Try: " + String.join(", ", Emotes.ids()), ok);
                                        })))
                        .then(ClientCommandManager.literal("music")
                                .then(ClientCommandManager.literal("playpause").executes(ctx -> { MediaBridge.playPause(); return 1; }))
                                .then(ClientCommandManager.literal("next").executes(ctx -> { MediaBridge.next(); return 1; }))
                                .then(ClientCommandManager.literal("prev").executes(ctx -> { MediaBridge.prev(); return 1; })))
                        .then(ClientCommandManager.literal("config")
                                .then(ClientCommandManager.literal("share").executes(Commands::share))
                                .then(ClientCommandManager.literal("load")
                                        // no argument = read the code from the clipboard (long codes do not fit the chat box)
                                        .executes(ctx -> load(ctx, MinecraftClient.getInstance().keyboard.getClipboard()))
                                        .then(ClientCommandManager.argument("code", StringArgumentType.greedyString())
                                                .executes(ctx -> load(ctx, StringArgumentType.getString(ctx, "code")))))
                                .then(ClientCommandManager.literal("save")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    String n = StringArgumentType.getString(ctx, "name");
                                                    boolean ok = ConfigManager.saveNamed(n);
                                                    return say(ctx, ok ? "Saved '" + ConfigManager.clean(n) + "'." : "Bad name.", ok);
                                                })))
                                .then(ClientCommandManager.literal("use")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                                .suggests((c, b) -> CommandSource.suggestMatching(ConfigManager.list(), b))
                                                .executes(ctx -> {
                                                    String n = StringArgumentType.getString(ctx, "name");
                                                    boolean ok = ConfigManager.loadNamed(n);
                                                    return say(ctx, ok ? "Loaded '" + n + "'." : "No such config.", ok);
                                                })))
                                .then(ClientCommandManager.literal("delete")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                                .suggests((c, b) -> CommandSource.suggestMatching(ConfigManager.list(), b))
                                                .executes(ctx -> {
                                                    String n = StringArgumentType.getString(ctx, "name");
                                                    boolean ok = ConfigManager.deleteNamed(n);
                                                    return say(ctx, ok ? "Deleted '" + n + "'." : "No such config.", ok);
                                                })))
                                .then(ClientCommandManager.literal("list").executes(ctx -> {
                                    var l = ConfigManager.list();
                                    return say(ctx, l.isEmpty() ? "No saved configs." : "Configs: " + String.join(", ", l), true);
                                })))));
    }
}
