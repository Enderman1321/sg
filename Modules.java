package pl.visualsy.plus.core;

import pl.visualsy.plus.combat.*;
import pl.visualsy.plus.hud.*;
import pl.visualsy.plus.anim.*;
import pl.visualsy.plus.sound.*;
import pl.visualsy.plus.world.*;
import pl.visualsy.plus.client.*;
import pl.visualsy.plus.cosmetics.*;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    private Modules() {}

    public static final List<Module> ALL = new ArrayList<>();

    public static GuiSettings gui;
    public static HudStyle style;
    public static ComboCounter combo;
    public static CustomCrosshair crosshair;
    public static TotemPop totemPop;
    public static HitColor hitColor;
    public static SwingAnimations swing;
    public static HurtCam hurtCam;
    public static AspectRatio aspect;
    public static CustomSky sky;
    public static CinematicText cinematic;
    public static Performance perf;
    public static Emotes emotes;
    public static MusicHud music;

    private static <T extends Module> T reg(T m) {
        m.defEnabled = m.enabled;
        ALL.add(m);
        return m;
    }

    public static void init() {
        if (!ALL.isEmpty()) return;
        gui = reg(new GuiSettings());
        reg(new ColorSaturation()); // early = drawn under the other HUD modules

        // Combat
        reg(new HitMarker());
        reg(new DamageNumbers());
        reg(new HitParticles());
        reg(new HitBubbles());
        reg(new TargetEsp());
        totemPop = reg(new TotemPop());
        hitColor = reg(new HitColor());
        reg(new HitboxCustomizer());
        reg(new KillEffect());

        // HUD
        style = reg(new HudStyle());
        reg(new Watermark());
        music = reg(new MusicHud());
        reg(new TargetHud());
        reg(new Potions());
        reg(new InfoHud());
        reg(new ArmorHud());
        reg(new Cooldowns());
        reg(new ItemCounter());
        reg(new Keystrokes());
        reg(new CpsCounter());
        reg(new ClockHud());
        reg(new NearbyPlayers());
        reg(new SessionStats());
        reg(new LowHealth());
        reg(new Compass());
        combo = reg(new ComboCounter());
        reg(new CooldownRing());
        crosshair = reg(new CustomCrosshair());
        cinematic = reg(new CinematicText());

        // Animations
        swing = reg(new SwingAnimations());
        hurtCam = reg(new HurtCam());

        // Sound
        reg(new HitSounds());

        // World
        reg(new JumpCircles());
        reg(new JumpParticles());
        reg(new AmbientParticles());
        reg(new Trails());
        reg(new Halo());
        reg(new ChinaHat());
        reg(new Atmosphere());
        reg(new DeathPoint());
        sky = reg(new CustomSky());
        aspect = reg(new AspectRatio());
        reg(new Fullbright());

        // Cosmetics
        reg(new Wings());
        reg(new Cape());
        reg(new Ears());
        reg(new Tail());
        emotes = reg(new Emotes());

        // Client
        perf = reg(new Performance());
    }
}
